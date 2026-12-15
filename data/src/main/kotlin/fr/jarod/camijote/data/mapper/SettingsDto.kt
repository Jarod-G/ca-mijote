package fr.jarod.camijote.data.mapper

import fr.jarod.camijote.domain.model.FunTiming
import fr.jarod.camijote.domain.model.FunTone
import fr.jarod.camijote.domain.model.MealSchedule
import fr.jarod.camijote.domain.model.MealSlot
import fr.jarod.camijote.domain.model.Settings
import kotlinx.serialization.Serializable
import java.time.LocalTime

@Serializable
internal data class MealScheduleDto(
    val slot: String,
    val enabled: Boolean,
    val weekdayTime: String,
    val weekendTime: String,
)

@Serializable
internal data class SettingsDto(
    val schedules: List<MealScheduleDto>,
    val reminderLeadMinutes: Int,
    val funTone: String,
    val funNotificationEnabled: Boolean,
    val funTiming: String,
    val dynamicColors: Boolean = false,
)

internal fun Settings.toDto(): SettingsDto =
    SettingsDto(
        schedules =
            schedules.map {
                MealScheduleDto(it.slot.name, it.enabled, it.weekdayTime.toString(), it.weekendTime.toString())
            },
        reminderLeadMinutes = reminderLeadMinutes,
        funTone = funTone.name,
        funNotificationEnabled = funNotificationEnabled,
        funTiming = funTiming.name,
        dynamicColors = dynamicColors,
    )

/** Unknown enum names fall back to the defaults so an older or newer stored value never crashes the app. */
internal fun SettingsDto.toDomain(): Settings {
    val defaults = Settings.DEFAULT
    return Settings(
        schedules = MealSlot.entries.map { slot -> schedules.firstOrNull { it.slot == slot.name }.toSchedule(slot) },
        reminderLeadMinutes = reminderLeadMinutes,
        funTone = FunTone.entries.firstOrNull { it.name == funTone } ?: defaults.funTone,
        funNotificationEnabled = funNotificationEnabled,
        funTiming = FunTiming.entries.firstOrNull { it.name == funTiming } ?: defaults.funTiming,
        dynamicColors = dynamicColors,
    )
}

private fun MealScheduleDto?.toSchedule(slot: MealSlot): MealSchedule {
    val default = checkNotNull(Settings.DEFAULT.scheduleOf(slot))
    return if (this == null) {
        default
    } else {
        MealSchedule(slot, enabled, LocalTime.parse(weekdayTime), LocalTime.parse(weekendTime))
    }
}
