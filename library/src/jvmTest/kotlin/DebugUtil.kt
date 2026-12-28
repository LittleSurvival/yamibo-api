import io.github.littlesurvival.core.YamiboResult

/** Live test diagnostics must never dump DTOs, request URLs, server messages or exceptions. */
internal fun debugLog(label: String, result: YamiboResult<*>) {
    val outcome = when (result) {
        is YamiboResult.Success -> "Success"
        is YamiboResult.ApiFailure -> "API failure (HTTP ${result.statusCode})"
        is YamiboResult.Failure -> "Request failed"
        is YamiboResult.WafChallenge -> "WAF challenge (HTTP ${result.statusCode})"
    }
    println("$label — $outcome")
}
