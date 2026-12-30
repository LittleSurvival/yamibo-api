package io.github.littlesurvival.waf

import io.ktor.http.Url
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet

/** Owns the client's single composed Cookie header and NOX soft-expiry metadata. */
internal class ClientCookieStore {
    private val state = MutableStateFlow(CookieState())

    fun setAuthenticationCookies(rawHeader: String) {
        replaceAuthentication(rawHeader)
    }

    fun importCookies(rawHeader: String, issuedAtEpochMillis: Long) {
        replaceAuthentication(rawHeader, extractNoxValue(rawHeader), issuedAtEpochMillis)
    }

    fun clearAuthenticationCookies() {
        replaceAuthentication("", resetSession = true)
    }

    private fun replaceAuthentication(
        rawHeader: String,
        importedNox: String? = null,
        issuedAtEpochMillis: Long? = null,
        resetSession: Boolean = false,
    ) {
        // App snapshots can be stale. Never re-import an unlock or a verification cookie.
        val pairs = parsePairs(rawHeader).filterNot { (name, _) ->
            name.equals(NOX_COOKIE_NAME, ignoreCase = true) || DiscuzGrant.isManaged(name)
        }
        val authenticationHeader = pairs.joinToString("; ") { (name, value) -> "$name=$value" }
        val identity = pairs.filter { (name, _) ->
            name == "auth" || name.endsWith("_auth") || name == "saltkey" || name.endsWith("_saltkey")
        }.takeIf { entries -> entries.any { (k, v) -> (k == "auth" || k.endsWith("_auth")) && v.isNotEmpty() } }
            .orEmpty().ifEmpty { pairs }.sortedBy { it.first }
        state.update { current ->
            val currentNox = extractNoxValue(current.header)
            // Empty identities represent the same guest until logout or close explicitly resets the session.
            val sameLogin = !resetSession && current.identity == identity
            current.copy(
                login = if (sameLogin) current.login else Any(),
                identity = identity,
                grants = if (sameLogin) current.grants else emptyMap(),
                header = compose(authenticationHeader, importedNox ?: currentNox),
                noxVersion = if (importedNox != null && importedNox != currentNox) current.noxVersion + 1 else current.noxVersion,
                noxIssuedAtEpochMillis = if (importedNox != null && importedNox != currentNox) {
                    issuedAtEpochMillis
                } else {
                    current.noxIssuedAtEpochMillis
                },
            )
        }
    }

    fun setNoxCookie(value: String, issuedAtEpochMillis: Long) {
        val normalized = normalizeNoxValue(value)
            ?: throw IllegalArgumentException("Invalid NOX cookie value")
        state.update { current ->
            current.copy(
                header = compose(withoutNox(current.header), normalized),
                noxIssuedAtEpochMillis = issuedAtEpochMillis,
                noxVersion = current.noxVersion + 1,
            )
        }
    }

    fun clearNoxCookie() {
        state.update { current ->
            current.copy(header = withoutNox(current.header), noxIssuedAtEpochMillis = null, noxVersion = current.noxVersion + 1)
        }
    }

    /** A candidate is sent only to the trusted probe, never to concurrent API calls. */
    fun probeHeader(session: CookieSession, candidate: String): String {
        val current = state.value
        check(current.login === session.login && current.noxVersion == session.noxVersion)
        return compose(withoutNox(current.header), requireNotNull(normalizeNoxValue(candidate)))
    }

    /** A late verifier or failed replay must not overwrite a newer login or clearance. */
    fun updateNoxIfCurrent(session: CookieSession, value: String?, expectedVersion: Long = session.noxVersion): Long? {
        val normalized = value?.let { requireNotNull(normalizeNoxValue(it)) }
        while (true) {
            val current = state.value
            if (current.login !== session.login || current.noxVersion != expectedVersion) return null
            val next = current.copy(
                header = compose(withoutNox(current.header), normalized),
                noxIssuedAtEpochMillis = normalized?.let { currentEpochMillis() },
                noxVersion = current.noxVersion + 1,
            )
            if (state.compareAndSet(current, next)) return next.noxVersion
        }
    }

    fun currentHeader(): String? = state.value.header.ifEmpty { null }

    fun openSession(): CookieSession {
        val current = state.updateAndGet { it.copy(sequence = it.sequence + 1) }
        return CookieSession(current.login, current.sequence, current.noxVersion)
    }

    fun isCurrent(session: CookieSession) = state.value.login === session.login

    /** No grants on WAF/browser requests or unrelated API routes. */
    fun headerFor(session: CookieSession, target: Url, scopes: Set<String> = emptySet()): String? {
        val current = state.value
        check(current.login === session.login) { "Login changed during request" }
        if (scopes.isEmpty()) return current.header.ifEmpty { null }
        val now = currentEpochMillis()
        return buildList {
            if (current.header.isNotEmpty()) add(current.header)
            current.grants.values.filter { it.appliesTo(target, scopes, now) }.forEach { add(it.header) }
        }.joinToString("; ").ifEmpty { null }
    }

    fun receive(
        session: CookieSession,
        source: Url,
        headers: List<String>,
        grant: DiscuzGrant,
    ): Boolean {
        val now = currentEpochMillis()
        val cookie = headers.flatMap { it.split(cookieBoundary) }
            .mapNotNull { DiscuzCookie.parse(grant, session.sequence, source, it, now) }
            .lastOrNull() ?: return false
        val result = state.updateAndGet { current ->
            val previous = current.grants[grant.suffix]
            if (current.login !== session.login || previous != null && previous.sequence >= session.sequence) {
                return@updateAndGet current
            }
            // Keep the ordering of revocations, too. An unrelated refresh must not let a
            // late response restore a revoked grant. Only appliesTo can send a live cookie.
            val grants = current.grants.toMutableMap()
            if (previous == null && grants.size >= 64) {
                val oldest = grants.minBy { it.value.sequence }
                if (oldest.value.sequence >= session.sequence) return@updateAndGet current
                grants.remove(oldest.key)
            }
            grants[grant.suffix] = cookie
            current.copy(grants = grants)
        }
        return result.grants[grant.suffix] === cookie && cookie.expiresAt > now
    }

    fun isNoxSoftExpired(nowEpochMillis: Long, softLifetimeMillis: Long): Boolean {
        val current = state.value
        val issuedAt = current.noxIssuedAtEpochMillis ?: return true
        return extractNoxValue(current.header) == null ||
            nowEpochMillis - issuedAt >= softLifetimeMillis
    }

    private data class CookieState(
        val login: Any = Any(),
        val identity: List<Pair<String, String>> = emptyList(),
        val sequence: Long = 0,
        val grants: Map<String, DiscuzCookie> = emptyMap(),
        val header: String = "",
        val noxIssuedAtEpochMillis: Long? = null,
        val noxVersion: Long = 0L,
    )

    companion object {
        const val NOX_COOKIE_NAME = "nox_jst_v1"
        // A folded Discuz Set-Cookie line may also contain a comma inside Expires.
        private val cookieBoundary = Regex(",[ \t]*(?=[A-Za-z0-9_-]+=)")

        fun extractNoxValue(rawCookieHeader: String): String? =
            parsePairs(rawCookieHeader)
                .lastOrNull { (name, _) -> name.equals(NOX_COOKIE_NAME, ignoreCase = true) }
                ?.second
                ?.let(::normalizeNoxValue)

        fun normalizeNoxValue(value: String): String? {
            val normalized = value.trim()
            if (normalized.isEmpty() || normalized.length > 4_096) return null
            if (normalized.any { it <= '\u001f' || it == '\u007f' || it == ';' || it.isWhitespace() }) {
                return null
            }
            return normalized
        }

        fun withoutNox(rawCookieHeader: String): String =
            parsePairs(rawCookieHeader)
                .filterNot { (name, _) -> name.equals(NOX_COOKIE_NAME, ignoreCase = true) }
                .joinToString("; ") { (name, value) -> "$name=$value" }

        private fun compose(authenticationHeader: String, noxValue: String?): String =
            buildList {
                if (authenticationHeader.isNotEmpty()) add(authenticationHeader)
                if (noxValue != null) add("$NOX_COOKIE_NAME=$noxValue")
            }.joinToString("; ")

        private fun parsePairs(rawCookieHeader: String): List<Pair<String, String>> =
            rawCookieHeader
                .replace("\r", "")
                .replace("\n", "")
                .split(';')
                .mapNotNull { segment ->
                    val separator = segment.indexOf('=')
                    if (separator <= 0) return@mapNotNull null
                    val name = segment.substring(0, separator).trim()
                    val value = segment.substring(separator + 1).trim()
                    if (name.isEmpty() || name.any { it.isWhitespace() || it <= '\u001f' }) null
                    else name to value
                }
    }
}
