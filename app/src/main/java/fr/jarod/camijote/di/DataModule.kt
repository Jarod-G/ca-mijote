package fr.jarod.camijote.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import fr.jarod.camijote.data.CaMijoteData
import fr.jarod.camijote.domain.repository.DishRepository
import fr.jarod.camijote.domain.repository.FunMessageRepository
import fr.jarod.camijote.domain.repository.PlanningRepository
import fr.jarod.camijote.domain.repository.SettingsRepository
import fr.jarod.camijote.time.SystemDefaultZoneClock
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataModule {
    @Provides
    @Singleton
    fun clock(): Clock = SystemDefaultZoneClock

    @Provides
    @Singleton
    fun data(
        @ApplicationContext context: Context,
    ): CaMijoteData = CaMijoteData(context)

    @Provides
    fun settings(data: CaMijoteData): SettingsRepository = data.settings

    @Provides
    fun dishes(data: CaMijoteData): DishRepository = data.dishes

    @Provides
    fun planning(data: CaMijoteData): PlanningRepository = data.planning

    @Provides
    fun funMessages(data: CaMijoteData): FunMessageRepository = data.funMessages
}
