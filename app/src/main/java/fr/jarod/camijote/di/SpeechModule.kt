package fr.jarod.camijote.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import fr.jarod.camijote.speech.AndroidSpeechInput
import fr.jarod.camijote.speech.SpeechInput
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class SpeechModule {
    @Binds
    @Singleton
    abstract fun speechInput(impl: AndroidSpeechInput): SpeechInput
}
