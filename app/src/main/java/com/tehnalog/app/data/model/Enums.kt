package com.tehnalog.app.data.model

/**
 * Šifarnici naloga. U bazi i u backupu se čuva [Enum.name] (npr. "IN_PROGRESS"),
 * a korisniku se prikazuje [label].
 */
enum class OrderStatus(val label: String) {
    NOT_STARTED("Nije počelo"),
    IN_PROGRESS("U toku"),
    DONE("Završeno"),
}

enum class OrderType(val label: String) {
    SUPPORT("Podrška"),
    FIELD_WORK("Terenski rad"),
    WARRANTY_CLAIM("Reklamacija/Garancija"),
    INSPECTION("Pregled"),
}

enum class Category(val label: String) {
    CCTV("Video nadzor"),
    ACCESS_CONTROL("Kontrola pristupa"),
    FIRE_ALARM("Vatrodojava"),
    BARRIERS("Rampe"),
    IT_NETWORK("IT/Mreže"),
    OTHER("Ostalo"),
}

enum class Priority(val label: String, val rank: Int) {
    URGENT("Hitno", 0),
    NORMAL("Normalno", 1),
    LOW("Nisko", 2),
}

enum class Billing(val label: String) {
    UNDEFINED("Nije određeno"),
    WARRANTY("U garanciji"),
    BILLABLE("Naplaćuje se"),
}

/** Sigurno pretvaranje teksta u enum – nepoznata vrijednost daje [default]. */
inline fun <reified T : Enum<T>> enumOrDefault(name: String?, default: T): T =
    enumValues<T>().firstOrNull { it.name == name } ?: default

enum class Currency(val label: String) {
    BAM("BAM"),
    EUR("EUR"),
}
