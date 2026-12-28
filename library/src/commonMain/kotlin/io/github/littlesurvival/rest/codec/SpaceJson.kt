package io.github.littlesurvival.rest.codec

import io.github.littlesurvival.dto.model.FavoriteTarget
import io.github.littlesurvival.dto.page.AnnouncementListPage
import io.github.littlesurvival.dto.page.AnnouncementPage
import io.github.littlesurvival.dto.page.FavoritePage
import io.github.littlesurvival.dto.page.FriendRequestPage
import io.github.littlesurvival.dto.page.GroupMessagePage
import io.github.littlesurvival.dto.page.PrivateMessageListPage
import io.github.littlesurvival.dto.page.PrivateMessagePage
import io.github.littlesurvival.dto.page.ProfilePage
import io.github.littlesurvival.dto.page.UserSpaceFriendPage
import io.github.littlesurvival.dto.value.AlbumId
import io.github.littlesurvival.dto.value.ArticleId
import io.github.littlesurvival.dto.value.BlogId
import io.github.littlesurvival.dto.value.FormHash
import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.ThreadId
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

internal val profilePageSerializer = ProfilePage.serializer().mapping {
    edit { put("profile", required("user")) }
}

private fun JsonObject.liveFormHash() = (get("formhash") as? JsonPrimitive)
    ?.takeIf { it.isString && it.content.isNotBlank() }?.let { FormHash(it.content) }

internal val friendPageSerializer = UserSpaceFriendPage.serializer().withSessionFields { document ->
    formHash = document.liveFormHash()
}

internal val friendRequestPageSerializer = FriendRequestPage.serializer().withSessionFields { document ->
    formHash = requireNotNull(document.liveFormHash())
}

internal val privateMessageListSerializer = PrivateMessageListPage.serializer().mapping {
    requireView("list")
    this
}

internal val privateMessageSerializer = PrivateMessagePage.serializer().mapping {
    requireView("conversation")
    edit { nullIfZero("conversation_id") }
}

internal val groupMessageSerializer = GroupMessagePage.serializer().mapping {
    requireView("group")
    edit { nullIfZero("conversation_id") }
}

internal val announcementListSerializer = AnnouncementListPage.serializer().mapping {
    requireView("announcements")
    this
}

internal val announcementSerializer = AnnouncementPage.serializer().mapping {
    requireView("announcement")
    this
}

private fun JsonObject.requireView(expected: String) {
    if (get("view") != JsonPrimitive(expected)) throw SerializationException("Unexpected private message view")
    val viewer = required("viewer").jsonObject
    if (viewer["is_logged_in"] != JsonPrimitive(true) || viewer.required("uid").jsonPrimitive.int <= 0) {
        throw SerializationException("Expected a signed-in mailbox owner")
    }
}

internal val favoritePageSerializer = FavoritePage.serializer().mapping {
    edit {
        rows("items") {
            edit { put("target", favoriteTarget(required("target_type"), required("target_id"))) }
        }
    }
}

internal fun favoriteTarget(type: JsonElement, id: JsonElement): JsonObject {
    val number = id.jsonPrimitive.int
    val target = when (val name = type.jsonPrimitive.content) {
        "tid", "thread" -> FavoriteTarget.Thread(ThreadId(number))
        "fid", "forum" -> FavoriteTarget.Forum(ForumId(number))
        "gid", "group" -> FavoriteTarget.Group(ForumId(number))
        "blogid", "blog" -> FavoriteTarget.Blog(BlogId(number))
        "albumid", "album" -> FavoriteTarget.Album(AlbumId(number))
        "aid", "article" -> FavoriteTarget.Article(ArticleId(number))
        else -> FavoriteTarget.Other(name, number)
    }
    return Json.encodeToJsonElement(FavoriteTarget.serializer(), target).jsonObject
}
