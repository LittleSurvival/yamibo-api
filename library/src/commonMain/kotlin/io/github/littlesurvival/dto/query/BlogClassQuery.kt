package io.github.littlesurvival.dto.query

import io.github.littlesurvival.dto.value.BlogClassId

/** The class table may contain older IDs wider than the blog's classid column. */
data class BlogClassQuery(val classId: BlogClassId) {
    init { require(classId.value in 1..16_777_215) }
}
