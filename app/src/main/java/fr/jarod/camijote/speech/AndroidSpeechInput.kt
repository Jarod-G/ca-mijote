package fr.jarod.camijote.speech

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.ProducerScope
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import javax.inject.Inject

private const val LANGUAGE_TAG = "fr-FR"
private const val MIN_RMS_DB = -2f
private const val RMS_RANGE_DB = 12f

/** Recognizer chain: on-device first, then the default service; `false` for [isAvailable] if neither exists. */
class AndroidSpeechInput
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : SpeechInput {
        @Volatile private var active: SpeechRecognizer? = null

        private val onDevice: Boolean
            get() =
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    SpeechRecognizer.isOnDeviceRecognitionAvailable(context)

        override val isAvailable: Boolean
            get() = onDevice || SpeechRecognizer.isRecognitionAvailable(context)

        override fun listen(): Flow<SpeechEvent> =
            callbackFlow {
                val recognizer = createRecognizer()
                active = recognizer
                recognizer.setRecognitionListener(listenerFor(this))
                recognizer.startListening(recognizerIntent())
                awaitClose {
                    active = null
                    recognizer.destroy()
                }
            }

        override fun stop() {
            active?.stopListening()
        }

        private fun createRecognizer(): SpeechRecognizer =
            if (onDevice && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
            } else {
                SpeechRecognizer.createSpeechRecognizer(context)
            }

        private fun recognizerIntent() =
            Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, LANGUAGE_TAG)
                .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)

        private fun listenerFor(scope: ProducerScope<SpeechEvent>) =
            object : RecognitionListener {
                override fun onPartialResults(partialResults: Bundle?) {
                    firstText(partialResults)?.let { scope.trySend(SpeechEvent.Partial(it)) }
                }

                override fun onResults(results: Bundle?) {
                    val text = firstText(results)
                    scope.trySend(
                        if (text == null) SpeechEvent.Failed(SpeechFailure.NOTHING_HEARD) else SpeechEvent.Final(text),
                    )
                    scope.close()
                }

                override fun onError(error: Int) {
                    scope.trySend(SpeechEvent.Failed(speechFailureOf(error)))
                    scope.close()
                }

                override fun onRmsChanged(rmsdB: Float) {
                    scope.trySend(SpeechEvent.Level(((rmsdB - MIN_RMS_DB) / RMS_RANGE_DB).coerceIn(0f, 1f)))
                }

                override fun onReadyForSpeech(params: Bundle?) = Unit

                override fun onBeginningOfSpeech() = Unit

                override fun onBufferReceived(buffer: ByteArray?) = Unit

                override fun onEndOfSpeech() = Unit

                override fun onEvent(
                    eventType: Int,
                    params: Bundle?,
                ) = Unit
            }

        private fun firstText(bundle: Bundle?): String? =
            bundle
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                ?.takeIf { it.isNotBlank() }
    }
