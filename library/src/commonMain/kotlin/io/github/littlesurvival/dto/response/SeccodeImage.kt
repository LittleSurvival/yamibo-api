package io.github.littlesurvival.dto.response

/** Session-bound image. Re-fetching the same challenge replaces its server cookie. */
class SeccodeImage internal constructor(val contentType: String, val bytes: ByteArray) {
    internal companion object {
        fun matches(type: String, bytes: ByteArray): Boolean {
            fun startsWith(vararg signature: Int) = bytes.size > signature.size &&
                signature.indices.all { bytes[it] == signature[it].toByte() }
            return when (type) {
                "image/png" -> startsWith(137, 80, 78, 71, 13, 10, 26, 10)
                "image/jpeg" -> startsWith(255, 216, 255)
                "image/gif" -> startsWith(71, 73, 70, 56, 57, 97) || startsWith(71, 73, 70, 56, 55, 97)
                "image/bmp" -> startsWith(66, 77)
                else -> false
            }
        }
    }
}
