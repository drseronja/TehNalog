package com.tehnalog.app.util

/**
 * Normalizacija za pretragu: mala slova, bez dijakritike,
 * "đ"/"dj" se tretiraju isto ("Đorđe" = "Djordje" = "Dordje").
 */
fun String.searchKey(): String {
    val sb = StringBuilder(length)
    for (ch in lowercase()) {
        sb.append(
            when (ch) {
                'č', 'ć' -> 'c'
                'š' -> 's'
                'ž' -> 'z'
                'đ' -> 'd'
                else -> ch
            }
        )
    }
    return sb.toString().replace("dj", "d")
}

/** Svaka riječ iz upita mora postojati u tekstu (redoslijed nije bitan). */
fun matchesQuery(haystack: String, query: String): Boolean {
    val terms = query.searchKey().split(' ').filter { it.isNotBlank() }
    if (terms.isEmpty()) return true
    val key = haystack.searchKey()
    return terms.all { key.contains(it) }
}
