package eu.kanade.tachiyomi.ui.browse.extension

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.domain.ui.model.ExtensionsSortingMode
import eu.kanade.presentation.browse.ExtensionScreen
import eu.kanade.presentation.browse.PrivateExtensionUninstallDialog
import eu.kanade.presentation.browse.UnsupportedExtensionDialog
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.TabContent
import eu.kanade.tachiyomi.extension.model.Extension
import eu.kanade.tachiyomi.extension.util.ExtensionLoader
import eu.kanade.tachiyomi.util.system.isPackageInstalled
import mihon.core.navigation.ExtensionDetailsRoute
import mihon.core.navigation.ExtensionFilterRoute
import mihon.core.navigation.ExtensionStoresRoute
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.WebViewRoute
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.automirroredrounded.Sort
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun extensionsTab(
    extensionsViewModel: ExtensionsViewModel,
): TabContent {
    val navigator = LocalNavigator.current
    val context = LocalContext.current

    val updatesCount by extensionsViewModel.updatesCount.collectAsStateWithLifecycle()
    var privateExtensionToUninstall by remember { mutableStateOf<Extension.Installed?>(null) }
    var showUnsupportedDialog by remember { mutableStateOf(false) }
    val installExtension = { extension: Extension.Available ->
        if (extension.libVersion in ExtensionLoader.SUPPORTED_LIB_VERSIONS) {
            extensionsViewModel.installExtension(extension)
        } else {
            showUnsupportedDialog = true
        }
    }
    var showSortingDialog by remember { mutableStateOf(false) }

    return TabContent(
        titleRes = MR.strings.label_extensions,
        badgeNumber = updatesCount.takeIf { it > 0 },
        searchEnabled = true,
        actions = listOf(
            AppBar.Action(
                title = stringResource(MR.strings.action_sort),
                icon = MaterialSymbols.AutoMirroredRounded.Sort,
                onClick = { showSortingDialog = true },
            ),
            AppBar.OverflowAction(
                title = stringResource(MR.strings.action_filter),
                onClick = { navigator.push(ExtensionFilterRoute) },
            ),
            AppBar.OverflowAction(
                title = stringResource(MR.strings.extensionStores),
                onClick = { navigator.push(ExtensionStoresRoute) },
            ),
        ),
        content = { contentPadding, _ ->
            val state by extensionsViewModel.state.collectAsStateWithLifecycle()

            BackHandler(enabled = state.searchQuery != null) {
                extensionsViewModel.search(null)
            }

            ExtensionScreen(
                state = state,
                contentPadding = contentPadding,
                searchQuery = state.searchQuery,
                onLongClickItem = { extension ->
                    when (extension) {
                        is Extension.Available -> installExtension(extension)
                        is Extension.Installed -> {
                            if (context.isPackageInstalled(extension.pkgName)) {
                                extensionsViewModel.uninstallExtension(extension)
                            } else {
                                privateExtensionToUninstall = extension
                            }
                        }
                    }
                },
                onClickItemCancel = extensionsViewModel::cancelInstallUpdateExtension,
                onClickUpdateAll = extensionsViewModel::updateAllExtensions,
                onOpenWebView = { extension ->
                    extension.sources.getOrNull(0)?.let {
                        navigator.push(
                            WebViewRoute(
                                url = it.baseUrl,
                                initialTitle = it.name,
                                sourceId = it.id,
                            ),
                        )
                    }
                },
                onInstallExtension = installExtension,
                onOpenExtension = { navigator.push(ExtensionDetailsRoute(it.pkgName)) },
                onTrustExtension = { extensionsViewModel.trustExtension(it) },
                onUninstallExtension = { extensionsViewModel.uninstallExtension(it) },
                onUpdateExtension = extensionsViewModel::updateExtension,
                onRefresh = extensionsViewModel::findAvailableExtensions,
            )

            if (showSortingDialog) {
                SortingDialog(
                    onDismissRequest = { showSortingDialog = false },
                    sortingMode = state.sortingMode,
                    onSortClicked = {
                        extensionsViewModel.setSorting(it)
                        showSortingDialog = false
                    },
                )
            }

            privateExtensionToUninstall?.let { extension ->
                PrivateExtensionUninstallDialog(
                    extension = extension,
                    onConfirm = {
                        extensionsViewModel.uninstallExtension(extension)
                    },
                    onDismissRequest = {
                        privateExtensionToUninstall = null
                    },
                )
            }

            if (showUnsupportedDialog) {
                UnsupportedExtensionDialog(
                    onDismissRequest = { showUnsupportedDialog = false },
                )
            }
        },
    )
}

@Composable
private fun SortingDialog(
    onDismissRequest: () -> Unit,
    sortingMode: ExtensionsSortingMode,
    onSortClicked: (ExtensionsSortingMode) -> Unit,
) {
    val sortings = remember {
        listOf(
            ExtensionsSortingMode.ALPHABETICAL_ASC,
            ExtensionsSortingMode.ALPHABETICAL_DESC,
            ExtensionsSortingMode.NEWEST_INSTALLED,
            ExtensionsSortingMode.OLDEST_INSTALLED,
        )
    }
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(text = stringResource(MR.strings.action_sort)) },
        text = {
            Column {
                sortings.forEach {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSortClicked(it) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = sortingMode == it,
                            onClick = { onSortClicked(it) },
                        )
                        Text(
                            text = stringResource(
                                when (it) {
                                    ExtensionsSortingMode.ALPHABETICAL_ASC -> MR.strings.action_sort_alpha_a_z
                                    ExtensionsSortingMode.ALPHABETICAL_DESC -> MR.strings.action_sort_alpha_z_a
                                    ExtensionsSortingMode.NEWEST_INSTALLED -> MR.strings.action_sort_newest_installed
                                    ExtensionsSortingMode.OLDEST_INSTALLED -> MR.strings.action_sort_oldest_installed
                                },
                            ),
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismissRequest) {
                Text(text = stringResource(MR.strings.action_cancel))
            }
        },
    )
}
