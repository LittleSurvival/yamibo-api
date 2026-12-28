package io.github.littlesurvival.fetch

import io.github.littlesurvival.YamiboClient.AppPlatform
import io.ktor.client.*
import io.ktor.client.engine.cio.*
import io.ktor.client.plugins.*

internal actual val currentAppPlatform: AppPlatform? = null

internal actual fun createPlatformHttpClient(): HttpClient =
        HttpClient(CIO) {
            install(HttpTimeout)
            install(ProbeOriginGuard)
        }

internal actual fun createPlatformHttpClientNoRedirect(): HttpClient =
        HttpClient(CIO) {
            install(HttpTimeout)
            followRedirects = false
        }
