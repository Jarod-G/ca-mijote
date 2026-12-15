package fr.jarod.camijote.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import fr.jarod.camijote.data.mapper.SettingsDto
import fr.jarod.camijote.data.mapper.toDomain
import fr.jarod.camijote.data.mapper.toDto
import fr.jarod.camijote.domain.model.Settings
import fr.jarod.camijote.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.time.format.DateTimeParseException

internal class DataStoreSettingsRepository(
    private val dataStore: DataStore<Preferences>,
    private val json: Json = Json,
) : SettingsRepository {
    override val settings: Flow<Settings> = dataStore.data.map { decode(it[SETTINGS_KEY]) }

    override val onboardingDone: Flow<Boolean> = dataStore.data.map { it[ONBOARDING_KEY] ?: false }

    override suspend fun update(transform: (Settings) -> Settings) {
        dataStore.edit { prefs ->
            val updated = transform(decode(prefs[SETTINGS_KEY]))
            prefs[SETTINGS_KEY] = json.encodeToString(SettingsDto.serializer(), updated.toDto())
        }
    }

    override suspend fun completeOnboarding() {
        dataStore.edit { it[ONBOARDING_KEY] = true }
    }

    /** Falls back to the defaults when nothing is stored or the stored value cannot be read. */
    private fun decode(raw: String?): Settings =
        raw?.let {
            try {
                json.decodeFromString(SettingsDto.serializer(), it).toDomain()
            } catch (_: SerializationException) {
                null
            } catch (_: DateTimeParseException) {
                null
            }
        } ?: Settings.DEFAULT

    private companion object {
        val SETTINGS_KEY = stringPreferencesKey("settings")
        val ONBOARDING_KEY = booleanPreferencesKey("onboarding_done")
    }
}
