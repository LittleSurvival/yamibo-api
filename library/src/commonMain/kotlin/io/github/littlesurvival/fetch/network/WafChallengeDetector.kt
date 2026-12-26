package io.github.littlesurvival.fetch.network

import io.github.littlesurvival.waf.WafProvider

/**
 * Recognizes HTTP responses produced by Yamibo's edge WAF browser challenge.
 *
 * The detector is intentionally evidence-based and conservative. Requests routed through the
 * affected Baidu WAF edge have been observed to return HTTP 405 together with a small JavaScript
 * page that creates the `nox_jst_v1` cookie.
 * The same request succeeds after a real browser executes that page and the resulting cookie is
 * sent by the HTTP client.
 *
 * A status code alone is not sufficient evidence. Yamibo may legitimately return HTTP 405 for a
 * normal application-level failure, so this detector requires both a challenge-related status and
 * a known NOX response-body marker. Headers alone never trigger recovery.
 *
 * This object only classifies responses. It does not execute JavaScript, create or validate WAF
 * cookies, retry requests, or decide whether replaying a request is safe.
 */
internal object WafChallengeDetector {
    /** Status codes known to be used for an intercepted request on the affected edge route. */
    private const val CHALLENGE_STATUS_CODE = 405

    /**
     * Case-insensitive markers taken from observed Baidu NOX challenge responses.
     *
     * Deliberately avoid matching the broad word `nox`: the more specific markers reduce the risk
     * of treating unrelated forum content as a challenge page.
     */
    private val baiduNoxBodyMarkers = listOf(
        "__noxexpire",
        "/nox_",
        "gangplank_",
    )

    fun detect(statusCode: Int, body: String): WafProvider? {
        if (statusCode != CHALLENGE_STATUS_CODE) return null
        val content = body.lowercase()
        return if (baiduNoxBodyMarkers.any(content::contains)) WafProvider.BAIDU_NOX else null
    }
}
