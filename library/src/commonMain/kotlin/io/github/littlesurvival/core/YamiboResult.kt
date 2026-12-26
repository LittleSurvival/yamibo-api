package io.github.littlesurvival.core

import io.github.littlesurvival.waf.WafRecoveryDisposition
import kotlinx.serialization.json.JsonElement

sealed class YamiboResult<out T> {
    abstract fun message(): String

    data class Success<T>(val value: T) : YamiboResult<T>() {
        override fun message(): String = value.toString()
    }

    /** REST rejections are also failures so existing exhaustive result handlers keep working. */
    open class Failure(val reason: String, val exception: Throwable? = null) : YamiboResult<Nothing>() {
        override fun message(): String = reason

        // Preserve the public data-class operations from 1.1.x.
        operator fun component1(): String = reason
        operator fun component2(): Throwable? = exception
        fun copy(reason: String = this.reason, exception: Throwable? = this.exception): Failure =
            Failure(reason, exception)

        override fun equals(other: Any?): Boolean =
            other is Failure && this::class == other::class && reason == other.reason && exception == other.exception

        override fun hashCode(): Int = 31 * reason.hashCode() + exception.hashCode()
        override fun toString(): String = "Failure(reason=$reason, exception=$exception)"
    }

    /** A structured rejection from the Discuz REST plugin, including unknown future error codes. */
    class ApiFailure(
        val statusCode: Int,
        val code: String,
        reason: String,
        val details: JsonElement? = null,
    ) : Failure(reason) {
        override fun equals(other: Any?): Boolean =
            other is ApiFailure && super.equals(other) && statusCode == other.statusCode &&
                code == other.code && details == other.details

        override fun hashCode(): Int =
            31 * (31 * (31 * super.hashCode() + statusCode) + code.hashCode()) + details.hashCode()

        override fun toString(): String =
            "ApiFailure(statusCode=$statusCode, code=$code, reason=$reason, details=$details)"
    }

    /** The request was intercepted by an edge WAF and requires browser verification. */
    data class WafChallenge(
        val statusCode: Int,
        val url: String,
        val recoveryDisposition: WafRecoveryDisposition = WafRecoveryDisposition.UNRESOLVED,
    ) : YamiboResult<Nothing>() {
        override fun message(): String = when (recoveryDisposition) {
            WafRecoveryDisposition.FOREGROUND_REQUIRED -> "需要回到應用程式完成網站驗證"
            WafRecoveryDisposition.CANCELLED -> "網站驗證已取消"
            WafRecoveryDisposition.TIMED_OUT -> "網站驗證逾時"
            WafRecoveryDisposition.VERIFICATION_FAILED -> "網站驗證失敗"
            WafRecoveryDisposition.REPLAY_NOT_ALLOWED -> "網站驗證完成，請重新執行此操作"
            WafRecoveryDisposition.UNRESOLVED -> "網站要求完成瀏覽器驗證"
        }
    }

    /** The website is currently under maintenance (HTTP 503 or maintenance HTML detected). */
    data object Maintenance : YamiboResult<Nothing>() {
        override fun message(): String = "又到了論壇備份的時間了，大家來杯紅茶休息三十分鐘吧"
    }

    /** The user is not logged in or their session has expired. */
    data object NotLoggedIn : YamiboResult<Nothing>() {
        override fun message(): String = "登入狀態已失效或尚未登入，請重新登入"
    }

    data class NoPermission(val reason: String) : YamiboResult<Nothing>() {
        override fun message(): String = reason
    }
}

inline fun <T, R> YamiboResult<T>.mapSuccess(transform: (T) -> R): YamiboResult<R> = when (this) {
    is YamiboResult.Success -> YamiboResult.Success(transform(value))
    is YamiboResult.Failure -> this
    is YamiboResult.WafChallenge -> this
    is YamiboResult.NotLoggedIn -> this
    is YamiboResult.NoPermission -> this
    is YamiboResult.Maintenance -> this
}

inline fun <T, R> YamiboResult<T>.flatMapSuccess(
    transform: (T) -> YamiboResult<R>,
): YamiboResult<R> = when (this) {
    is YamiboResult.Success -> transform(value)
    is YamiboResult.Failure -> this
    is YamiboResult.WafChallenge -> this
    is YamiboResult.NotLoggedIn -> this
    is YamiboResult.NoPermission -> this
    is YamiboResult.Maintenance -> this
}
