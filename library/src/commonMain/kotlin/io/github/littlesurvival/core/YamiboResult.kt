package io.github.littlesurvival.core

import io.github.littlesurvival.waf.WafRecoveryDisposition
import kotlinx.serialization.json.JsonElement

sealed class YamiboResult<out T> {
    abstract fun message(): String

    data class Success<T>(val value: T) : YamiboResult<T>() {
        override fun message(): String = value.toString()
    }

    /** The request failed or did not return a valid REST envelope. */
    data class Failure(val reason: String, val exception: Throwable? = null) : YamiboResult<Nothing>() {
        override fun message(): String = reason
        override fun toString(): String = "Failure(****)"
    }

    /** A structured rejection from the Discuz REST plugin, including unknown future error codes. */
    data class ApiFailure(
        val statusCode: Int,
        val code: String,
        val reason: String,
        val details: JsonElement? = null,
    ) : YamiboResult<Nothing>() {
        override fun message(): String = reason
        override fun toString(): String = "ApiFailure(statusCode=$statusCode)"
    }

    /** The request was intercepted by an edge WAF and requires browser verification. */
    data class WafChallenge(
        val statusCode: Int,
        val url: String,
        val recoveryDisposition: WafRecoveryDisposition = WafRecoveryDisposition.UNRESOLVED,
    ) : YamiboResult<Nothing>() {
        override fun toString(): String = "WafChallenge(statusCode=$statusCode, recoveryDisposition=$recoveryDisposition)"

        override fun message(): String = when (recoveryDisposition) {
            WafRecoveryDisposition.FOREGROUND_REQUIRED -> "需要回到應用程式完成網站驗證"
            WafRecoveryDisposition.CANCELLED -> "網站驗證已取消"
            WafRecoveryDisposition.TIMED_OUT -> "網站驗證逾時"
            WafRecoveryDisposition.VERIFICATION_FAILED -> "網站驗證失敗"
            WafRecoveryDisposition.REPLAY_NOT_ALLOWED -> "網站驗證完成，請重新執行此操作"
            WafRecoveryDisposition.UNRESOLVED -> "網站要求完成瀏覽器驗證"
        }
    }
}

inline fun <T, R> YamiboResult<T>.mapSuccess(transform: (T) -> R): YamiboResult<R> = when (this) {
    is YamiboResult.Success -> YamiboResult.Success(transform(value))
    is YamiboResult.Failure -> this
    is YamiboResult.ApiFailure -> this
    is YamiboResult.WafChallenge -> this
}

inline fun <T, R> YamiboResult<T>.flatMapSuccess(
    transform: (T) -> YamiboResult<R>,
): YamiboResult<R> = when (this) {
    is YamiboResult.Success -> transform(value)
    is YamiboResult.Failure -> this
    is YamiboResult.ApiFailure -> this
    is YamiboResult.WafChallenge -> this
}
