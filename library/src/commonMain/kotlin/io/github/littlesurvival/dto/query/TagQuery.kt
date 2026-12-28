package io.github.littlesurvival.dto.query

import io.github.littlesurvival.dto.value.TagId

enum class TagContentType(internal val value: String) { Threads("thread"), Blogs("blog") }

data class TagQuery(val tagId: TagId, val type: TagContentType? = null, val page: Int = 1)

/** Native lookup trims ASCII whitespace and checks the name in UTF-8 bytes. */
class TagNameQuery(name: String, val type: TagContentType? = null, val page: Int = 1) {
    val name: String = name.trim(' ', '\t', '\n', '\r', '\u000B')

    init {
        require(page > 0)
        val bytes = this.name.encodeToByteArray()
        require(bytes.size in 1..20 && bytes.decodeToString() == this.name)
        // PHP's byte-oriented pattern allows non-ASCII bytes, word characters, hyphens and whitespace.
        require(this.name.all {
            it >= '\u007f' || it.isLetterOrDigit() || it == '_' || it == '-' || it == ' ' || it in '\t'..'\r'
        })
    }
}
