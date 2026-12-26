package io.github.littlesurvival.core

import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertSame

class YamiboResultTest {
    // This is the exhaustive set of cases exposed by 1.1.x consumers.
    private fun legacyMessage(result: YamiboResult<String>): String = when (result) {
        is YamiboResult.Success -> result.value
        is YamiboResult.Failure -> result.reason
        is YamiboResult.WafChallenge -> result.message()
        is YamiboResult.NoPermission -> result.reason
        YamiboResult.Maintenance -> result.message()
        YamiboResult.NotLoggedIn -> result.message()
    }

    @Test
    fun restRejectionsReachExistingFailureHandlersAndRetainTheirMetadata() {
        val rejection = YamiboResult.ApiFailure(409, "conflict", "refresh", JsonPrimitive(7))
        val result: YamiboResult<String> = rejection
        assertEquals("refresh", legacyMessage(result))
        assertSame(rejection, result.mapSuccess { it.length })
        assertSame(rejection, result.flatMapSuccess { YamiboResult.Success(it.length) })
        assertNotEquals<YamiboResult.Failure>(YamiboResult.Failure("refresh"), rejection)
        assertNotEquals(rejection, YamiboResult.ApiFailure(409, "conflict", "refresh", JsonPrimitive(8)))
    }

    @Test
    fun failureKeepsCopyAndDestructuring() {
        val cause = IllegalStateException("offline")
        val failure = YamiboResult.Failure("request failed", cause)
        val (reason, exception) = failure
        assertEquals("request failed", reason)
        assertSame(cause, exception)
        assertEquals(failure, failure.copy())
        assertEquals(YamiboResult.Failure("retry", cause), failure.copy(reason = "retry"))
        assertEquals(YamiboResult.Failure(reason), failure.copy(exception = null))
    }
}
