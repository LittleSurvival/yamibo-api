package io.github.littlesurvival.waf

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import kotlin.time.Duration.Companion.milliseconds

internal class WafChallengeCoordinator(
    private val config: WafRecoveryConfig,
    private val cookieStore: ClientCookieStore,
) {
    private class ActiveFlight(
        val request: WafBrowserRequest,
        val session: CookieSession,
        val candidateCookie: CompletableDeferred<String> = CompletableDeferred(),
        val result: CompletableDeferred<WafResolution> = CompletableDeferred(),
    ) {
        var worker: Job? = null
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val mutex = Mutex()
    private var hostAvailable = false
    private val _hostState = MutableStateFlow<WafHostState>(WafHostState.Idle)
    private var nextFlightId = 1L
    private var activeFlight: ActiveFlight? = null

    val hostState: StateFlow<WafHostState> = _hostState.asStateFlow()

    fun setHostAvailability(mounted: Boolean, isForeground: Boolean) {
        // Serialize lifecycle events with resolve in arrival order. A delayed background
        // callback must not cancel a new flight after an immediate return to the foreground.
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            mutex.withLock {
                hostAvailable = mounted && isForeground
                if (!hostAvailable && activeFlight != null) {
                    completeLocked(WafResolution.Unavailable(WafRecoveryDisposition.FOREGROUND_REQUIRED))
                }
            }
        }
    }

    suspend fun resolve(
        provider: WafProvider,
        statusCode: Int,
        userAgent: String,
        session: CookieSession = cookieStore.openSession(),
        verifier: suspend (String) -> Boolean,
    ): WafResolution {
        val flight = mutex.withLock {
            if (!scope.isActive || !cookieStore.isCurrent(session)) {
                return WafResolution.Unavailable(WafRecoveryDisposition.CANCELLED)
            }
            if (!config.enabled || !hostAvailable) {
                return WafResolution.Unavailable(WafRecoveryDisposition.FOREGROUND_REQUIRED)
            }
            activeFlight?.let {
                if (it.session.login === session.login) return@withLock it
                completeLocked(WafResolution.Unavailable(WafRecoveryDisposition.CANCELLED))
            }
            val request = WafBrowserRequest(
                id = nextFlightId++,
                provider = provider,
                statusCode = statusCode,
                // The browser may share cookies and history with app-owned views.
                // Only Ktor can use the original REST URL or the SDK login.
                url = config.safeProbeUrl,
                userAgent = userAgent,
            )
            ActiveFlight(request, session).also {
                activeFlight = it
                _hostState.value = WafHostState.Verifying(request)
                it.worker = scope.launch { runFlight(it, verifier) }
            }
        }
        return flight.result.await()
    }

    fun authenticationChanged() {
        scope.launch {
            mutex.withLock {
                val flight = activeFlight ?: return@withLock
                if (!cookieStore.isCurrent(flight.session)) {
                    completeLocked(WafResolution.Unavailable(WafRecoveryDisposition.CANCELLED))
                }
            }
        }
    }

    fun submitCookie(flightId: Long, rawCookieHeader: String) {
        val value = ClientCookieStore.extractNoxValue(rawCookieHeader) ?: return
        scope.launch {
            mutex.withLock {
                activeFlight
                    ?.takeIf { it.request.id == flightId }
                    ?.candidateCookie
                    ?.complete(value)
            }
        }
    }

    fun cancel(flightId: Long) {
        fail(flightId, WafRecoveryDisposition.CANCELLED)
    }

    fun fail(flightId: Long, disposition: WafRecoveryDisposition) {
        scope.launch {
            mutex.withLock {
                if (activeFlight?.request?.id == flightId) {
                    completeLocked(WafResolution.Unavailable(disposition))
                }
            }
        }
    }

    fun close() {
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            // A response can reach resolve after close. Never create a flight with no live worker.
            mutex.withLock {
                completeLocked(WafResolution.Unavailable(WafRecoveryDisposition.CANCELLED))
                scope.cancel()
            }
        }
    }

    private suspend fun runFlight(
        flight: ActiveFlight,
        verifier: suspend (String) -> Boolean,
    ) {
        var verified: String? = null
        val failure = try {
            withTimeout(config.challengeTimeoutMillis.milliseconds) {
                val candidate = flight.candidateCookie.await()
                mutex.withLock {
                    if (activeFlight !== flight || !cookieStore.isCurrent(flight.session)) {
                        return@withTimeout WafRecoveryDisposition.CANCELLED
                    }
                    _hostState.value = WafHostState.Verifying(flight.request, checkingCookie = true)
                }
                if (verifier(candidate)) {
                    verified = candidate
                    null
                } else {
                    WafRecoveryDisposition.VERIFICATION_FAILED
                }
            }
        } catch (_: kotlinx.coroutines.TimeoutCancellationException) {
            WafRecoveryDisposition.TIMED_OUT
        } catch (_: Throwable) {
            WafRecoveryDisposition.VERIFICATION_FAILED
        }

        mutex.withLock {
            if (activeFlight !== flight) return
            flight.worker = null
            val version = cookieStore.updateNoxIfCurrent(flight.session, if (failure == null) verified else null)
            completeLocked(when {
                version == null -> WafResolution.Unavailable(WafRecoveryDisposition.CANCELLED)
                failure != null -> WafResolution.Unavailable(failure)
                else -> WafResolution.Verified(version)
            })
        }
    }

    private fun completeLocked(resolution: WafResolution) {
        activeFlight?.worker?.cancel()
        activeFlight?.result?.complete(resolution)
        activeFlight = null
        _hostState.value = WafHostState.Idle
    }
}

internal expect fun currentEpochMillis(): Long
