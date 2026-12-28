package io.github.littlesurvival.fetch

import io.github.littlesurvival.YamiboClient.AppPlatform
import io.ktor.client.*
import io.ktor.client.engine.darwin.*
import io.ktor.client.plugins.*

internal actual val currentAppPlatform: AppPlatform? = AppPlatform.IOS

internal actual fun createPlatformHttpClient(): HttpClient = darwinClient(probe = true)

internal actual fun createPlatformHttpClientNoRedirect(): HttpClient = darwinClient(probe = false)

private fun darwinClient(probe: Boolean): HttpClient = HttpClient(Darwin) {
    install(HttpTimeout)
    followRedirects = probe
    if (probe) install(ProbeOriginGuard)
    engine {
        configureSession {
            // Avoid reading or writing login-bound grants in the app-wide cookie store.
            setHTTPCookieStorage(null)
            setHTTPShouldSetCookies(false)
        }
        configureRequest { setAllowsCellularAccess(true) }
    }
}
