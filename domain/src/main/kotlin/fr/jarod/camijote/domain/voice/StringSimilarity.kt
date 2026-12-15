package fr.jarod.camijote.domain.voice

import kotlin.math.max
import kotlin.math.min

private const val PREFIX_SCALE = 0.1
private const val MAX_PREFIX = 4
private const val THREE = 3.0
private const val PREFIX_BOOST_THRESHOLD = 0.7

/** Jaro-Winkler similarity between 0 (nothing in common) and 1 (identical). */
internal fun jaroWinkler(
    a: String,
    b: String,
): Double {
    val jaro = jaro(a, b)
    if (jaro < PREFIX_BOOST_THRESHOLD) return jaro
    val prefix = a.commonPrefixWith(b).length.coerceAtMost(MAX_PREFIX)
    return jaro + prefix * PREFIX_SCALE * (1 - jaro)
}

private fun jaro(
    a: String,
    b: String,
): Double {
    if (a == b) return 1.0
    val window = max(max(a.length, b.length) / 2 - 1, 0)
    val aMatched = BooleanArray(a.length)
    val bMatched = BooleanArray(b.length)
    val matches = markMatches(a, b, window, aMatched, bMatched)
    if (matches == 0) return 0.0
    val transpositions = countTranspositions(a, b, aMatched, bMatched) / 2
    val m = matches.toDouble()
    return (m / a.length + m / b.length + (m - transpositions) / m) / THREE
}

private fun markMatches(
    a: String,
    b: String,
    window: Int,
    aMatched: BooleanArray,
    bMatched: BooleanArray,
): Int {
    var matches = 0
    for (i in a.indices) {
        val from = max(0, i - window)
        val to = min(b.length - 1, i + window)
        val j = (from..to).firstOrNull { !bMatched[it] && b[it] == a[i] } ?: continue
        aMatched[i] = true
        bMatched[j] = true
        matches++
    }
    return matches
}

private fun countTranspositions(
    a: String,
    b: String,
    aMatched: BooleanArray,
    bMatched: BooleanArray,
): Int {
    val aChars = a.filterIndexed { i, _ -> aMatched[i] }
    val bChars = b.filterIndexed { i, _ -> bMatched[i] }
    return aChars.indices.count { aChars[it] != bChars[it] }
}
