package io.github.littlesurvival.dto.payload

/** Captcha and security question may both be required by the same compose response. */
data class PostVerification(val captcha: CaptchaAnswer? = null, val question: SecurityAnswer? = null)

data class CaptchaAnswer(val hash: String, val answer: String) {
    override fun toString() = "CaptchaAnswer(redacted)"
    init { require(hash.isNotBlank() && answer.isNotBlank()) }
}

data class SecurityAnswer(val hash: String, val answer: String) {
    override fun toString() = "SecurityAnswer(redacted)"
    init { require(hash.isNotBlank() && answer.isNotBlank()) }
}
