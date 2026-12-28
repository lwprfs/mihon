package eu.kanade.presentation.more.settings.widget

import android.text.format.DateFormat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimeInputDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import java.time.LocalTime

/**
 * @param value minutes after midnight, or -1 to start the picker at the current time.
 */
@Composable
fun TimePreferenceWidget(
    title: String,
    subtitle: String?,
    value: Int,
    onConfirm: suspend (Int) -> Boolean,
) {
    var isDialogShown by remember { mutableStateOf(false) }

    TextPreferenceWidget(
        title = title,
        subtitle = subtitle,
        onPreferenceClick = { isDialogShown = true },
    )

    if (isDialogShown) {
        val scope = rememberCoroutineScope()
        val onDismissRequest = { isDialogShown = false }

        val context = LocalContext.current
        val initialTime = remember {
            if (value >= 0) LocalTime.of(value / 60, value % 60) else LocalTime.now()
        }
        val timePickerState = rememberTimePickerState(
            initialHour = initialTime.hour,
            initialMinute = initialTime.minute,
            is24Hour = DateFormat.is24HourFormat(context),
        )
        val defaultColors = TimeInputDefaults.colors()
        AlertDialog(
            onDismissRequest = onDismissRequest,
            title = { Text(text = title) },
            text = {
                TimeInput(
                    state = timePickerState,
                    colors = defaultColors.copy(
                        periodSelectorSelectedContainerColor = defaultColors.timeTextFieldColors.focusedContainerColor,
                        periodSelectorSelectedContentColor = defaultColors.timeTextFieldColors.focusedTextColor,
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            if (onConfirm(timePickerState.hour * 60 + timePickerState.minute)) {
                                onDismissRequest()
                            }
                        }
                    },
                ) {
                    Text(text = stringResource(MR.strings.action_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissRequest) {
                    Text(text = stringResource(MR.strings.action_cancel))
                }
            },
        )
    }
}
