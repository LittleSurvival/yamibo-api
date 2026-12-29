package io.github.littlesurvival.dto.payload

import io.github.littlesurvival.dto.value.FormHash

/** The server also checks length after native filtering and escaping. */
data class BlogClassPayload(val formHash: FormHash, val className: String) {
    init {
        require(formHash.value.isNotBlank() && className.isNotBlank())
        require(className.none { it < ' ' || it == '\u007f' })
        require(className.count { !it.isLowSurrogate() } <= 40)
    }

    override fun toString(): String = "BlogClassPayload(****)"
}

data class DeleteBlogClassPayload(val formHash: FormHash) {
    init { require(formHash.value.isNotBlank()) }
}
