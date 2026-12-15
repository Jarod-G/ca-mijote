package fr.jarod.camijote.ui.onboarding

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import fr.jarod.camijote.ui.settings.SettingsCard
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
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = { NavigationRow(state, actions) },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            StepDots(state.step)
            AnimatedContent(
                targetState = state.step,
                transitionSpec = {
                    val forward = targetState > initialState
                    val direction = if (forward) 1 else -1
                    (slideInHorizontally { it * direction / 2 } + fadeIn()) togetherWith
                        (slideOutHorizontally { -it * direction / 2 } + fadeOut())
                },
                label = "step",
            ) { step ->
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    when (step) {
                        0 -> WelcomeStep(notificationsGranted, actions.onEnableNotifications)
                        1 -> SchedulesStep(state, actions)
                        else -> RemindersStep(state, formatLead, actions)
                    }
                }
            }
        }
    }
}

@Composable
private fun StepDots(step: Int) {
    Row(
        Modifier.fillMaxWidth().semantics {
            contentDescription = "${step + 1} / ${OnboardingUiState.STEP_COUNT}"
        },
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        repeat(OnboardingUiState.STEP_COUNT) { index ->
            val width by animateDpAsState(if (index == step) 36.dp else 12.dp, label = "dot")
            val color by animateColorAsState(
                if (index <= step) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                label = "dotColor",
            )
            Box(
                Modifier
                    .height(10.dp)
                    .width(width)
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}

@Composable
private fun NavigationRow(
    state: OnboardingUiState,
    actions: OnboardingActions,
) {
    val haptics = LocalHapticFeedback.current
    Row(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (state.step > 0) {
            TextButton(onClick = actions.onBack) { Text(stringResource(R.string.action_back)) }
        } else {
            Spacer(Modifier.width(1.dp))
        }
        Button(
            onClick = {
                haptics.performHapticFeedback(
                    if (state.isLastStep) HapticFeedbackType.Confirm else HapticFeedbackType.ContextClick,
                )
                actions.onNext()
            },
            modifier = Modifier.height(52.dp),
            shape = CircleShape,
        ) {
            Text(
                stringResource(if (state.isLastStep) R.string.onboarding_finish else R.string.action_next),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

@Composable
private fun Illustration(emoji: String) {
    Box(
        Modifier
            .size(112.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Text(emoji, style = MaterialTheme.typography.displayMedium)
    }
}

@Composable
private fun WelcomeStep(
    notificationsGranted: Boolean,
    onEnableNotifications: () -> Unit,
) {
    Illustration(stringResource(R.string.onboarding_emoji_welcome))
    Text(
        stringResource(R.string.onboarding_welcome_title),
        style = MaterialTheme.typography.displaySmall,
        color = MaterialTheme.colorScheme.primary,
    )
    Text(stringResource(R.string.onboarding_welcome_body), style = MaterialTheme.typography.bodyLarge)
    listOf(R.string.onboarding_feature_notif, R.string.onboarding_feature_voice, R.string.onboarding_feature_plan)
        .forEach { FeatureRow(stringResource(it)) }
    if (notificationsGranted) {
        Text(
            stringResource(R.string.onboarding_notifications_granted),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.secondary,
        )
    } else {
        FilledTonalButton(onClick = onEnableNotifications, shape = CircleShape) {
            Text(stringResource(R.string.onboarding_enable_notifications))
        }
    }
}

@Composable
private fun FeatureRow(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(16.dp),
    )
}

@Composable
private fun SchedulesStep(
    state: OnboardingUiState,
    actions: OnboardingActions,
) {
    Illustration(stringResource(R.string.onboarding_emoji_schedules))
    Text(stringResource(R.string.onboarding_schedules_title), style = MaterialTheme.typography.headlineMedium)
    Text(stringResource(R.string.onboarding_schedules_body), style = MaterialTheme.typography.bodyLarge)
    MealSchedulesEditor(state.settings.schedules, actions.onScheduleChange)
}

@Composable
private fun RemindersStep(
    state: OnboardingUiState,
    formatLead: (Int) -> String,
    actions: OnboardingActions,
) {
    val settings = state.settings
    Illustration(stringResource(R.string.onboarding_emoji_reminders))
    Text(stringResource(R.string.onboarding_reminders_title), style = MaterialTheme.typography.headlineMedium)
    SectionTitle(stringResource(R.string.settings_lead_title), emoji = stringResource(R.string.emoji_lead))
    SettingsCard { LeadTimeSelector(settings.reminderLeadMinutes, formatLead, actions.onLeadMinutesChange) }
    SectionTitle(stringResource(R.string.settings_fun_section), emoji = stringResource(R.string.emoji_fun))
    SettingsCard {
        SwitchRow(
            stringResource(R.string.settings_fun_enabled),
            settings.funNotificationEnabled,
            actions.onFunEnabledChange,
        )
        if (settings.funNotificationEnabled) FunToneSelector(settings.funTone, actions.onToneChange)
    }
}

@Preview(showBackground = true)
@Composable
private fun OnboardingSchedulesPreview() {
    CaMijoteTheme {
        OnboardingScreen(
            state = OnboardingUiState(step = 1),
            notificationsGranted = true,
            formatLead = { "$it min" },
            actions = OnboardingActions({}, {}, {}, {}, {}, {}, {}),
        )
    }
}
