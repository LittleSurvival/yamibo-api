package io.github.littlesurvival.waf

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitView
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCSignatureOverride
import platform.CoreGraphics.CGRectZero
import kotlinx.cinterop.readValue
import platform.Foundation.NSError
import platform.Foundation.NSHTTPCookie
import platform.Foundation.NSURL
import platform.Foundation.NSURLRequest
import platform.WebKit.WKNavigation
import platform.WebKit.WKNavigationAction
import platform.WebKit.WKNavigationActionPolicy
import platform.WebKit.WKNavigationDelegateProtocol
import platform.WebKit.WKWebView
import platform.WebKit.WKWebViewConfiguration
import platform.WebKit.WKWebsiteDataStore
import platform.darwin.NSObject
import kotlin.coroutines.resume

internal actual val platformNoxWebViewSupported: Boolean = true

internal actual fun clearPlatformNoxCookie() {
    val store = WKWebsiteDataStore.defaultDataStore().httpCookieStore
    store.getAllCookies { cookies ->
        cookies.orEmpty()
            .filterIsInstance<NSHTTPCookie>()
            .filter { it.isForumClearance() }
            .forEach { store.deleteCookie(it, completionHandler = null) }
    }
}

private class NoxNavigationDelegate(
    private val onError: () -> Unit,
) : NSObject(), WKNavigationDelegateProtocol {
    @ObjCSignatureOverride
    override fun webView(
        webView: WKWebView,
        didFailNavigation: WKNavigation?,
        withError: NSError,
    ) {
        onError()
    }

    @ObjCSignatureOverride
    override fun webView(
        webView: WKWebView,
        didFailProvisionalNavigation: WKNavigation?,
        withError: NSError,
    ) {
        onError()
    }

    @ObjCSignatureOverride
    override fun webView(
        webView: WKWebView,
        decidePolicyForNavigationAction: WKNavigationAction,
        decisionHandler: (platform.WebKit.WKNavigationActionPolicy) -> Unit,
    ) {
        val allowed = isAllowedYamiboUrl(decidePolicyForNavigationAction.request.URL)
        decisionHandler(
            if (allowed) {
                WKNavigationActionPolicy.WKNavigationActionPolicyAllow
            } else {
                WKNavigationActionPolicy.WKNavigationActionPolicyCancel
            }
        )
        if (!allowed) onError()
    }
}

@OptIn(ExperimentalForeignApi::class)
@Composable
internal actual fun PlatformNoxWebView(
    request: WafBrowserRequest,
    modifier: Modifier,
    onCookieHeader: (String) -> Unit,
    onError: () -> Unit,
) {
    val webViewState = remember(request.id) { mutableStateOf<WKWebView?>(null) }
    val delegate = remember(request.id) { NoxNavigationDelegate(onError) }

    LaunchedEffect(request.id) {
        var lastSubmittedNox: String? = null
        while (true) {
            val webView = webViewState.value
            if (webView != null) {
                val header = readCookieHeader(webView)
                val nox = ClientCookieStore.extractNoxValue(header)
                if (nox != null && nox != lastSubmittedNox) {
                    lastSubmittedNox = nox
                    webView.stopLoading()
                    onCookieHeader(header)
                    return@LaunchedEffect
                }
            }
            delay(COOKIE_POLL_INTERVAL_MILLIS)
        }
    }

    DisposableEffect(request.id) {
        onDispose {
            webViewState.value?.apply {
                stopLoading()
                navigationDelegate = null
            }
            webViewState.value = null
        }
    }

    UIKitView(
        modifier = modifier,
        factory = {
            val configuration = WKWebViewConfiguration().apply {
                websiteDataStore = WKWebsiteDataStore.nonPersistentDataStore()
            }
            WKWebView(frame = CGRectZero.readValue(), configuration = configuration).apply {
                customUserAgent = request.userAgent
                navigationDelegate = delegate
                webViewState.value = this
                val target = NSURL(string = request.url)
                if (isAllowedYamiboUrl(target)) loadRequest(NSURLRequest(target)) else onError()
            }
        },
        update = { webViewState.value = it },
    )
}

private suspend fun readCookieHeader(webView: WKWebView): String =
    suspendCancellableCoroutine { continuation ->
        webView.configuration.websiteDataStore.httpCookieStore.getAllCookies { cookies ->
            val header = cookies.orEmpty()
                .filterIsInstance<NSHTTPCookie>()
                .filter { it.isForumClearance() }
                .joinToString("; ") { cookie -> "${cookie.name}=${cookie.value}" }
            if (continuation.isActive) continuation.resume(header)
        }
    }

private fun NSHTTPCookie.isForumClearance() =
    name.equals(ClientCookieStore.NOX_COOKIE_NAME, ignoreCase = true) &&
        domain.trimStart('.').lowercase() in setOf("bbs.yamibo.com", "yamibo.com")

private fun isAllowedYamiboUrl(url: NSURL?): Boolean =
    url != null && url.scheme.equals("https", ignoreCase = true) &&
        url.host.equals("bbs.yamibo.com", ignoreCase = true) &&
        url.user == null && url.password == null && (url.port?.intValue ?: 443) == 443

private const val COOKIE_POLL_INTERVAL_MILLIS = 250L
