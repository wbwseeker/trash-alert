package app.trashalert.ui

import android.app.Activity
import android.app.AlarmManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import app.trashalert.R
import app.trashalert.getStoredLanguage
import app.trashalert.setStoredLanguage
import java.time.LocalTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: PickupViewModel) {
    val context = LocalContext.current
    val notificationTime by viewModel.notificationTime.collectAsState()

    var resumeCounter by remember { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) resumeCounter++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationsEnabled = remember(resumeCounter) {
        NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
    val exactAlarmsAllowed = remember(resumeCounter) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
        } else {
            true
        }
    }

    Column(modifier = Modifier.padding(24.dp)) {
        Text(text = stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineSmall)

        Spacer(modifier = Modifier.padding(top = 16.dp))
        Text(text = stringResource(R.string.settings_notification_time), style = MaterialTheme.typography.titleMedium)
        Text(text = stringResource(R.string.settings_notification_time_hint), style = MaterialTheme.typography.bodySmall)
        Spacer(modifier = Modifier.padding(top = 8.dp))
        val loadedTime = notificationTime
        if (loadedTime != null) {
            NotificationTimePicker(
                initialTime = loadedTime,
                onTimeChanged = { viewModel.setNotificationTime(it) },
            )
        }

        Spacer(modifier = Modifier.padding(top = 24.dp))
        LanguageSection()

        if (!notificationsEnabled || !exactAlarmsAllowed) {
            Spacer(modifier = Modifier.padding(top = 24.dp))
            Text(text = stringResource(R.string.settings_permissions_title), style = MaterialTheme.typography.titleMedium)

            if (!notificationsEnabled) {
                Spacer(modifier = Modifier.padding(top = 8.dp))
                Card(modifier = Modifier.padding(top = 4.dp)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(stringResource(R.string.settings_notification_permission_missing))
                        Spacer(modifier = Modifier.padding(top = 8.dp))
                        Button(onClick = {
                            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                            context.startActivity(intent)
                        }) { Text(stringResource(R.string.settings_open_system_settings)) }
                    }
                }
            }

            if (!exactAlarmsAllowed) {
                Spacer(modifier = Modifier.padding(top = 8.dp))
                Card(modifier = Modifier.padding(top = 4.dp)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(stringResource(R.string.settings_exact_alarm_permission_missing))
                        Spacer(modifier = Modifier.padding(top = 8.dp))
                        Button(onClick = {
                            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                                .setData(Uri.parse("package:${context.packageName}"))
                            context.startActivity(intent)
                        }) { Text(stringResource(R.string.settings_open_system_settings)) }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NotificationTimePicker(initialTime: LocalTime, onTimeChanged: (LocalTime) -> Unit) {
    val timePickerState = rememberTimePickerState(
        initialHour = initialTime.hour,
        initialMinute = initialTime.minute,
        is24Hour = true,
    )

    LaunchedEffect(timePickerState.hour, timePickerState.minute) {
        val newTime = LocalTime.of(timePickerState.hour, timePickerState.minute)
        if (newTime != initialTime) {
            onTimeChanged(newTime)
        }
    }

    TimePicker(state = timePickerState)
}

private val languageOptions = listOf("de" to "Deutsch", "en" to "English", "sv" to "Svenska")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LanguageSection() {
    val context = LocalContext.current
    var selected by remember { mutableStateOf(getStoredLanguage(context)) }

    Text(text = stringResource(R.string.settings_language_title), style = MaterialTheme.typography.titleMedium)
    Text(text = stringResource(R.string.settings_language_hint), style = MaterialTheme.typography.bodySmall)
    Spacer(modifier = Modifier.padding(top = 8.dp))
    SingleChoiceSegmentedButtonRow {
        languageOptions.forEachIndexed { index, (code, label) ->
            SegmentedButton(
                selected = selected == code,
                onClick = {
                    if (selected != code) {
                        selected = code
                        setStoredLanguage(context, code)
                        context.findActivity()?.recreate()
                    }
                },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = languageOptions.size),
            ) {
                Text(label)
            }
        }
    }
}

private fun Context.findActivity(): Activity? {
    var context = this
    while (context is ContextWrapper) {
        if (context is Activity) return context
        context = context.baseContext
    }
    return null
}
