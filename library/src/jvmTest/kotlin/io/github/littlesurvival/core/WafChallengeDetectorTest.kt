package io.github.littlesurvival.core

import io.github.littlesurvival.fetch.network.WafChallengeDetector
import io.github.littlesurvival.waf.WafProvider
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class WafChallengeDetectorTest {
    @Test
    fun onlyRecognizesChallengeMarkersWithTheExpectedStatus() {
        for (marker in listOf("window.__noxExpire=30", "/nox_20260413.js", "gangplank_20251103.js")) {
            val body = "<script>$marker</script>"
            assertEquals(WafProvider.BAIDU_NOX, WafChallengeDetector.detect(405, body))
            for (status in listOf(200, 403, 503)) {
                assertNull(WafChallengeDetector.detect(status, body))
            }
        }
    }

    @Test
    fun plain405AndEmptyBodiesDoNotTriggerRecovery() {
        assertNull(WafChallengeDetector.detect(405, ""))
        assertNull(WafChallengeDetector.detect(405, "<html><body>Method Not Allowed</body></html>"))
    }
}
