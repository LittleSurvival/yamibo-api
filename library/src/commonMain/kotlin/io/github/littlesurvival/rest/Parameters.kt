package io.github.littlesurvival.rest

import io.github.littlesurvival.dto.payload.PostVerification
import io.github.littlesurvival.dto.query.ContentPage
import io.github.littlesurvival.dto.query.RateQuery
import io.github.littlesurvival.dto.query.ReaderQuery
import io.github.littlesurvival.dto.query.ReplyQuery
import io.github.littlesurvival.dto.query.ThreadQuery
import io.ktor.http.Parameters
import io.ktor.http.ParametersBuilder

internal fun ParametersBuilder.page(page: Int) {
    require(page > 0) { "Page must be positive" }
    append("page", page.toString())
}

internal fun ParametersBuilder.id(key: String, value: Number?) {
    value?.let {
        require(it.toLong() > 0) { "$key must be positive" }
        append(key, it.toString())
    }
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

internal fun ReaderQuery.parameters() = Parameters.build {
    id("tid", threadId.value)
    page(page)
    append("ordertype", if (reverse) "1" else "0")
}

internal fun ThreadQuery.parameters() = Parameters.build {
    appendAll(ReaderQuery(threadId, page, reverse).parameters())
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

internal fun ReplyQuery.parameters() = Parameters.build {
    id("fid", forumId.value)
    id("tid", threadId.value)
    id("repquote", quotePostId?.value)
}

internal fun RateQuery.parameters() = Parameters.build {
    id("tid", threadId.value)
    id("pid", postId.value)
}
