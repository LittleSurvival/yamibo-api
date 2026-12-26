package io.github.littlesurvival.dto.payload

import io.github.littlesurvival.dto.model.BlogClassSelection
import io.github.littlesurvival.dto.value.FormHash

data class CreatePrivateBlogPayload(
    val formHash: FormHash,
    val subject: String,
    val message: String,
    val classSelection: BlogClassSelection,
) {
    init { validateBlog(formHash, subject, message, classSelection) }
}

data class UpdatePrivateBlogPayload(
    val formHash: FormHash,
    val subject: String,
    val message: String,
    val classSelection: BlogClassSelection,
) {
    init { validateBlog(formHash, subject, message, classSelection) }
}

data class DeleteBlogPayload(val formHash: FormHash) { init { require(formHash.value.isNotBlank()) } }

private fun validateBlog(formHash: FormHash, subject: String, message: String, selection: BlogClassSelection) {
    require(formHash.value.isNotBlank() && subject.isNotBlank() && message.isNotBlank())
    when (selection) {
        is BlogClassSelection.Existing -> require(selection.classId.value >= 0)
        is BlogClassSelection.Create -> require(selection.className.isNotBlank())
    }
}

data class BlogCommentPayload(val formHash: FormHash, val message: String) {
    init { require(formHash.value.isNotBlank() && message.isNotBlank()) }
}
