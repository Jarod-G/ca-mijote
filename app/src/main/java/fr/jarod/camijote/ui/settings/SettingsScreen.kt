package fr.jarod.camijote.ui.settings

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.jarod.camijote.R
import fr.jarod.camijote.domain.model.FunTiming
import fr.jarod.camijote.domain.model.FunTone
import fr.jarod.camijote.domain.model.MealSchedule
import fr.jarod.camijote.domain.model.Settings
import fr.jarod.camijote.notification.ReminderTexts
import fr.jarod.camijote.ui.theme.CaMijoteTheme
import android.provider.Settings as AndroidSettings

@Composable
fun SettingsRoute(viewModel: SettingsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val texts = remember(context) { ReminderTexts(context) }
    var exactAllowed by remember { mutableStateOf(canScheduleExact(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { exactAllowed = canScheduleExact(context) }
    SettingsScreen(
        state = state,
        exactAlarmsMissing = !exactAllowed,
        formatLead = texts::formatLead,
        onScheduleChange = viewModel::onScheduleChange,
        onLeadMinutesChange = viewModel::onLeadMinutesChange,
        onToneChange = viewModel::onToneChange,
        onFunEnabledChange = viewModel::onFunEnabledChange,
        onFunTimingChange = viewModel::onFunTimingChange,
        onTestNotificationClick = viewModel::onTestNotificationClick,
        onAllowExactAlarmsClick = { openExactAlarmSettings(context) },
    )
}

private fun canScheduleExact(context: Context): Boolean =
    context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

private fun openExactAlarmSettings(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.startActivity(
            Intent(AndroidSettings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                .setData(android.net.Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    exactAlarmsMissing: Boolean,
    formatLead: (Int) -> String,
    onScheduleChange: (MealSchedule) -> Unit,
    onLeadMinutesChange: (Int) -> Unit,
    onToneChange: (FunTone) -> Unit,
    onFunEnabledChange: (Boolean) -> Unit,
    onFunTimingChange: (FunTiming) -> Unit,
    onTestNotificationClick: () -> Unit,
    onAllowExactAlarmsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text(stringResource(R.string.settings_title)) }) },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val settings = state.settings
            SectionTitle(stringResource(R.string.settings_schedules_title))
            MealSchedulesEditor(settings.schedules, onScheduleChange)
            SectionTitle(stringResource(R.string.settings_lead_title))
            LeadTimeSelector(settings.reminderLeadMinutes, formatLead, onLeadMinutesChange)
            FunSection(settings, onFunEnabledChange, onToneChange, onFunTimingChange)
            if (exactAlarmsMissing) {
                ExactAlarmHint(onAllowExactAlarmsClick)
            }
            Button(onClick = onTestNotificationClick) { Text(stringResource(R.string.settings_test_notification)) }
        }
    }
}

@Composable
private fun FunSection(
    settings: Settings,
    onFunEnabledChange: (Boolean) -> Unit,
    onToneChange: (FunTone) -> Unit,
    onFunTimingChange: (FunTiming) -> Unit,
) {
    SwitchRow(stringResource(R.string.settings_fun_enabled), settings.funNotificationEnabled, onFunEnabledChange)
    if (settings.funNotificationEnabled) {
        SectionTitle(stringResource(R.string.settings_tone_title))
        FunToneSelector(settings.funTone, onToneChange)
        SectionTitle(stringResource(R.string.settings_fun_timing_title))
        FunTimingSelector(settings.funTiming, onFunTimingChange)
    }
}

@Composable
private fun ExactAlarmHint(onAllowClick: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SectionTitle(stringResource(R.string.settings_exact_alarm_title))
        Text(stringResource(R.string.settings_exact_alarm_hint), style = MaterialTheme.typography.bodyMedium)
        OutlinedButton(onClick = onAllowClick) { Text(stringResource(R.string.settings_exact_alarm_action)) }
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsScreenPreview() {
    CaMijoteTheme(dynamicColor = false) {
        SettingsScreen(
            state = SettingsUiState(),
            exactAlarmsMissing = true,
            formatLead = { "$it min" },
            onScheduleChange = {},
            onLeadMinutesChange = {},
            onToneChange = {},
            onFunEnabledChange = {},
            onFunTimingChange = {},
            onTestNotificationClick = {},
            onAllowExactAlarmsClick = {},
        )
    }
}
