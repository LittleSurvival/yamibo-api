package io.github.littlesurvival.dto.query

import io.github.littlesurvival.dto.value.TagId

enum class TagContentType(internal val value: String) { Threads("thread"), Blogs("blog") }

data class TagQuery(val tagId: TagId, val type: TagContentType? = null, val page: Int = 1)
