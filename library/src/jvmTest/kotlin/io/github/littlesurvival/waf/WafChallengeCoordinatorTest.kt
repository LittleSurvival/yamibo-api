package io.github.littlesurvival.waf

import io.github.littlesurvival.YamiboClient
import java.util.UUID
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class WafChallengeCoordinatorTest {
    @Test
    fun changeOfLoginCancelsTheOldBrowserAndDoesNotShareItsVerification(): Unit = runBlocking {
        val store = ClientCookieStore()
        val coordinator = WafChallengeCoordinator(WafRecoveryConfig(challengeTimeoutMillis = 3_000), store)
        val firstClearance = UUID.randomUUID().toString()
        val secondClearance = UUID.randomUUID().toString()
        store.setAuthenticationCookies("auth=${UUID.randomUUID()}")
        coordinator.setHostAvailability(mounted = true, isForeground = true)
        val verifying = CompletableDeferred<Unit>()
        val first = async {
            coordinator.resolveRequest {
                verifying.complete(Unit)
                awaitCancellation()
            }
        }
        val old = coordinator.awaitVerification().request
        coordinator.submitCookie(old.id, "nox_jst_v1=$firstClearance")
        withTimeout(2_000L) { verifying.await() }
        assertFalse(firstClearance in store.currentHeader().orEmpty())

        store.setAuthenticationCookies("auth=${UUID.randomUUID()}")
        coordinator.authenticationChanged()
        val rejected = withTimeout(2_000L) { assertIs<WafResolution.Unavailable>(first.await()) }
        assertEquals(WafRecoveryDisposition.CANCELLED, rejected.disposition)
        val second = async { coordinator.resolveRequest { true } }
        val next = coordinator.awaitVerification().request
        assertTrue(next.id != old.id)
        coordinator.submitCookie(old.id, "nox_jst_v1=$firstClearance")
        coordinator.submitCookie(next.id, "nox_jst_v1=$secondClearance")
        assertIs<WafResolution.Verified>(second.await())
        assertTrue(secondClearance in store.currentHeader().orEmpty())
        assertFalse(firstClearance in store.currentHeader().orEmpty())
        coordinator.close()
    }

    @Test
    fun concurrentGuestRequestsShareOneBrowserFlightAcrossCookieSync() = runBlocking {
        val client = YamiboClient(wafRecoveryConfig = WafRecoveryConfig(challengeTimeoutMillis = 2_000L))
        val coordinator = client.wafCoordinator
        coordinator.setHostAvailability(mounted = true, isForeground = true)
        var verifierCalls = 0

        try {
            val first = async { coordinator.resolveRequest { verifierCalls++; true } }
            val state = coordinator.awaitVerification()
            client.setCookie("")
            val second = async(start = CoroutineStart.UNDISPATCHED) {
                coordinator.resolveRequest { verifierCalls++; true }
            }

            coordinator.submitCookie(state.request.id, "nox_jst_v1=synthetic")

            assertIs<WafResolution.Verified>(first.await())
            assertIs<WafResolution.Verified>(second.await())
            assertEquals(1, verifierCalls)
        } finally {
            client.close()
        }
    }

    @Test
    fun cancellingOneWaiterDoesNotCancelRemainingWaiters() = runBlocking {
        val coordinator = coordinator()
        coordinator.setHostAvailability(mounted = true, isForeground = true)

        val cancelled = async { coordinator.resolveRequest { true } }
        val state = coordinator.awaitVerification()
        val remaining = async { coordinator.resolveRequest { true } }
        cancelled.cancelAndJoin()

        coordinator.submitCookie(state.request.id, "nox_jst_v1=synthetic")
        assertIs<WafResolution.Verified>(remaining.await())
        coordinator.close()
    }

    @Test
    fun unavailableHostRequiresForegroundWithoutOpeningFlight() = runBlocking {
        val coordinator = coordinator()
        val result = coordinator.resolveRequest { true }
        assertEquals(
            WafRecoveryDisposition.FOREGROUND_REQUIRED,
            assertIs<WafResolution.Unavailable>(result).disposition,
        )
        assertIs<WafHostState.Idle>(coordinator.hostState.value)
        coordinator.close()
    }

    @Test
    fun timeoutFailsFlightOnTheConfiguredBrowserProbe() = runBlocking {
        val coordinator = coordinator(timeoutMillis = 150L)
        coordinator.setHostAvailability(mounted = true, isForeground = true)
        val result = async { coordinator.resolveRequest { true } }
        val state = coordinator.awaitVerification()
        assertEquals("https://bbs.yamibo.com/check/", state.request.url)
        assertEquals(
            WafRecoveryDisposition.TIMED_OUT,
            assertIs<WafResolution.Unavailable>(result.await()).disposition,
        )
        coordinator.close()
    }

    @Test
    fun timeoutAlsoBoundsCookieVerification() = runBlocking {
        val coordinator = coordinator(timeoutMillis = 150L)
        coordinator.setHostAvailability(mounted = true, isForeground = true)
        val result = async {
            coordinator.resolveRequest {
                delay(500L)
                true
            }
        }
        val state = coordinator.awaitVerification()
        coordinator.submitCookie(state.request.id, "nox_jst_v1=synthetic")

        assertEquals(
            WafRecoveryDisposition.TIMED_OUT,
            assertIs<WafResolution.Unavailable>(result.await()).disposition,
        )
        coordinator.close()
    }

    @Test
    fun leavingForegroundStopsOnlyTheOldFlightEvenAfterAnImmediateReturn(): Unit = runBlocking {
        val coordinator = coordinator()
        coordinator.setHostAvailability(mounted = true, isForeground = true)
        val result = async { coordinator.resolveRequest { true } }
        val first = coordinator.awaitVerification().request

        coordinator.setHostAvailability(mounted = true, isForeground = false)
        coordinator.setHostAvailability(mounted = true, isForeground = true)
        val retry = async(start = CoroutineStart.UNDISPATCHED) { coordinator.resolveRequest { true } }
        try {
            assertEquals(
                WafRecoveryDisposition.FOREGROUND_REQUIRED,
                assertIs<WafResolution.Unavailable>(withTimeout(2_000L) { result.await() }).disposition,
            )
            val next = coordinator.awaitVerification().request
            assertTrue(next.id != first.id)
            coordinator.submitCookie(next.id, "nox_jst_v1=${UUID.randomUUID()}")
            assertIs<WafResolution.Verified>(withTimeout(2_000L) { retry.await() })
        } finally {
            coordinator.close()
        }
    }

    @Test
    fun rejectedCandidateClearsOnlyNoxAndReportsVerificationFailure() = runBlocking {
        val store = ClientCookieStore().also { it.setAuthenticationCookies("auth=kept") }
        val coordinator = WafChallengeCoordinator(
            config = WafRecoveryConfig(challengeTimeoutMillis = 2_000L),
            cookieStore = store,
        )
        coordinator.setHostAvailability(mounted = true, isForeground = true)
        val result = async { coordinator.resolveRequest { false } }
        val state = coordinator.awaitVerification()
        coordinator.submitCookie(state.request.id, "nox_jst_v1=rejected")

        assertEquals(
            WafRecoveryDisposition.VERIFICATION_FAILED,
            assertIs<WafResolution.Unavailable>(result.await()).disposition,
        )
        assertEquals("auth=kept", store.currentHeader())
        coordinator.close()
    }

    @Test
    fun cancellingOneBrowserRejectsAllWaitersAndOldCallbacksCannotCloseItsReplacement(): Unit = runBlocking {
        val coordinator = coordinator()
        coordinator.setHostAvailability(mounted = true, isForeground = true)
        try {
            val first = async { coordinator.resolveRequest { error("Cancelled verification ran") } }
            val old = coordinator.awaitVerification().request
            val second = async(start = CoroutineStart.UNDISPATCHED) {
                coordinator.resolveRequest { error("Unexpected second probe") }
            }
            coordinator.cancel(old.id)
            for (waiter in listOf(first, second)) {
                val result = withTimeout(2_000L) { waiter.await() }
                assertEquals(WafRecoveryDisposition.CANCELLED, assertIs<WafResolution.Unavailable>(result).disposition)
            }
            val retry = async { coordinator.resolveRequest { true } }
            val fresh = coordinator.awaitVerification().request
            coordinator.fail(old.id, WafRecoveryDisposition.VERIFICATION_FAILED)
            coordinator.submitCookie(fresh.id, "nox_jst_v1=${UUID.randomUUID()}")
            assertIs<WafResolution.Verified>(withTimeout(2_000L) { retry.await() })
        } finally {
            coordinator.close()
        }
    }

    @Test
    fun closeCancelsActiveVerificationAndRejectsLateChallenges(): Unit = runBlocking {
        val coordinator = coordinator()
        coordinator.setHostAvailability(mounted = true, isForeground = true)
        val pending = async { coordinator.resolveRequest { false } }
        coordinator.awaitVerification()
        coordinator.close()
        val stopped = withTimeout(2_000L) { pending.await() }
        assertEquals(WafRecoveryDisposition.CANCELLED, assertIs<WafResolution.Unavailable>(stopped).disposition)
        val late = withTimeout(2_000L) { coordinator.resolveRequest { error("Closed") } }
        assertEquals(WafRecoveryDisposition.CANCELLED, assertIs<WafResolution.Unavailable>(late).disposition)
        assertIs<WafHostState.Idle>(coordinator.hostState.value)
    }

    private fun coordinator(timeoutMillis: Long = 2_000L) = WafChallengeCoordinator(
        config = WafRecoveryConfig(
            challengeTimeoutMillis = timeoutMillis,
            safeProbeUrl = "https://bbs.yamibo.com/check/",
        ),
        cookieStore = ClientCookieStore(),
    )

    private suspend fun WafChallengeCoordinator.resolveRequest(
        verifier: suspend () -> Boolean,
    ): WafResolution = resolve(
        provider = WafProvider.BAIDU_NOX,
        statusCode = 405,
        userAgent = "test-agent",
        verifier = { verifier() },
    )

    private suspend fun WafChallengeCoordinator.awaitVerification(): WafHostState.Verifying =
        withTimeout(1_000L) {
            hostState.filterIsInstance<WafHostState.Verifying>().first()
        }
}
