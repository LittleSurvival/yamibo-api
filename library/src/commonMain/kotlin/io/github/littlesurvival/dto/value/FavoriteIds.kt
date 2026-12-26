package io.github.littlesurvival.dto.value

import okio.ByteString.Companion.encodeUtf8

object FavoriteIds {
    // Unicode White_Space as matched by PHP PCRE /\s+/u, including NEL and non-breaking spaces.
    private val whitespace = Regex("[\u0009-\u000D\u0020\u0085\u00A0\u1680\u2000-\u200A\u2028\u2029\u202F\u205F\u3000]+")

    fun rss(query: String, scopeFid: ForumId?): String {
        val keyword = query.replace(whitespace, " ").trim(' ').lowercase()
        val digest = "${scopeFid?.value ?: 0}\n$keyword".encodeUtf8().sha256().hex()
        return "rss/$digest"
    }
}
