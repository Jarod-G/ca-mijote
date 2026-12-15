package fr.jarod.camijote.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import fr.jarod.camijote.data.mapper.parseFunMessageCatalog
import fr.jarod.camijote.domain.funmessage.FunMessageCatalog
import fr.jarod.camijote.domain.funmessage.FunMessagePicker
import fr.jarod.camijote.domain.repository.FunMessageRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

/** Reads phrases from [readCatalogJson] (the bundled asset) and keeps the sent history in DataStore. */
internal class DataStoreFunMessageRepository(
    private val dataStore: DataStore<Preferences>,
    private val readCatalogJson: () -> String,
    private val json: Json = Json,
) : FunMessageRepository {
    private val historySerializer = ListSerializer(String.serializer())

    override suspend fun catalog(): FunMessageCatalog =
        withContext(Dispatchers.IO) { parseFunMessageCatalog(readCatalogJson(), json) }

    override suspend fun recentlySent(): List<String> = decode(dataStore.data.first()[HISTORY_KEY])

    override suspend fun markSent(template: String) {
        dataStore.edit { prefs ->
            val updated = (listOf(template) + decode(prefs[HISTORY_KEY])).take(FunMessagePicker.HISTORY_SIZE)
            prefs[HISTORY_KEY] = json.encodeToString(historySerializer, updated)
        }
    }

    private fun decode(raw: String?): List<String> = raw?.let { json.decodeFromString(historySerializer, it) }.orEmpty()

    private companion object {
        val HISTORY_KEY = stringPreferencesKey("fun_history")
    }
}
