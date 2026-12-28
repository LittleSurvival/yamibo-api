package io.github.littlesurvival.dto.model

import io.github.littlesurvival.dto.payload.isValidSpacePassword

/** Explicit choices for a blog write. Omit the entire choice to preserve an existing audience. */
sealed class BlogPrivacy(internal val value: Int) {
    data object Public : BlogPrivacy(0)
    data object Friends : BlogPrivacy(1)

    /** Discuz resolves names, not numeric ids. If none resolve, the server makes the blog private. */
    class Readers(names: List<String>) : BlogPrivacy(2) {
        val names = names.toList()

        init {
            require(this.names.isNotEmpty() && this.names.all { name ->
                name.isNotEmpty() && name != "0" && name.none { it == ',' || it.isWhitespace() || it.isISOControl() }
            })
        }

        internal val targetNames = this.names.joinToString(" ")
        override fun toString(): String = "BlogPrivacy.Readers(****)"
    }

    data object Private : BlogPrivacy(3)

    /** Native writes trim the password and reject "0". The saved password is never returned. */
    class Password(val password: String) : BlogPrivacy(4) {
        init {
            require(password.isValidSpacePassword() && password == password.trim() && password != "0")
        }

        override fun toString(): String = "BlogPrivacy.Password(****)"
    }
}
