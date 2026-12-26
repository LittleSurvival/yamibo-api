package io.github.littlesurvival.fetch

import io.github.littlesurvival.YamiboClient.AppPlatform
import io.github.littlesurvival.fetch.network.WafChallengeDetector
import io.github.littlesurvival.waf.ClientCookieStore
import io.github.littlesurvival.waf.WafChallengeCoordinator
import io.github.littlesurvival.waf.WafRecoveryConfig
import io.github.littlesurvival.waf.WafRecoveryDisposition
import io.github.littlesurvival.waf.WafResolution
import io.ktor.client.HttpClient
import io.ktor.client.plugins.timeout
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.request
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.Url
import io.ktor.http.isSuccess

internal expect fun createPlatformHttpClient(): HttpClient

internal expect fun createPlatformHttpClientNoRedirect(): HttpClient

internal expect val currentAppPlatform: AppPlatform?

internal data class BufferedHttpResponse(
    val status: HttpStatusCode,
    val body: String,
    val recoveryDisposition: WafRecoveryDisposition? = null,
) {
    val challenge = WafChallengeDetector.detect(status.value, body)
}

/** Forum and bookshelf requests share one session and never follow redirects. */
internal class FetchFactory(
    private val timeoutMillis: Long,
    private val cookieStore: ClientCookieStore,
    private val recoveryCoordinator: WafChallengeCoordinator?,
    private val recoveryConfig: WafRecoveryConfig,
    private val origin: Url,
    private val client: HttpClient = createPlatformHttpClientNoRedirect(),
    private val probeClient: HttpClient = createPlatformHttpClient(),
) {
    fun close() {
        client.close()
        if (probeClient !== client) probeClient.close()
    }

    private suspend fun perform(
        httpClient: HttpClient,
        method: HttpMethod,
        url: String,
        block: HttpRequestBuilder.() -> Unit = {},
    ): HttpResponse {
        val target = Url(url)
        require(target.protocol == origin.protocol && target.host == origin.host && target.port == origin.port) {
            "Request outside configured forum origin"
        }
        return httpClient.request(target) {
            this.method = method
            headers[HttpHeaders.UserAgent] = USER_AGENT
            cookieStore.currentHeader()?.let { headers[HttpHeaders.Cookie] = it }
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
        block: HttpRequestBuilder.() -> Unit = {},
    ): BufferedHttpResponse {
        suspend fun send(): BufferedHttpResponse {
            val response = perform(client, method, url, block)
            return BufferedHttpResponse(response.status, response.bodyAsText())
        }

        val first = send()
        val provider = first.challenge ?: return first
        val coordinator = recoveryCoordinator ?: return first
        val resolution = coordinator.resolve(
            provider = provider,
            statusCode = first.status.value,
            url = url,
            userAgent = USER_AGENT,
            cookieHeader = cookieStore.currentHeader().orEmpty(),
        ) {
            // The WAF probe uses only the HTTP status, without app headers or request data.
            perform(probeClient, HttpMethod.Get, recoveryConfig.safeProbeUrl).status.isSuccess()
        }

        if (resolution is WafResolution.Unavailable) {
            return first.copy(recoveryDisposition = resolution.disposition)
        }
        if (method != HttpMethod.Get) {
            return first.copy(recoveryDisposition = WafRecoveryDisposition.REPLAY_NOT_ALLOWED)
        }
        val replay = send()
        if (replay.challenge == null) return replay
        cookieStore.clearNoxCookie()
        return replay.copy(recoveryDisposition = WafRecoveryDisposition.VERIFICATION_FAILED)
    }

    private companion object {
        const val USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/114.0.0.0 Safari/537.36"
    }
}
