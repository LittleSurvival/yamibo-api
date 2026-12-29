package io.github.littlesurvival.waf

import io.ktor.http.URLProtocol
import io.ktor.http.Url
import io.ktor.http.encodedPath
import io.ktor.http.parseServerSetCookieHeader

/** A request keeps its login generation across a WAF probe and a possible GET replay. */
internal class CookieSession(val login: Any, val sequence: Long, val noxVersion: Long)

/** Only the named grant from a validated response may be added to the session. */
internal class DiscuzGrant private constructor(
    val suffix: String,
    val scope: String,
    val lifetimeMillis: Long?,
) {
    companion object {
        fun post(tid: Int, pid: Int) = DiscuzGrant("postpw_$pid", "thread:$tid", null)
        fun blog(blogId: Int) = DiscuzGrant("rest_pwd_blog_$blogId", "blogs", 3_600_000)
        fun image(hash: String) = DiscuzGrant("seccode$hash", "code:$hash", 600_000)
        fun question(hash: String) = DiscuzGrant("secqaa$hash", "question:$hash", 600_000)

        private val managed = Regex(
            "[A-Za-z0-9_-]*(?:postpw_[0-9]+|(?:rest|view)_pwd_blog_[0-9]+|seccodecS[0-9a-f]+|secqaaqS[0-9a-f]+)"
        )
        fun isManaged(name: String) = managed.matches(name)
    }
}

/** Keep the exact PHP-encoded value. Ktor parses cookie attributes, never re-encodes the value. */
internal class DiscuzCookie private constructor(
    val grant: DiscuzGrant,
    val sequence: Long,
    val header: String,
    val path: String,
    val expiresAt: Long,
) {
    fun appliesTo(target: Url, scopes: Set<String>, now: Long): Boolean =
        expiresAt > now && (grant.scope in scopes || grant.suffix in scopes) && pathMatches(target, path)

    companion object {
        private val prefix = Regex("[A-Za-z0-9_-]*")
        private val postGrant = Regex("[0-9a-f]{32}")
        private val blogGrant = Regex("[0-9]{10}\\.[a-f0-9]{64}")

        fun parse(
            grant: DiscuzGrant,
            sequence: Long,
            source: Url,
            line: String,
            now: Long,
        ): DiscuzCookie? {
            val raw = line.substringBefore(';')
            val name = raw.substringBefore('=')
            if ('=' !in raw || !name.endsWith(grant.suffix) || !prefix.matches(name.removeSuffix(grant.suffix))) return null
            val value = raw.substringAfter('=')
            if (grant.suffix.startsWith("postpw_") && value.isNotEmpty() && !postGrant.matches(value)) return null
            if (value.length > 4096 || value.any { it !in '!'..'~' || it in ",\"\\" }) return null
            val cookie = runCatching { parseServerSetCookieHeader(line) }.getOrNull() ?: return null
            if (cookie.name != name || cookie.secure && source.protocol != URLProtocol.HTTPS) return null
            val domain = cookie.domain?.trimStart('.')?.lowercase()
            val host = source.host.lowercase()
            if (domain != null && host != domain && !host.endsWith(".$domain")) return null
            val path = cookie.path ?: source.encodedPath.substringBeforeLast('/').ifEmpty { "/" }
            if (!path.startsWith('/') || !pathMatches(source, path)) return null
            val expiry = cookie.maxAge?.let { now + it * 1000L } ?: cookie.expires?.timestamp ?: Long.MAX_VALUE
            val limit = grant.lifetimeMillis?.let { now + it } ?: Long.MAX_VALUE
            // The blog grant is a session cookie whose signed value also carries a fixed Unix expiry.
            val deadline = if (grant.scope == "blogs" && value.isNotEmpty()) {
                if (!blogGrant.matches(value)) return null
                value.substringBefore('.').toLong() * 1000L
            } else null
            val expiresAt = if (value.isEmpty()) 0 else minOf(expiry, limit, deadline ?: Long.MAX_VALUE)
            return DiscuzCookie(grant, sequence, raw, path, expiresAt)
        }

        private fun pathMatches(target: Url, path: String) =
            target.encodedPath == path || target.encodedPath.startsWith(path.trimEnd('/') + "/")
    }
}
