package io.github.littlesurvival.dto.model

import io.github.littlesurvival.dto.value.BlogClassId

/** Selects an existing Discuz blog class or creates one while submitting a blog. */
sealed interface BlogClassSelection {
    data class Existing(val classId: BlogClassId) : BlogClassSelection
    data class Create(val className: String) : BlogClassSelection
}
