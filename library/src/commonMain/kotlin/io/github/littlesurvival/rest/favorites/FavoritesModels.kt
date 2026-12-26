package io.github.littlesurvival.rest.favorites

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import okio.ByteString.Companion.encodeUtf8

@Serializable
data class FavoriteSession(val uid: Long, val formhash: String) {
    override fun toString() = "FavoriteSession(uid=$uid)"
}

@Serializable
data class FavoriteLimits(val max_categories: Int, val max_category_name_length: Int)

@Serializable
data class FavoritePage(
    val uid: Long,
    val epoch: String,
    val head_rev: String,
    val limits: FavoriteLimits,
    val categories: List<FavoriteCategory>,
    val collections: List<FavoriteCollection>,
    val items: List<FavoriteItem>,
    val next_page_token: String?,
    val reset_rev: String? = null,
    val next_reset_at_ms: Long = 0,
)

// A tombstone supplies only id and deleted. Live records carry the fields for their own kind.
@Serializable
data class FavoriteCategory(
    val id: String,
    val deleted: Boolean = false,
    val name: String? = null,
    val sort_order: Int? = null,
)

@Serializable
data class FavoriteCollection(
    val id: String,
    val deleted: Boolean = false,
    val parent_id: String? = null,
    val name: String? = null,
    val color_key: String? = null,
    val sort_order: Int? = null,
)

@Serializable
data class FavoriteItem(
    val id: String,
    val deleted: Boolean = false,
    val type: String? = null,
    val tid: Long? = null,
    val author_id: Long? = null,
    val fid: Long? = null,
    val name: String? = null,
    val cover: String? = null,
    val tag_id: Long? = null,
    val title: String? = null,
    val query: String? = null,
    val scope_fid: Long? = null,
    val created_at_ms: Long? = null,
    val favorite_at_ms: Long? = null,
    val container_ids: List<String>? = null,
    val serial_status: String? = null,
    val cover_manual: Boolean = false,
    val native_linked: Boolean = true,
)

@Serializable
data class FavoriteBatch(
    val expected_uid: Long,
    val epoch: String,
    val device_id: String,
    val seq: String,
    val base_rev: String,
    val ops: List<JsonObject>,
) {
    /** Persist this text before sending. The server hashes the unmodified UTF-8 form value. */
    fun encode(): String = Json.encodeToString(serializer(), this)
}

@Serializable
data class FavoriteReceipt(
    val uid: Long,
    val epoch: String,
    val device_id: String,
    val seq: String,
    val committed_rev: String,
)

@Serializable
data class FavoriteReset(
    val uid: Long,
    val epoch: String,
    val committed_rev: String,
    val imported_count: Long,
    val next_reset_at_ms: Long,
)

@Serializable
data class FavoriteRefresh(
    val uid: Long,
    val epoch: String,
    val committed_rev: String,
    val checked: Int,
    val updated: Int,
    val skipped: Int,
    val next_tid: Long?,
)

object FavoriteIds {
    // Unicode White_Space as matched by PHP PCRE /\s+/u, including NEL and non-breaking spaces.
    private val whitespace = Regex("[\u0009-\u000D\u0020\u0085\u00A0\u1680\u2000-\u200A\u2028\u2029\u202F\u205F\u3000]+")

    fun rss(query: String, scopeFid: Long?): String {
        val keyword = query.replace(whitespace, " ").trim(' ').lowercase()
        val digest = "${scopeFid ?: 0}\n$keyword".encodeUtf8().sha256().hex()
        return "rss/$digest"
    }
}
