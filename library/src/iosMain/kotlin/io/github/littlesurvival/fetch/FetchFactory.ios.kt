package io.github.littlesurvival.fetch

import io.github.littlesurvival.YamiboClient.AppPlatform
import io.ktor.client.*
import io.ktor.client.engine.darwin.*
import io.ktor.client.plugins.*

internal actual val currentAppPlatform: AppPlatform? = AppPlatform.IOS

internal actual fun createPlatformHttpClient(): HttpClient =
        HttpClient(Darwin) {
            install(HttpTimeout)
            engine { configureRequest { setAllowsCellularAccess(true) } }
        }

internal actual fun createPlatformHttpClientNoRedirect(): HttpClient =
        HttpClient(Darwin) {
            install(HttpTimeout)
            followRedirects = false
            engine { configureRequest { setAllowsCellularAccess(true) } }
        }
