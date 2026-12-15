package fr.jarod.camijote.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import fr.jarod.camijote.domain.funmessage.FunMessagePicker
import fr.jarod.camijote.domain.planning.DuplicateCurrentWeek
import fr.jarod.camijote.domain.planning.PurgePastWeeks
import fr.jarod.camijote.domain.planning.ResolveDishRef
import fr.jarod.camijote.domain.planning.SavePlannedMeal
import fr.jarod.camijote.domain.reminder.GetNextReminder
import fr.jarod.camijote.domain.reminder.PrepareReminder
import fr.jarod.camijote.domain.repository.DishRepository
import fr.jarod.camijote.domain.repository.FunMessageRepository
import fr.jarod.camijote.domain.repository.PlanningRepository
import fr.jarod.camijote.domain.repository.SettingsRepository
import java.time.Clock

@Module
@InstallIn(SingletonComponent::class)
object UseCaseModule {
    @Provides
    fun savePlannedMeal(
        planning: PlanningRepository,
        clock: Clock,
    ) = SavePlannedMeal(planning, clock)

    @Provides
    fun resolveDishRef(dishes: DishRepository) = ResolveDishRef(dishes)

    @Provides
    fun duplicateCurrentWeek(
        planning: PlanningRepository,
        clock: Clock,
    ) = DuplicateCurrentWeek(planning, clock)

    @Provides
    fun purgePastWeeks(
        planning: PlanningRepository,
        clock: Clock,
    ) = PurgePastWeeks(planning, clock)

    @Provides
    fun getNextReminder(
        settings: SettingsRepository,
        planning: PlanningRepository,
        clock: Clock,
    ) = GetNextReminder(settings, planning, clock)

    @Provides
    fun prepareReminder(
        planning: PlanningRepository,
        dishes: DishRepository,
        settings: SettingsRepository,
        funMessages: FunMessageRepository,
    ) = PrepareReminder(planning, dishes, settings, funMessages, FunMessagePicker())
}
