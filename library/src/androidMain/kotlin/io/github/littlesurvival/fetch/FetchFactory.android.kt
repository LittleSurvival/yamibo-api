package io.github.littlesurvival.fetch

import io.github.littlesurvival.YamiboClient.AppPlatform
import io.github.littlesurvival.waf.WafRecoveryConfig
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import java.io.IOException
import java.util.concurrent.TimeUnit
import okhttp3.ConnectionPool
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.RequestBody
import okio.BufferedSink

internal actual val currentAppPlatform: AppPlatform? = AppPlatform.ANDROID

internal actual fun createPlatformHttpClient(): HttpClient =
    createAndroidHttpClient(probeOrigin = WafRecoveryConfig().safeProbeUrl.toHttpUrl())

internal actual fun createPlatformHttpClientNoRedirect(): HttpClient = createAndroidHttpClient()

internal fun createAndroidHttpClient(probeOrigin: HttpUrl? = null): HttpClient =
    HttpClient(OkHttp) {
        install(HttpTimeout) {
            connectTimeoutMillis = 100_000L
            socketTimeoutMillis = 100_000L
        }
        followRedirects = probeOrigin != null
        engine {
            // Share connections across Ktor timeout variants, never across SDK sessions.
            val pool = ConnectionPool(5, 1, TimeUnit.MINUTES)
            config {
                connectionPool(pool)
                cookieJar(CookieJar.NO_COOKIES)
                retryOnConnectionFailure(false)
            }
            addInterceptor { chain ->
                val request = chain.request()
                // Ktor retains an explicit Cookie header when following probe redirects.
                if (probeOrigin != null && request.url.resolve("/") != probeOrigin) {
                    throw IOException("WAF probe outside forum origin")
                }
                val body = request.body ?: return@addInterceptor chain.proceed(request)
                // A 503 with Retry-After: 0 can replay writes even with connection retries off.
                val singleUse = object : RequestBody() {
                    override fun contentType() = body.contentType()
                    override fun contentLength() = body.contentLength()
                    override fun writeTo(sink: BufferedSink) = body.writeTo(sink)
                    override fun isOneShot() = true
                }
                chain.proceed(request.newBuilder().method(request.method, singleUse).build())
            }
            addNetworkInterceptor { chain ->
                // Only FetchFactory may replay a GET after a verified WAF challenge.
                val response = chain.proceed(chain.request())
                if (response.code == 503 && response.request.body == null &&
                    response.header("Retry-After")?.toLongOrNull() == 0L
                ) {
                    response.newBuilder().removeHeader("Retry-After").build()
                } else {
                    response
                }
            }
        }
    }
