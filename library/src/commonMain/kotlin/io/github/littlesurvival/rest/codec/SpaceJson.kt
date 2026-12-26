package io.github.littlesurvival.rest.codec

import io.github.littlesurvival.dto.model.FavoriteTarget
import io.github.littlesurvival.dto.page.FavoritePage
import io.github.littlesurvival.dto.page.PrivateMessageListPage
import io.github.littlesurvival.dto.page.PrivateMessagePage
import io.github.littlesurvival.dto.page.ProfilePage
import io.github.littlesurvival.dto.value.AlbumId
import io.github.littlesurvival.dto.value.BlogId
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
import kotlinx.serialization.json.long

internal val profilePageSerializer = ProfilePage.serializer().mapping {
    edit { put("profile", required("user")) }
}

internal val privateMessageListSerializer = PrivateMessageListPage.serializer().mapping {
    requireView("list")
    this
}

internal val privateMessageSerializer = PrivateMessagePage.serializer().mapping {
    requireView("conversation")
    edit { nullIfZero("conversation_id") }
}

private fun JsonObject.requireView(expected: String) {
    if (get("view") != JsonPrimitive(expected)) throw SerializationException("Unexpected private message view")
}

internal val favoritePageSerializer = FavoritePage.serializer().mapping {
    edit {
        rows("items") {
            edit { put("target", favoriteTarget(required("target_type"), required("target_id"))) }
        }
    }
}

internal fun favoriteTarget(type: JsonElement, id: JsonElement): JsonObject {
    val number = id.jsonPrimitive.long
    val target = when (val name = type.jsonPrimitive.content) {
        "tid", "thread" -> FavoriteTarget.Thread(ThreadId(number))
        "fid", "forum" -> FavoriteTarget.Forum(ForumId(number))
        "gid", "group" -> FavoriteTarget.Group(ForumId(number))
        "blogid", "blog" -> FavoriteTarget.Blog(BlogId(id.jsonPrimitive.int))
        "albumid", "album" -> FavoriteTarget.Album(AlbumId(id.jsonPrimitive.int))
        else -> FavoriteTarget.Other(name, number)
    }
    return Json.encodeToJsonElement(FavoriteTarget.serializer(), target).jsonObject
}
