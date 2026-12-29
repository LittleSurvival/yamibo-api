package io.github.littlesurvival.rest.misc.seccode

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.model.PostCaptcha
import io.github.littlesurvival.dto.response.SeccodeImage
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.route
import io.github.littlesurvival.waf.DiscuzGrant
import io.ktor.http.Parameters

/** Use the same client for compose, each image refresh, and the signed submission. */
class SeccodeApi internal constructor(private val transport: RestTransport) {
    private val endpoint = route("misc", "mod" to "seccode")
    private val imageHash = Regex("cS[0-9]{10}[a-f0-9]{36}")

    suspend fun get(captcha: PostCaptcha): YamiboResult<SeccodeImage> {
        if ((!captcha.requiresCaptcha && captcha.onDemand != true) ||
            captcha.moduleId != null && captcha.moduleId != "forum::post" ||
            !imageHash.matches(captcha.captchaHash)
        ) return YamiboResult.Failure("No supported forum captcha on this form")
        val query = Parameters.build {
            append("idhash", captcha.captchaHash)
            append("modid", "forum::post")
        }
        return transport.image(endpoint, query, captcha.captchaUrl, DiscuzGrant.image(captcha.captchaHash))
    }
}
