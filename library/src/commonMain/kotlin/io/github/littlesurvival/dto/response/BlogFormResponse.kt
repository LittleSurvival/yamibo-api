package io.github.littlesurvival.dto.response

import io.github.littlesurvival.dto.model.BlogClass
import io.github.littlesurvival.dto.model.PermissionFlag
import io.github.littlesurvival.dto.model.Viewer
import io.github.littlesurvival.dto.value.BlogCategoryId
import io.github.littlesurvival.dto.value.BlogClassId
import io.github.littlesurvival.dto.value.BlogId
import io.github.littlesurvival.dto.value.FormHash
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A private, session-bound form. A manager can edit text without seeing the author's readers. */
@Serializable
data class BlogFormResponse(
    val view: String,
    val operation: String,
    val viewer: Viewer,
    val blog: BlogFormSource,
    val classes: List<BlogClass>,
    @SerialName("blogcategory") val categories: List<BlogCategory>,
    @SerialName("max_subject") val maxSubject: Int,
    @SerialName("formhash") val formHash: FormHash,
    @Serializable(with = PermissionFlag::class)
    @SerialName("blogcategory_enabled") val categoryEnabled: Boolean? = null,
    @Serializable(with = PermissionFlag::class)
    @SerialName("blogcategory_required") val categoryRequired: Boolean? = null,
    @Serializable(with = PermissionFlag::class)
    @SerialName("can_change_privacy") val canChangePrivacy: Boolean? = null,
    @Serializable(with = PermissionFlag::class)
    @SerialName("can_delete") val canDelete: Boolean? = null,
    @Serializable(with = PermissionFlag::class)
    @SerialName("allowhtml") val allowHtml: Boolean? = null,
    val verification: BlogVerification? = null,
) {
    init {
        require(view == "blog_form" && formHash.value.isNotBlank())
        require((operation == "create" && blog.blogId.value == 0) || (operation == "edit" && blog.blogId.value > 0))
    }

    override fun toString(): String = "BlogFormResponse(blogId=${blog.blogId})"
}

@Serializable
data class BlogFormSource(
    @SerialName("blogid") val blogId: BlogId,
    val subject: String,
    val message: String,
    @SerialName("classid") val classId: BlogClassId,
    @SerialName("catid") val categoryId: BlogCategoryId,
    val tag: String,
    val friend: Int,
    @SerialName("noreply") val noReply: Boolean,
    @SerialName("has_password") val hasPassword: Boolean,
    /** Omitted for managers, empty for authors without a named audience. */
    @SerialName("target_names") val targetNames: String? = null,
) {
    /** Current PHP returns comma-terminated labels and space-separated usernames. */
    val tags: List<String> get() = tag.split(',').filter { it.isNotEmpty() }
    val readers: List<String>? get() = targetNames?.split(' ')?.filter { it.isNotEmpty() }

    override fun toString(): String = "BlogFormSource(blogId=$blogId)"
}

@Serializable
data class BlogCategory(
    @SerialName("catid") val categoryId: BlogCategoryId,
    @SerialName("upid") val parentId: BlogCategoryId,
    @SerialName("catname") val name: String,
    val level: Int,
)

/** home::spacecp advertises requirements only. Forum challenge data cannot be reused here. */
@Serializable
data class BlogVerification(
    @Serializable(with = PermissionFlag::class)
    @SerialName("seccode") val requiresCaptcha: Boolean? = null,
    @Serializable(with = PermissionFlag::class)
    @SerialName("secqaa") val requiresQuestion: Boolean? = null,
)
