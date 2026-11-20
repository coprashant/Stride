package com.stride.app.core.oem

// Phone makers grouped by how their battery manager behaves
enum class Oem(val label: String, val aggressive: Boolean) {
    XIAOMI("Xiaomi, Redmi, POCO", true),
    SAMSUNG("Samsung", true),
    ONEPLUS("OnePlus", true),
    OPPO("Oppo", true),
    REALME("Realme", true),
    VIVO("Vivo, iQOO", true),
    HUAWEI("Huawei", true),
    HONOR("Honor", true),
    TRANSSION("Tecno, Infinix, itel", true),
    ASUS("Asus", true),
    OTHER("Other or stock Android", false)
}

// Pure matching so it is easy to reason about
object OemDetector {

    fun detect(manufacturer: String?, brand: String?): Oem {
        val text = ((manufacturer ?: "") + " " + (brand ?: "")).lowercase()
        return when {
            has(text, "xiaomi", "redmi", "poco", "blackshark") -> Oem.XIAOMI
            has(text, "samsung") -> Oem.SAMSUNG
            has(text, "oneplus") -> Oem.ONEPLUS
            has(text, "realme") -> Oem.REALME
            has(text, "oppo") -> Oem.OPPO
            has(text, "vivo", "iqoo") -> Oem.VIVO
            has(text, "honor", "hihonor") -> Oem.HONOR
            has(text, "huawei") -> Oem.HUAWEI
            has(text, "tecno", "infinix", "itel", "transsion") -> Oem.TRANSSION
            has(text, "asus") -> Oem.ASUS
            else -> Oem.OTHER
        }
    }

    private fun has(text: String, vararg names: String): Boolean = names.any { text.contains(it) }
}
