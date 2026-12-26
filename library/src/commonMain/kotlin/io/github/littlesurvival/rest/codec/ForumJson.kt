package io.github.littlesurvival.rest.codec

import io.github.littlesurvival.dto.page.ForumPage
import io.github.littlesurvival.dto.page.HomePage
import io.github.littlesurvival.dto.page.TagPage
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject

internal val homePageSerializer = HomePage.serializer().mapping {
    edit {
        rows("categories") { edit { rows("forums") { forum() } } }
        rows("favorite_forums") { forum() }
        record("hot_recommendations") {
            edit {
                rows("items") {
                    edit {
                        put("author", user(id = "author_id"))
                        put("timeCreate", time("dateline_text", "dateline"))
                    }
                }
            }
        }
    }
}

private fun JsonObject.forum() = edit {
    record("last_post") { edit { put("timeCreate", time()) } }
    record("lastpost") { edit { put("timeCreate", time()) } }
}

internal val forumPageSerializer = ForumPage.serializer().mapping {
    edit {
        rows("subforums") { forum() }
        rows("recommended_groups") { forum() }
        rows("recommended_threads") { edit { put("author", user()) } }
        record("live_thread") { edit { put("author", user()) } }
        record("announcement") {
            edit {
                put("author", user())
                put("startTime", time("start_time", "start_timestamp"))
            }
        }
        record("filters") {
            edit {
                // PHP encodes maps with consecutive integer keys (including empty maps) as lists.
                for (key in listOf("thread_type_counts", "thread_sort_counts")) {
                    val counts = get(key)
                    if (counts is JsonArray) put(key, buildJsonObject {
                        counts.forEachIndexed { index, value -> put(index.toString(), value) }
                    })
                }
            }
        }
        rows("threads") { summary(board = true) }
    }
}

private fun JsonObject.summary(board: Boolean) = edit {
    put("author", user(avatar = "author_avatar"))
    put("dateline", time("dateline", "dateline_timestamp"))
    put("lastpost", time("lastpost", "lastpost_timestamp"))
    if (board) {
        put("listing", this@summary.edit {
            nullIfZero("moved_to_tid")
            nullIfZero("linked_group_tid")
        })
    }
}

internal val tagPageSerializer = TagPage.serializer().mapping {
    edit {
        record("content") {
            edit {
                rows("threads") { summary(board = false) }
                rows("blogs") {
                    edit {
                        put("author", user("uid", "username"))
                        put("dateline", time())
                        put("summary", required("message"))
                        put("cover_url", required("pic"))
                        put("replies", required("reply_count"))
                        put("views", required("view_count"))
                    }
                }
            }
        }
    }
}
