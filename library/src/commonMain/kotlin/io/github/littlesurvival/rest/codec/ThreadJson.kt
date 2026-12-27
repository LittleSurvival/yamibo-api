package io.github.littlesurvival.rest.codec

import io.github.littlesurvival.dto.page.RatingPage
import io.github.littlesurvival.dto.page.ThreadPage
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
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
                if (get("debate") == JsonArray(emptyList())) put("debate", JsonNull)
            }
        }
    }
}

private fun JsonObject.post(): JsonObject = edit {
    put("author", user())
    put("timeCreate", time())
    put("permissions", buildJsonObject {
        put("can_reply", required("can_reply"))
        put("can_comment", required("can_comment"))
        put("can_rate", required("can_rate"))
        this@post["can_edit"]?.let { put("can_edit", it) }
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
