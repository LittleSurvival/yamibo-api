package io.github.littlesurvival.rest

import io.github.littlesurvival.dto.model.PostCaptcha
import io.github.littlesurvival.dto.payload.PostVerification
import io.github.littlesurvival.dto.query.ContentPage
import io.github.littlesurvival.dto.query.EditPostQuery
import io.github.littlesurvival.dto.query.RateQuery
import io.github.littlesurvival.dto.query.ReaderQuery
import io.github.littlesurvival.dto.query.ReplyQuery
import io.github.littlesurvival.dto.query.ThreadOrder
import io.github.littlesurvival.dto.query.ThreadQuery
import io.github.littlesurvival.dto.value.FormHash
import io.github.littlesurvival.waf.DiscuzGrant
import io.ktor.http.Parameters
import io.ktor.http.ParametersBuilder

/** PHP can truncate a long list of inputs. A partial form must be missing its required credential. */
internal fun signedForm(hash: FormHash, fields: ParametersBuilder.() -> Unit) = Parameters.build {
    fields()
    append("formhash", hash.value)
}

internal fun ParametersBuilder.page(page: Int) {
    require(page > 0) { "Page must be positive" }
    append("page", page.toString())
}

internal fun ParametersBuilder.id(key: String, value: Int?) {
    value?.let {
        require(it > 0) { "$key must be positive" }
        append(key, it.toString())
    }
}

internal fun PostCaptcha.questionGrant(): DiscuzGrant? {
    // Older forms expose an opaque hash without a REST-managed question cookie.
    if (!requiresQuestion || !Regex("qS[0-9a-f]{12}").matches(questionHash)) return null
    return DiscuzGrant.question(questionHash)
}

internal fun ParametersBuilder.verification(verification: PostVerification?) {
    verification?.captcha?.let {
        append("seccodehash", it.hash)
        append("seccodeverify", it.answer)
    }
    verification?.question?.let {
        append("secqaahash", it.hash)
        append("secanswer", it.answer)
    }
}

/** Leave unspecified switches out of the form for plugins that reject unknown fields. */
internal fun ParametersBuilder.postFormatting(bbCodeOff: Boolean?, smileyOff: Boolean?, parseUrlOff: Boolean?) {
    bbCodeOff?.let { append("bbcodeoff", if (it) "1" else "0") }
    smileyOff?.let { append("smileyoff", if (it) "1" else "0") }
    parseUrlOff?.let { append("parseurloff", if (it) "1" else "0") }
}

internal fun ReaderQuery.parameters() = Parameters.build {
    id("tid", threadId.value)
    page(page)
    append("ordertype", if (reverse) "1" else "0")
}

internal fun ThreadQuery.parameters() = Parameters.build {
    id("tid", threadId.value)
    page(page)
    val order = orderType ?: if (reverse) ThreadOrder.Descending else ThreadOrder.Ascending
    order.value?.let { append("ordertype", it) }
    id("authorid", authorId?.value)
    id("viewpid", postId?.value)
    stand?.let { append("stand", it.value) }
    archiveId?.let { append("archiveid", it.toString()) }
    checkRush?.let { append("checkrush", if (it) "1" else "0") }
    when (val part = contentPage) {
        ContentPage.All -> append("cp", "all")
        is ContentPage.Part -> append("cp", part.number.toString())
        null -> Unit
    }
}

internal fun EditPostQuery.parameters() = Parameters.build {
    id("fid", forumId.value)
    id("tid", threadId.value)
    id("pid", postId.value)
}

internal fun ReplyQuery.parameters() = Parameters.build {
    id("fid", forumId.value)
    id("tid", threadId.value)
    id("repquote", quotePostId?.value)
}

internal fun RateQuery.parameters() = Parameters.build {
    id("tid", threadId.value)
    id("pid", postId.value)
}
