package io.github.littlesurvival.core

import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class YamiboResultTest {
    @Test
    fun mappingSuccessPreservesRestRejectionsAndTransportErrors() {
        val failures = listOf(
            YamiboResult.ApiFailure(409, "conflict", "refresh", JsonPrimitive(7)),
            YamiboResult.Failure("invalid response"),
            YamiboResult.WafChallenge(405, "https://bbs.yamibo.com/"),
        )
        for (failure in failures) {
            val result: YamiboResult<String> = failure
            assertSame(failure, result.mapSuccess { error("unexpected success") })
            assertSame(failure, result.flatMapSuccess<String, Int> { error("unexpected success") })
        }
    }

    @Test
    fun flatMapSuccessReturnsTheNextResultWithoutWrappingIt() {
        val next = YamiboResult.ApiFailure(403, "access_denied", "denied")
        val result: YamiboResult<Int> = YamiboResult.Success(1).mapSuccess { it + 1 }.flatMapSuccess {
            assertEquals(2, it)
            next
        }
        assertSame(next, result)
    }
}
