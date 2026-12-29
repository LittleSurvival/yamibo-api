package io.github.littlesurvival.rest.codec

import io.github.littlesurvival.dto.page.PostAppendForm
import io.github.littlesurvival.dto.page.RatingPage
import io.github.littlesurvival.dto.page.ThreadPage
import io.github.littlesurvival.dto.value.FormHash
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject

internal val threadPageSerializer = ThreadPage.serializer().mapping {
    edit {
        record("thread") {
            edit {
                put("author", user())
                put("timeCreate", time())
                put("lastUpdate", time("lastpost", "lastpost_timestamp"))
            }
        }
        record("pagination") {
            edit {
                nullIfZero("authorid")
                nullIfZero("viewpid")
            }
        }
        rows("posts") { post() }
        record("special") {
            edit {
                record("reward") {
                    edit {
                        // Unsolved rewards carry a PHP empty array instead of a post.
                        if (get("bestpost") == JsonArray(emptyList())) put("bestpost", JsonNull)
                        record("bestpost") {
                            edit {
                                put("author", user())
                                if ("dateline" in this) put("timeCreate", time())
                            }
                        }
                    }
                }
                record("activity") {
                    edit { displayText("starttimefrom", "starttimeto", "expiration", "credit_type") }
                }
                if (get("debate") == JsonArray(emptyList())) put("debate", JsonNull)
                record("debate") {
                    edit {
                        displayText("starttime", "endtime")
                        for (key in listOf("affirm_members", "negative_members")) {
                            rows(key) { edit { this["avatar"]?.let { put("avatar_url", it) } } }
                        }
                    }
                }
            }
        }
    }
}.withSessionFields { document ->
    val form = document["postappend_form"] as? JsonObject ?: return@withSessionFields
    val token = form["formhash"] as? JsonPrimitive ?: return@withSessionFields
    if (token.isString && token.content.isNotBlank() && form["postappendsubmit"] == JsonPrimitive(1) &&
        form["postappendmessage"] == JsonPrimitive("") && posts.any { it.permissions.canAppend == true }) {
        postAppendForm = PostAppendForm(FormHash(token.content), 1, "")
    }
}

/** Native display fields can be either formatted text or a number such as 0 for no deadline. */
private fun MutableMap<String, JsonElement>.displayText(vararg keys: String) {
    for (key in keys) {
        val value = get(key) as? JsonPrimitive ?: continue
        if (value != JsonNull && !value.isString) put(key, JsonPrimitive(value.content))
    }
}

private fun JsonObject.post(): JsonObject = edit {
    put("author", user())
    put("timeCreate", time())
    put("permissions", buildJsonObject {
        put("can_reply", required("can_reply"))
        put("can_comment", required("can_comment"))
        put("can_rate", required("can_rate"))
        for (key in optionalPostPermissions) this@post[key]?.let { put(key, it) }
    })
    if (get("comment_summary") == JsonArray(emptyList())) put("comment_summary", JsonNull)
    rows("comments") {
        edit {
            put("author", user())
            put("timeCreate", time())
        }
    }
    rows("attachments") { edit { put("timeUpload", time()) } }
    val rating = fields(
        "rate", "rate_times", "rate_user_count", "rate_user_count_exact",
        "rate_summary", "ratelog", "ratelog_more", "ratelog_endpoint",
    )
    put("rateBlock", rating.edit {
        rows("ratelog") { edit { put("user", user("uid", "username")) } }
    })
}

private val optionalPostPermissions = listOf(
    "can_edit", "can_get_edit_form", "can_delete", "can_append", "can_postreview", "can_select_bestanswer",
)

internal val ratingPageSerializer = RatingPage.serializer().mapping {
    edit {
        rows("ratelog") {
            edit {
                put("user", user("uid", "username", profile = "profile_url"))
                put("timeCreate", time())
                put("credit", fields("extcredits", "score", "title", "unit", "score_text"))
            }
        }
    }
}
