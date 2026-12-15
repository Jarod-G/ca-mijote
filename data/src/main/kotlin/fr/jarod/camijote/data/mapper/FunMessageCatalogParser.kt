package fr.jarod.camijote.data.mapper

import fr.jarod.camijote.domain.funmessage.FunMessageCatalog
import fr.jarod.camijote.domain.funmessage.ToneMessages
import fr.jarod.camijote.domain.model.DishCategory
import fr.jarod.camijote.domain.model.FunTone
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

private const val ANY_KEY = "ANY"

/** Parses `fun_messages.json`: `{ "TONE": { "CATEGORY": ["phrase", ...], "ANY": [...] } }`. */
internal fun parseFunMessageCatalog(
    raw: String,
    json: Json = Json,
): FunMessageCatalog {
    val serializer =
        MapSerializer(String.serializer(), MapSerializer(String.serializer(), ListSerializer(String.serializer())))
    val tones = json.decodeFromString(serializer, raw)
    return FunMessageCatalog(
        FunTone.entries.mapNotNull { tone -> tones[tone.name]?.let { tone to it.toToneMessages() } }.toMap(),
    )
}

private fun Map<String, List<String>>.toToneMessages(): ToneMessages =
    ToneMessages(
        any = this[ANY_KEY].orEmpty(),
        byCategory =
            DishCategory.entries
                .mapNotNull { category -> this[category.name]?.let { category to it } }
                .toMap(),
    )
