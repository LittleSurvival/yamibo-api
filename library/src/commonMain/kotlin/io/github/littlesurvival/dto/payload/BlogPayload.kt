package io.github.littlesurvival.dto.payload

import io.github.littlesurvival.dto.model.BlogClassSelection
import io.github.littlesurvival.dto.model.BlogPrivacy
import io.github.littlesurvival.dto.value.BlogCategoryId
import io.github.littlesurvival.dto.value.FormHash

/** Shared editor settings. Null omits a field, while an empty tag list explicitly removes all tags. */
sealed class BlogPayload(
    val formHash: FormHash,
    val subject: String?,
    val classSelection: BlogClassSelection?,
    val categoryId: BlogCategoryId?,
    val noReply: Boolean?,
    tags: List<String>?,
    val plainText: Boolean?,
    val makeFeed: Boolean?,
    val hot: Int?,
    val verification: PostVerification?,
) {
    abstract val message: String?
    abstract val privacy: BlogPrivacy?
    val tags = tags?.toList()
    internal val tagField = this.tags?.let(::encodeTagNames)

    init {
        require(formHash.value.isNotBlank())
        require(categoryId == null || categoryId.value in 0..65535)
        require(hot == null || hot in 0..16_777_215)
        when (classSelection) {
            is BlogClassSelection.Existing -> require(classSelection.classId.value in 0..65535)
            is BlogClassSelection.Create -> require(classSelection.className.isNotBlank())
            null -> Unit
        }
    }

    override fun toString(): String = "BlogPayload(****)"
}

/** Choose privacy explicitly for every new entry, including public ones. */
class CreateBlogPayload(
    formHash: FormHash,
    override val message: String,
    override val privacy: BlogPrivacy,
    subject: String? = null,
    classSelection: BlogClassSelection? = null,
    categoryId: BlogCategoryId? = null,
    noReply: Boolean? = null,
    tags: List<String>? = null,
    plainText: Boolean? = null,
    makeFeed: Boolean? = null,
    hot: Int? = null,
    verification: PostVerification? = null,
) : BlogPayload(formHash, subject, classSelection, categoryId, noReply, tags, plainText, makeFeed, hot, verification) {
    init { require(message.isNotBlank()) }
}

/** Omit [privacy] to preserve the current password or the exact account list on the server. */
class UpdateBlogPayload(
    formHash: FormHash,
    subject: String? = null,
    override val message: String? = null,
    override val privacy: BlogPrivacy? = null,
    classSelection: BlogClassSelection? = null,
    categoryId: BlogCategoryId? = null,
    noReply: Boolean? = null,
    tags: List<String>? = null,
    plainText: Boolean? = null,
    makeFeed: Boolean? = null,
    hot: Int? = null,
    verification: PostVerification? = null,
) : BlogPayload(formHash, subject, classSelection, categoryId, noReply, tags, plainText, makeFeed, hot, verification) {
    init {
        require(message == null || message.isNotBlank())
        require(plainText != true || message != null)
        require(subject != null || message != null || privacy != null || classSelection != null || categoryId != null ||
            noReply != null || tags != null || plainText != null || makeFeed != null || hot != null)
    }
}

data class CreatePrivateBlogPayload(
    val formHash: FormHash,
    val subject: String,
    val message: String,
    val classSelection: BlogClassSelection,
) {
    init { validateBlog(formHash, subject, message, classSelection) }
    override fun toString(): String = "CreatePrivateBlogPayload(****)"
}

data class UpdatePrivateBlogPayload(
    val formHash: FormHash,
    val subject: String,
    val message: String,
    val classSelection: BlogClassSelection,
) {
    init { validateBlog(formHash, subject, message, classSelection) }
    override fun toString(): String = "UpdatePrivateBlogPayload(****)"
}

data class DeleteBlogPayload(val formHash: FormHash) { init { require(formHash.value.isNotBlank()) } }

/** Request an explicit state so a stale local copy cannot invert a newer change. */
data class SetBlogPinPayload(val formHash: FormHash, val pinned: Boolean) {
    init { require(formHash.value.isNotBlank()) }
}

private fun validateBlog(formHash: FormHash, subject: String, message: String, selection: BlogClassSelection) {
    require(formHash.value.isNotBlank() && subject.isNotBlank() && message.isNotBlank())
    when (selection) {
        is BlogClassSelection.Existing -> require(selection.classId.value >= 0)
        is BlogClassSelection.Create -> require(selection.className.isNotBlank())
    }
}

data class BlogCommentPayload(
    val formHash: FormHash,
    val message: String,
    val verification: PostVerification? = null,
) {
    init { require(formHash.value.isNotBlank() && message.isNotBlank()) }
    override fun toString(): String = "BlogCommentPayload(****)"
}
