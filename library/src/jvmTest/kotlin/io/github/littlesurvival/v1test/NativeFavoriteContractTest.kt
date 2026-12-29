package io.github.littlesurvival.v1test

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.model.FavoriteTarget
import io.github.littlesurvival.dto.model.FavoriteType
import io.github.littlesurvival.dto.payload.DeleteFavoritePayload
import io.github.littlesurvival.dto.payload.EditFavoritePayload
import io.github.littlesurvival.dto.payload.FavoritePayload
import io.github.littlesurvival.dto.query.AddFavoriteQuery
import io.github.littlesurvival.dto.query.DeleteFavoriteQuery
import io.github.littlesurvival.dto.query.DeleteFavoriteTargetQuery
import io.github.littlesurvival.dto.query.EditFavoriteQuery
import io.github.littlesurvival.dto.query.FavoriteQuery
import io.github.littlesurvival.dto.value.*
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.runBlocking
import kotlin.test.*

/** Discuz home.php favorites use the home_favorite row ID or one typed object selector. */
class NativeFavoriteContractTest {
    private val hash = testHash()
    private val owner = UserId(7)
    private val favorite = FavoriteId(36)
    private val selector = arrayOf("mod" to "spacecp", "ac" to "favorite")

    private data class Case(val type: String, val target: FavoriteTarget.Writable, val spaceOwner: UserId? = null)

    @Test
    fun nativeAddAndDeleteBindExactlyOneTargetAndOnlyAddUsesTheSpaceOwner(): Unit = runBlocking {
        val description = "[b]範例 + &[/b]"
        val cases = listOf(
            Case("thread", FavoriteTarget.Thread(ThreadId(2))),
            Case("forum", FavoriteTarget.Forum(ForumId(2))),
            Case("group", FavoriteTarget.Group(ForumId(2))),
            Case("blog", FavoriteTarget.Blog(BlogId(2)), owner),
            Case("album", FavoriteTarget.Album(AlbumId(2)), owner),
            Case("article", FavoriteTarget.Article(ArticleId(2))),
        )
        for ((type, target, spaceOwner) in cases) {
            var calls = 0
            fixture { request ->
                assertEquals(HttpMethod.Post, request.method)
                assertEquals("/bbs/source/plugin/yami_restful_api/v1/home.php", request.url.encodedPath)
                val query = request.url.parameters
                val fixed = arrayOf(*selector, "type" to type, "id" to "2")
                val code = if (++calls == 1) {
                    if (spaceOwner != null) query.assertFields(*fixed, "spaceuid" to "7") else query.assertFields(*fixed)
                    request.formFields().assertFields("formhash" to hash.value, "favoritesubmit" to "true", "description" to description)
                    "favorite_do_success"
                } else {
                    query.assertFields(*fixed, "op" to "delete")
                    request.formFields().assertFields("formhash" to hash.value, "deletesubmit" to "true")
                    "do_success"
                }
                respond("""{"success":true,"api_version":"1.0","data":{"identifiers":{"id":2,"type":"$type"},
                    "message":"ok","message_code":"$code","operation":"favorite","values":{"favid":36,"id":2}}}""",
                    headers = jsonHeaders)
            }.use { api ->
                val favorites = api.home.spacecp.favorite
                val add = AddFavoriteQuery(target, spaceOwner)
                val added = favorites.post(add, FavoritePayload(hash, description)).successValue()
                assertEquals(target, added.target)
                assertEquals(favorite, added.favoriteId)
                assertNull(added.op)
                val deleted = favorites.post(DeleteFavoriteTargetQuery(target), DeleteFavoritePayload(hash)).successValue()
                assertEquals(target, deleted.target)
                assertEquals(favorite, deleted.favoriteId)
            }
            assertEquals(2, calls)
        }
    }

    @Test
    fun editsAndExplicitClearsOnlyAddressTheFavoriteRow(): Unit = runBlocking {
        val update = "[b]說明 + &[/b]"
        var calls = 0
        fixture { request ->
            assertEquals(HttpMethod.Post, request.method)
            request.url.parameters.assertFields(*selector, "op" to "edit", "favid" to "36")
            val value = if (++calls == 1) update else ""
            request.formFields().assertFields("formhash" to hash.value, "editsubmit" to "1", "description" to value)
            respond("""{"success":true,"api_version":"1.0","data":{"operation":"favorite","message_code":"do_success",
                "message":"操作成功 ","identifiers":{"favid":36,"op":"edit"},"values":[]}}""", headers = jsonHeaders)
        }.use { api ->
            for (description in listOf(update, "")) {
                val payload = EditFavoritePayload(hash, description)
                assertFalse(payload.toString().contains(update))
                val result = api.home.spacecp.favorite.post(EditFavoriteQuery(favorite), payload).successValue()
                assertEquals("favorite", result.operation)
                assertEquals("edit", result.op)
                assertEquals(favorite, result.favoriteId)
                assertNull(result.target)
            }
        }
        assertEquals(2, calls)
    }

    @Test
    fun aMissingOrForeignFavoriteIsNotRecreatedAndWrongEditTargetsAreRejected(): Unit = runBlocking {
        var attempts = 0
        fixture { request ->
            request.url.parameters.assertFields(*selector, "op" to "edit", "favid" to "36")
            if (++attempts == 1) {
                respond("""{"success":false,"api_version":"1.0","error":{
                    "code":"favorite_does_not_exist","message":"Favorite not found"}}""", HttpStatusCode.NotFound, jsonHeaders)
            } else {
                respond("""{"success":true,"api_version":"1.0","data":{"operation":"favorite","message_code":"do_success",
                    "message":"ok","identifiers":{"favid":37,"op":"edit"},"values":[]}}""", headers = jsonHeaders)
            }
        }.use { api ->
            val edit = EditFavoriteQuery(favorite)
            val payload = EditFavoritePayload(hash, "")
            val favorites = api.home.spacecp.favorite
            val failed = assertIs<YamiboResult.ApiFailure>(favorites.post(edit, payload))
            assertEquals("favorite_does_not_exist", failed.code)
            assertEquals(1, attempts)
            assertIs<YamiboResult.Failure>(favorites.post(edit, payload))
        }
        assertEquals(2, attempts)
    }

    @Test
    fun aDifferentObjectOrConflictingRowIdCannotConfirmAFavoriteWrite(): Unit = runBlocking {
        val target = FavoriteTarget.Thread(ThreadId(2))
        var calls = 0
        fixture {
            val ids = when (++calls) {
                1 -> """{"type":"forum","id":2}"""
                2 -> """{"type":"thread","id":3}"""
                3 -> """{"favid":37}"""
                else -> fail("Unexpected replay")
            }
            respond("""{"success":true,"api_version":"1.0","data":{"operation":"favorite","message_code":"do_success",
                "message":"ok","identifiers":$ids,"values":{"favid":36}}}""", headers = jsonHeaders)
        }.use { api ->
            val favorites = api.home.spacecp.favorite
            assertIs<YamiboResult.Failure>(favorites.post(AddFavoriteQuery(target), FavoritePayload(hash)))
            assertIs<YamiboResult.Failure>(favorites.post(DeleteFavoriteTargetQuery(target), DeleteFavoritePayload(hash)))
            assertIs<YamiboResult.Failure>(favorites.post(DeleteFavoriteQuery(favorite), DeleteFavoritePayload(hash)))
        }
        assertEquals(3, calls)
    }

    @Test
    fun listKeepsNativeIdsRenderedDescriptionsAndUnknownTargets(): Unit = runBlocking {
        fixture { request ->
            assertEquals(HttpMethod.Get, request.method)
            request.url.parameters.assertFields("mod" to "space", "do" to "favorite", "type" to "group", "page" to "2")
            fun item(id: Int, type: String) = """{"favorite_id":$id,"target_id":2,"target_type":"$type","name":"Example",
                "url":"https://forum.example/","description":"sample","description_html":"<strong>sample</strong>",
                "dateline":{"timestamp":1798456153,"datetime":"2026-12-28 19:09:13"}}"""
            respond("""{"success":true,"api_version":"1.0","data":{"view":"favorite","type":"group",
                "viewer":{"groupid":12,"is_admin":false,"is_logged_in":true,"uid":2,"username":"fixture"},
                "pagination":{"page":2,"page_size":20,"total":22,"total_pages":2,"returned":2,"has_more":false},
                "items":[${item(36, "gid")},${item(37, "unknown")}]}}""", headers = jsonHeaders)
        }.use { api ->
            val page = api.home.space.favorite.get(FavoriteQuery(FavoriteType.Group, 2)).successValue()
            assertEquals(FavoriteTarget.Group(ForumId(2)), page.items.first().target)
            assertEquals(favorite, page.items.first().favoriteId)
            assertEquals("<strong>sample</strong>", page.items.first().descriptionHtml)
            assertEquals("sample", page.items.first().description)
            assertEquals(FavoriteTarget.Other("unknown", 2), page.items.last().target)
            assertFalse(page.toString().contains("sample"))
        }
    }

    @Test
    fun invalidIdsMissingOwnersAndMalformedEditsFailBeforeTheNetwork(): Unit = runBlocking {
        assertFailsWith<IllegalArgumentException> { AddFavoriteQuery(FavoriteTarget.Album(AlbumId(2))) }
        assertFailsWith<IllegalArgumentException> { AddFavoriteQuery(FavoriteTarget.Blog(BlogId(2)), UserId(0)) }
        assertFailsWith<IllegalArgumentException> { AddFavoriteQuery(FavoriteTarget.Article(ArticleId(2)), owner) }
        assertFailsWith<IllegalArgumentException> { EditFavoriteQuery(FavoriteId(16_777_216)) }
        assertFailsWith<IllegalArgumentException> { EditFavoritePayload(hash, "\u0000") }
        assertFailsWith<IllegalArgumentException> { EditFavoritePayload(hash, " \t\n") }
        assertFailsWith<IllegalArgumentException> { EditFavoritePayload(hash, "圖".repeat(21_846)) }
        fixture { fail("Unexpected favorite request") }.use { api ->
            val favorites = api.home.spacecp.favorite
            assertFailsWith<IllegalArgumentException> {
                favorites.post(AddFavoriteQuery(FavoriteTarget.Album(AlbumId(0)), owner), FavoritePayload(hash))
            }
            assertFailsWith<IllegalArgumentException> {
                favorites.post(DeleteFavoriteTargetQuery(FavoriteTarget.Article(ArticleId(0))), DeleteFavoritePayload(hash))
            }
        }
    }
}
