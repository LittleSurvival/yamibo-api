package io.github.littlesurvival.dto.payload

/** PHP counts Unicode code points rather than bytes or UTF-16 code units. */
internal fun String.isValidSpacePassword(): Boolean {
    if (length !in 1..20 || any { it == '\u0000' || it == '\r' || it == '\n' }) return false
    var count = 0
    var index = 0
    while (index < length) {
        val c = this[index++]
        if (c.isLowSurrogate()) return false
        if (c.isHighSurrogate() && getOrNull(index++)?.isLowSurrogate() != true) return false
        if (++count > 10) return false
    }
    return true
}
