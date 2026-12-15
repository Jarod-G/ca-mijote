package fr.jarod.camijote.ui.onboarding

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.jarod.camijote.R
import fr.jarod.camijote.domain.model.FunTone
import fr.jarod.camijote.domain.model.MealSchedule
import fr.jarod.camijote.notification.ReminderTexts
import fr.jarod.camijote.ui.settings.FunToneSelector
import fr.jarod.camijote.ui.settings.LeadTimeSelector
import fr.jarod.camijote.ui.settings.MealSchedulesEditor
import fr.jarod.camijote.ui.settings.SectionTitle
import fr.jarod.camijote.ui.settings.SwitchRow
import fr.jarod.camijote.ui.theme.CaMijoteTheme

@Composable
fun OnboardingRoute(viewModel: OnboardingViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val texts = remember(context) { ReminderTexts(context) }
    var notificationsGranted by remember { mutableStateOf(hasNotificationPermission(context)) }
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { notificationsGranted = it }
    OnboardingScreen(
        state = state,
        notificationsGranted = notificationsGranted,
        formatLead = texts::formatLead,
        actions =
            OnboardingActions(
                onEnableNotifications = { requestNotifications(launcher::launch) },
                onNext = viewModel::onNextClick,
                onBack = viewModel::onBackClick,
                onScheduleChange = viewModel::onScheduleChange,
                onLeadMinutesChange = viewModel::onLeadMinutesChange,
                onToneChange = viewModel::onToneChange,
                onFunEnabledChange = viewModel::onFunEnabledChange,
            ),
    )
}

private fun hasNotificationPermission(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED

private fun requestNotifications(launch: (String) -> Unit) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) launch(Manifest.permission.POST_NOTIFICATIONS)
}

data class OnboardingActions(
    val onEnableNotifications: () -> Unit,
    val onNext: () -> Unit,
    val onBack: () -> Unit,
    val onScheduleChange: (MealSchedule) -> Unit,
    val onLeadMinutesChange: (Int) -> Unit,
    val onToneChange: (FunTone) -> Unit,
    val onFunEnabledChange: (Boolean) -> Unit,
)

@Composable
fun OnboardingScreen(
    state: OnboardingUiState,
    notificationsGranted: Boolean,
    formatLead: (Int) -> String,
    actions: OnboardingActions,
    modifier: Modifier = Modifier,
) {
    Scaffold(modifier = modifier, bottomBar = { NavigationRow(state, actions) }) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                stringResource(R.string.onboarding_step, state.step + 1, OnboardingUiState.STEP_COUNT),
                style = MaterialTheme.typography.labelLarge,
            )
            when (state.step) {
                0 -> WelcomeStep(notificationsGranted, actions.onEnableNotifications)
                1 -> SchedulesStep(state, actions)
                else -> RemindersStep(state, formatLead, actions)
            }
        }
    }
}

@Composable
private fun NavigationRow(
    state: OnboardingUiState,
    actions: OnboardingActions,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (state.step > 0) {
            TextButton(onClick = actions.onBack) { Text(stringResource(R.string.action_back)) }
        } else {
            Text("")
        }
        Button(onClick = actions.onNext) {
            Text(stringResource(if (state.isLastStep) R.string.onboarding_finish else R.string.action_next))
        }
    }
}

@Composable
private fun WelcomeStep(
    notificationsGranted: Boolean,
    onEnableNotifications: () -> Unit,
) {
    Text(
        stringResource(R.string.onboarding_welcome_title),
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.primary,
    )
    Text(stringResource(R.string.onboarding_welcome_body), style = MaterialTheme.typography.bodyLarge)
    if (notificationsGranted) {
        Text(stringResource(R.string.onboarding_notifications_granted), style = MaterialTheme.typography.titleSmall)
    } else {
        OutlinedButton(onClick = onEnableNotifications) {
            Text(stringResource(R.string.onboarding_enable_notifications))
        }
    }
}

@Composable
private fun SchedulesStep(
    state: OnboardingUiState,
    actions: OnboardingActions,
) {
    Text(stringResource(R.string.onboarding_schedules_title), style = MaterialTheme.typography.headlineSmall)
    Text(stringResource(R.string.onboarding_schedules_body), style = MaterialTheme.typography.bodyMedium)
    MealSchedulesEditor(state.settings.schedules, actions.onScheduleChange)
}

@Composable
private fun RemindersStep(
    state: OnboardingUiState,
    formatLead: (Int) -> String,
    actions: OnboardingActions,
) {
    val settings = state.settings
    Text(stringResource(R.string.onboarding_reminders_title), style = MaterialTheme.typography.headlineSmall)
    SectionTitle(stringResource(R.string.settings_lead_title))
    LeadTimeSelector(settings.reminderLeadMinutes, formatLead, actions.onLeadMinutesChange)
    SwitchRow(
        stringResource(R.string.settings_fun_enabled),
        settings.funNotificationEnabled,
        actions.onFunEnabledChange,
    )
    if (settings.funNotificationEnabled) {
        SectionTitle(stringResource(R.string.settings_tone_title))
        FunToneSelector(settings.funTone, actions.onToneChange)
    }
}

@Preview(showBackground = true)
@Composable
private fun OnboardingSchedulesPreview() {
    CaMijoteTheme(dynamicColor = false) {
        OnboardingScreen(
            state = OnboardingUiState(step = 1),
            notificationsGranted = true,
            formatLead = { "$it min" },
            actions = OnboardingActions({}, {}, {}, {}, {}, {}, {}),
        )
    }
}
