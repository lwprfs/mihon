package eu.kanade.tachiyomi.ui.browse.extension

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.browse.components.ExtensionIcon
import eu.kanade.presentation.components.AppBar
import eu.kanade.tachiyomi.extension.model.Extension
import eu.kanade.tachiyomi.extension.model.InstallStep
import mihon.core.navigation.LocalNavigator
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Download
import mihon.icons.materialsymbols.rounded.VerifiedUser
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen

@Composable
fun MassInstallScreen() {
    val navigator = LocalNavigator.current
    val viewModel = metroViewModel<ExtensionsViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    var trustDialogExt by remember { mutableStateOf<Extension.NotLoaded?>(null) }

    Scaffold(
        topBar = { scrollBehavior ->
            AppBar(
                title = stringResource(MR.strings.label_extensions),
                navigateUp = navigator::pop,
                actions = {
                    TextButton(
                        onClick = {
                            state.missingLibraryExtensions.forEach { ext ->
                                when (ext) {
                                    is Extension.Available -> viewModel.installExtension(ext)
                                    is Extension.NotLoaded -> viewModel.trustExtension(ext)
                                    is Extension.Loaded -> {}
                                }
                            }
                        },
                    ) {
                        Text(text = stringResource(MR.strings.install_all))
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { contentPadding ->
        if (state.missingLibraryExtensions.isEmpty()) {
            EmptyScreen(
                stringRes = MR.strings.no_results_found,
                modifier = Modifier.padding(contentPadding),
            )
            return@Scaffold
        }

        LazyColumn(contentPadding = contentPadding) {
            items(state.missingLibraryExtensions, key = { it.pkgName }) { ext ->
                val installStep by remember(ext.pkgName) { viewModel.installStepFlow(ext.pkgName) }
                    .collectAsStateWithLifecycle(initialValue = InstallStep.Idle)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = MaterialTheme.padding.medium,
                            vertical = MaterialTheme.padding.small,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        ExtensionIcon(extension = ext, modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.size(12.dp))
                        Text(
                            text = ext.name,
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 2,
                        )
                    }

                    when (ext) {
                        is Extension.Available -> {
                            if (installStep.isCompleted()) {
                                IconButton(onClick = { viewModel.installExtension(ext) }) {
                                    Icon(
                                        imageVector = MaterialSymbols.Rounded.Download,
                                        contentDescription = stringResource(MR.strings.ext_install),
                                    )
                                }
                            } else {
                                IconButton(onClick = {}, enabled = false) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                    )
                                }
                            }
                        }
                        is Extension.NotLoaded -> {
                            IconButton(onClick = { trustDialogExt = ext }) {
                                Icon(
                                    imageVector = MaterialSymbols.Rounded.VerifiedUser,
                                    contentDescription = stringResource(MR.strings.ext_trust),
                                )
                            }
                        }
                        is Extension.Loaded -> {}
                    }
                }
            }
        }
    }

    trustDialogExt?.let { toTrust ->
        AlertDialog(
            onDismissRequest = { trustDialogExt = null },
            title = { Text(text = stringResource(MR.strings.untrusted_extension)) },
            text = { Text(text = stringResource(MR.strings.untrusted_extension_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.trustExtension(toTrust)
                        trustDialogExt = null
                    },
                ) {
                    Text(text = stringResource(MR.strings.ext_trust))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        viewModel.uninstallExtension(toTrust)
                        trustDialogExt = null
                    },
                ) {
                    Text(text = stringResource(MR.strings.ext_uninstall))
                }
            },
        )
    }
}
