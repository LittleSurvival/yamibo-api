package io.github.littlesurvival.dto.query

/** Native thumbnail modes accepted by forum.php?mod=image. */
enum class ForumImageType(internal val value: String) {
    FixWr("fixwr"), FixNone("fixnone"),
}
