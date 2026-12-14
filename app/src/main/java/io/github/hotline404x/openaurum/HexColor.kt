package io.github.hotline404x.openaurum

// Android uses AARRGGBB. The V60 and profiles store only RRGGBB.
internal fun parseHexColor(text: String): Int? {
    val digits = text.trim().removePrefix("#")
    if (digits.length != 6 && digits.length != 8) return null
    if (digits.any { it !in '0'..'9' && it !in 'a'..'f' && it !in 'A'..'F' }) return null
    return digits.takeLast(6).toInt(16)
}

internal fun hexColor(rgb: Int): String =
    "#" + (rgb and 0xffffff).toString(16).padStart(6, '0').uppercase()
