package fr.jarod.camijote.domain.text

import java.text.Normalizer
import java.util.Locale

private val COMBINING_MARKS = Regex("\\p{M}+")

/** Lowercase form without accents, used to compare or search texts regardless of accents and case. */
fun String.normalizedForSearch(): String =
    Normalizer
        .normalize(trim().lowercase(Locale.ROOT), Normalizer.Form.NFD)
        .replace(COMBINING_MARKS, "")
