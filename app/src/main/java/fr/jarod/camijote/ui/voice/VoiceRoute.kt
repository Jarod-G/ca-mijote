package fr.jarod.camijote.ui.voice

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import fr.jarod.camijote.R

private const val LANGUAGE_TAG = "fr-FR"

/** Wires the view model to the Android pieces it cannot touch: permission prompt and system recognizer. */
@Composable
fun rememberVoiceActions(
    viewModel: VoiceViewModel,
    snackbar: SnackbarHostState,
): VoiceActions {
    val context = LocalContext.current
    val permission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission(), viewModel::onPermissionResult)
    val system =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            result.transcript()?.let(viewModel::onSystemTranscript)
        }
    val launchSystem =
        rememberUpdatedState { launchSystemRecognizer(context, system::launch, viewModel::onSystemRecognizerMissing) }
    ShowVoiceMessages(viewModel, snackbar) { launchSystem.value() }
    return remember(viewModel, context) {
        VoiceActions(
            onMicClick = { viewModel.onMicClick(hasAudioPermission(context)) },
            onStop = viewModel::onStopClick,
            onCancel = viewModel::onCancel,
            onRationaleConfirm = { permission.launch(Manifest.permission.RECORD_AUDIO) },
            onRationaleDismiss = viewModel::onRationaleDismiss,
            onConfirm = viewModel::onConfirm,
            rows =
                ReviewRowActions(
                    onDayChange = viewModel::onRowDayChange,
                    onSlotChange = viewModel::onRowSlotChange,
                    onDishChange = viewModel::onRowDishChange,
                    onDelete = viewModel::onRowDelete,
                ),
        )
    }
}

@Composable
private fun ShowVoiceMessages(
    viewModel: VoiceViewModel,
    snackbar: SnackbarHostState,
    onUseSystemRecognizer: () -> Unit,
) {
    val context = LocalContext.current
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { event ->
            val message = event.messageOrNull(context)
            if (message == null) onUseSystemRecognizer() else snackbar.showSnackbar(message)
        }
    }
}

private fun VoiceEvent.messageOrNull(context: Context): String? =
    when (this) {
        VoiceEvent.UseSystemRecognizer -> null
        VoiceEvent.NothingUnderstood -> context.getString(R.string.voice_nothing_understood)
        VoiceEvent.OutsideWindow -> context.getString(R.string.voice_outside_window)
        VoiceEvent.PermissionDenied -> context.getString(R.string.voice_permission_denied)
        VoiceEvent.NetworkFailure -> context.getString(R.string.voice_network_failure)
        VoiceEvent.RecognitionFailed -> context.getString(R.string.voice_failed)
        is VoiceEvent.Saved -> context.resources.getQuantityString(R.plurals.voice_saved, count, count)
    }

private fun hasAudioPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

private fun launchSystemRecognizer(
    context: Context,
    launch: (Intent) -> Unit,
    onMissing: () -> Unit,
) {
    val intent =
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, LANGUAGE_TAG)
            .putExtra(RecognizerIntent.EXTRA_PROMPT, context.getString(R.string.voice_example))
    try {
        launch(intent)
    } catch (_: ActivityNotFoundException) {
        onMissing()
    }
}

private fun ActivityResult.transcript(): String? =
    data
        ?.takeIf { resultCode == Activity.RESULT_OK }
        ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
        ?.firstOrNull()
