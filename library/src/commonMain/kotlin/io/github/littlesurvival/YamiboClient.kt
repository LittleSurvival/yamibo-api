package io.github.littlesurvival

import io.github.littlesurvival.fetch.FetchFactory
import io.github.littlesurvival.rest.ForumApi
import io.github.littlesurvival.rest.HomeApi
import io.github.littlesurvival.rest.MiscApi
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.SearchApi
import io.github.littlesurvival.waf.ClientCookieStore
import io.github.littlesurvival.waf.WafChallengeCoordinator
import io.github.littlesurvival.waf.WafRecoveryConfig
import io.github.littlesurvival.waf.clearPlatformNoxCookie
import io.github.littlesurvival.waf.currentEpochMillis
import io.ktor.http.URLProtocol
import io.ktor.http.Url

/**
 * Type-safe client for the Discuz REST plugin. Entry points mirror script/mod/selector paths.
 * The supplied base URL is the plugin's v1 directory, including any forum installation subpath.
 */
class YamiboClient(
    val timeoutMillis: Long = 30_000L,
    private val wafRecoveryConfig: WafRecoveryConfig = WafRecoveryConfig(),
    apiBaseUrl: String = "https://bbs.yamibo.com/source/plugin/yami_restful_api/v1/",
) {
    // Browser recovery is deliberately restricted to the Yamibo origin by the platform host.
    private val recoveryConfig = Url(apiBaseUrl).let { url ->
        if (url.protocol == URLProtocol.HTTPS && url.host == "bbs.yamibo.com" && url.port == 443) {
            wafRecoveryConfig
        } else {
            wafRecoveryConfig.copy(enabled = false)
        }
    }
    internal val cookieStore = ClientCookieStore()
    internal val wafCoordinator = WafChallengeCoordinator(recoveryConfig, cookieStore)

    private val fetcher = FetchFactory(
        FetchFactory.Device.DESKTOP,
        timeoutMillis,
        cookieStore,
        wafCoordinator,
        recoveryConfig,
    )
    private val transport = RestTransport(fetcher, apiBaseUrl)

    val forum = ForumApi(transport)
    val home = HomeApi(transport)
    val search = SearchApi(transport)
    val misc = MiscApi(transport)

    /**
     * Updates the client's cookie header. Routine calls preserve the client-managed NOX entry.
     * Set [importNox] only for a complete snapshot from a trusted app-owned platform WebView; a
     * valid `nox_jst_v1` in that snapshot replaces the current entry.
     */
    fun setCookie(cookie: String, importNox: Boolean = false) {
        if (importNox) {
            cookieStore.importCookies(cookie, currentEpochMillis())
        } else {
            cookieStore.setAuthenticationCookies(cookie)
        }
    }

    /**
     * Clears caller-managed authentication cookies.
     *
     * The API-managed `nox_jst_v1` clearance cookie is preserved by default because it is not
     * authentication state. Set [clearNox] only for a full network-cookie reset.
     */
    fun clearCookies(clearNox: Boolean = false) {
        cookieStore.clearAuthenticationCookies()
        if (clearNox) {
            cookieStore.clearNoxCookie()
            clearPlatformNoxCookie()
        }
    }

    /** Cancels active WAF recovery and releases client-owned runtime work. */
    fun close() {
        wafCoordinator.close()
        fetcher.close()
    }

}
