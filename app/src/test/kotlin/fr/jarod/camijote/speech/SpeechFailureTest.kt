package fr.jarod.camijote.speech

import android.speech.SpeechRecognizer
import org.junit.Assert.assertEquals
import org.junit.Test

class SpeechFailureTest {
    @Test
    fun `recognizer error codes are grouped by what the user can do`() {
        assertEquals(SpeechFailure.NOTHING_HEARD, speechFailureOf(SpeechRecognizer.ERROR_NO_MATCH))
        assertEquals(SpeechFailure.NOTHING_HEARD, speechFailureOf(SpeechRecognizer.ERROR_SPEECH_TIMEOUT))
        assertEquals(SpeechFailure.NETWORK, speechFailureOf(SpeechRecognizer.ERROR_NETWORK))
        assertEquals(SpeechFailure.PERMISSION, speechFailureOf(SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS))
        assertEquals(SpeechFailure.OTHER, speechFailureOf(SpeechRecognizer.ERROR_AUDIO))
    }
}
