package io.github.littlesurvival.dto.query

import io.github.littlesurvival.dto.value.PostId
import io.github.littlesurvival.dto.value.ThreadId
import io.github.littlesurvival.dto.value.UserId

data class ThreadQuery(
    val threadId: ThreadId,
    val page: Int = 1,
    val authorId: UserId? = null,
    val postId: PostId? = null,
    val reverse: Boolean = false,
    val stand: DebateStand? = null,
    val archiveId: Int? = null,
    val checkRush: Boolean? = null,
    val contentPage: ContentPage? = null,
) {
    init {
        require(threadId.value > 0)
        require(page > 0)
        require(archiveId == null || archiveId >= 0)
        require(authorId == null || authorId.value > 0)
        require(postId == null || postId.value > 0)
    }
}

enum class DebateStand(internal val value: String) { Neutral("0"), Affirmative("1"), Negative("2") }

/** Select one part of a long post or its entire content, independently of the thread page. */
sealed interface ContentPage {
    data object All : ContentPage
    data class Part(val number: Int) : ContentPage {
        init { require(number >= 0) }
    }
}

/** Reading mode and both comic routes let the server select the author and post set. */
data class ReaderQuery(val threadId: ThreadId, val page: Int = 1, val reverse: Boolean = false) {
    init { require(threadId.value > 0 && page > 0) }
}

data class FindPostQuery(
    val postId: PostId,
    val threadId: ThreadId? = null,
    val authorId: UserId? = null,
    val reverse: Boolean = false,
)
