package io.github.littlesurvival.fetch

import io.github.littlesurvival.YamiboClient.AppPlatform
import io.github.littlesurvival.fetch.network.WafChallengeDetector
import io.github.littlesurvival.waf.ClientCookieStore
import io.github.littlesurvival.waf.CookieSession
import io.github.littlesurvival.waf.WafChallengeCoordinator
import io.github.littlesurvival.waf.WafRecoveryConfig
import io.github.littlesurvival.waf.WafRecoveryDisposition
import io.github.littlesurvival.waf.WafResolution
import io.ktor.client.HttpClient
import io.ktor.client.plugins.api.SendingRequest
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.client.plugins.timeout
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.prepareRequest
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.HttpStatement
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.URLProtocol
import io.ktor.http.Url
import io.ktor.http.isSuccess
import io.ktor.utils.io.readRemaining
import kotlinx.io.readByteArray

internal expect fun createPlatformHttpClient(): HttpClient

internal expect fun createPlatformHttpClientNoRedirect(): HttpClient

internal expect val currentAppPlatform: AppPlatform?

// Ktor may preserve an explicit Cookie header on probe redirects. Check every outgoing hop.
internal val ProbeOriginGuard = createClientPlugin("YamiboProbeOrigin") {
    on(SendingRequest) { request, _ ->
        val target = request.url.build()
        require(target.protocol == URLProtocol.HTTPS && target.host == "bbs.yamibo.com" && target.port == 443 &&
            target.user == null && target.password == null) {
            "WAF probe outside forum origin"
        }
    }
}

internal class BufferedFile(val contentType: String, val bytes: ByteArray, val contentRange: String?)

internal data class BufferedHttpResponse(
    val status: HttpStatusCode,
    val body: String,
    val recoveryDisposition: WafRecoveryDisposition? = null,
    val cookies: List<String> = emptyList(),
    val file: BufferedFile? = null,
) {
    val challenge = WafChallengeDetector.detect(status.value, body)

    override fun toString() = "BufferedHttpResponse(status=$status)"
}

/** Forum and bookshelf requests share one session and never follow redirects. */
internal class FetchFactory(
    private val timeoutMillis: Long,
    internal val cookieStore: ClientCookieStore,
    private val recoveryCoordinator: WafChallengeCoordinator?,
    private val recoveryConfig: WafRecoveryConfig,
    private val origin: Url,
    private val client: HttpClient = createPlatformHttpClientNoRedirect(),
    private val probeClient: HttpClient = createPlatformHttpClient(),
) {
    fun close() {
        // Ktor lets in-flight requests finish. Invalidate their login before closing the engines.
        cookieStore.clearAuthenticationCookies()
        client.close()
        if (probeClient !== client) probeClient.close()
    }

    private suspend fun prepare(
        httpClient: HttpClient,
        method: HttpMethod,
        url: String,
        session: CookieSession,
        scopes: Set<String> = emptySet(),
        probeNox: String? = null,
        block: HttpRequestBuilder.() -> Unit = {},
    ): HttpStatement {
        val target = Url(url)
        require(target.protocol == origin.protocol && target.host == origin.host && target.port == origin.port &&
            target.user == null && target.password == null) {
            "Request outside configured forum origin"
        }
        return httpClient.prepareRequest(target) {
            this.method = method
            headers[HttpHeaders.UserAgent] = USER_AGENT
            val cookies = if (probeNox == null) cookieStore.headerFor(session, target, scopes)
                else cookieStore.probeHeader(session, probeNox)
            cookies?.let { headers[HttpHeaders.Cookie] = it }
            timeout {
                requestTimeoutMillis = timeoutMillis
                connectTimeoutMillis = timeoutMillis
                socketTimeoutMillis = timeoutMillis
            }
            block()
        }
    }

    /** Only GET may be retried once after a verified challenge. Never repeat a write. */
    suspend fun performBuffered(
        method: HttpMethod,
        url: String,
        session: CookieSession = cookieStore.openSession(),
        scopes: Set<String> = emptySet(),
        expectImage: Boolean = false,
        fileLimit: Int? = null,
        block: HttpRequestBuilder.() -> Unit = {},
    ): BufferedHttpResponse {
        suspend fun send() = prepare(client, method, url, session, scopes, block = block).execute { response ->
            val cookies = response.headers.getAll(HttpHeaders.SetCookie).orEmpty()
            val type = response.headers[HttpHeaders.ContentType]?.substringBefore(';')?.trim()?.lowercase()
            val captcha = expectImage && response.status == HttpStatusCode.OK && type?.startsWith("image/") == true
            val file = fileLimit != null && response.status.isSuccess() && type != "application/json"
            if (captcha || file) {
                val bytes = response.boundedBytes(fileLimit ?: MAX_CAPTCHA_BYTES, requireFileHeaders = file)
                BufferedHttpResponse(response.status, "", cookies = cookies,
                    file = BufferedFile(requireNotNull(type), bytes, response.headers[HttpHeaders.ContentRange]))
            } else if (expectImage || fileLimit != null) {
                // A short byte-range request can still receive a larger JSON rejection or WAF page.
                BufferedHttpResponse(response.status, response.boundedBytes(MAX_FILE_ERROR_BYTES).decodeToString())
            } else {
                BufferedHttpResponse(response.status, response.bodyAsText(), cookies = cookies)
            }
        }

        val first = send()
        val provider = first.challenge ?: return first
        val coordinator = recoveryCoordinator ?: return first
        val resolution = coordinator.resolve(
            provider = provider,
            statusCode = first.status.value,
            userAgent = USER_AGENT,
            session = session,
        ) { candidate ->
            // The WAF probe uses only the HTTP status, without app headers or request data.
            prepare(probeClient, HttpMethod.Get, recoveryConfig.safeProbeUrl, session, probeNox = candidate)
                .execute { it.status.isSuccess() }
        }

        val noxVersion = when (resolution) {
            is WafResolution.Unavailable -> return first.copy(recoveryDisposition = resolution.disposition)
            is WafResolution.Verified -> resolution.noxVersion
        }
        if (method != HttpMethod.Get) {
            return first.copy(recoveryDisposition = WafRecoveryDisposition.REPLAY_NOT_ALLOWED)
        }
        val replay = send()
        if (replay.challenge == null) return replay
        cookieStore.updateNoxIfCurrent(session, null, noxVersion)
        return replay.copy(recoveryDisposition = WafRecoveryDisposition.VERIFICATION_FAILED)
    }

    private companion object {
        const val MAX_CAPTCHA_BYTES = 4 * 1024 * 1024
        const val MAX_FILE_ERROR_BYTES = 256 * 1024
        const val USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/114.0.0.0 Safari/537.36"
    }
}

/** Validate the declared size before reading and stop even if a server sends extra data. */
private suspend fun HttpResponse.boundedBytes(limit: Int, requireFileHeaders: Boolean = false): ByteArray {
    require(headers.getAll(HttpHeaders.ContentEncoding).orEmpty().all { it.trim().equals("identity", ignoreCase = true) })
    val length = headers[HttpHeaders.ContentLength]?.let { requireNotNull(it.toLongOrNull()) }
    if (requireFileHeaders) {
        require(length != null)
        val disposition = headers[HttpHeaders.ContentDisposition]?.substringBefore(';')?.trim()?.lowercase()
        require(disposition == "attachment" || disposition == "inline")
    }
    require(length == null || length in 0..limit.toLong())
    val expected = length ?: limit.toLong()
    val bytes = bodyAsChannel().readRemaining(expected + 1).readByteArray()
    require(bytes.size.toLong() <= expected && (length == null || bytes.size.toLong() == length))
    return bytes
}
