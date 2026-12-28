package io.github.littlesurvival.dto.value

import kotlin.jvm.JvmInline
import kotlinx.serialization.Serializable

interface Id

/** Type-safe forum id (fid). */
@Serializable
@JvmInline value class ForumId(val value: Int) : Id

/** Type-safe thread id (tid). */
@Serializable
@JvmInline value class ThreadId(val value: Int) : Id

/** Type-safe post id (pid). */
@Serializable
@JvmInline value class PostId(val value: Int) : Id

/** Type-safe user id (uid). */
@Serializable
@JvmInline value class UserId(val value: Int) : Id

/** Type-safe search id(sid) */
@Serializable
@JvmInline value class SearchId(val value: Int) : Id

/**
 * Type-safe favorite id (fvid)
 */
@Serializable
@JvmInline value class FavoriteId(val value: Int) : Id

/**
 * Type-safe tag id
 */
@Serializable
@JvmInline value class TagId(val value: Int) : Id

/**
 * Type-safe blog id
 */
@Serializable
@JvmInline value class BlogId(val value: Int) : Id

/**
 * Type-safe blog class id
 */
@Serializable
@JvmInline value class BlogClassId(val value: Int) : Id

/**
 * Type-safe blog comment id (cid)
 */
@Serializable
@JvmInline value class BlogCommentId(val value: Int) : Id

/**
 * Type-safe notice id
 */
@Serializable
@JvmInline value class NoticeId(val value: Int) : Id

/**
 * Type-safe filter-type id
 */
@Serializable
@JvmInline value class ForumFilterTypeId(val value: Int) : Id

/**
 * Private message identifier (pmid), distinct from the conversation list ID (plid).
 */
@Serializable
@JvmInline value class PrivateMessageId(val value: Int) : Id

/** Discuz conversation identifier (plid). */
@Serializable
@JvmInline value class ConversationId(val value: Int) : Id

/** Announcement delivery (gpmid), separate from an individual UCenter message. */
@Serializable
@JvmInline value class AnnouncementId(val value: Int) : Id

@Serializable
@JvmInline value class PostCommentId(val value: Int) : Id

@Serializable
@JvmInline value class ThreadSortId(val value: Int) : Id
