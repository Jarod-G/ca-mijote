package fr.jarod.camijote.speech

import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.Flow

sealed interface SpeechEvent {
    /** Microphone volume, from 0 (silence) to 1 (loud). */
    data class Level(
        val value: Float,
    ) : SpeechEvent

    data class Partial(
        val text: String,
    ) : SpeechEvent

    data class Final(
        val text: String,
    ) : SpeechEvent

    data class Failed(
        val reason: SpeechFailure,
    ) : SpeechEvent
}

enum class SpeechFailure {
    NOTHING_HEARD,
    NETWORK,
    PERMISSION,
    OTHER,
}

internal fun speechFailureOf(errorCode: Int): SpeechFailure =
    when (errorCode) {
        SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> SpeechFailure.NOTHING_HEARD
        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> SpeechFailure.NETWORK
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> SpeechFailure.PERMISSION
        else -> SpeechFailure.OTHER
    }

/** Source of dictated text, hiding the Android recognizer so screens and view models stay testable. */
interface SpeechInput {
    /**
     * `false` when no recognition service can run in-app; the caller then falls back to the system
     * recognizer dialog.
     */
    val isAvailable: Boolean

    /** Starts listening when collected and stops when the collection ends. Ends after a final result or a failure. */
    fun listen(): Flow<SpeechEvent>

    /** Asks the running [listen] to finish and deliver what was heard so far. */
    fun stop()
}
