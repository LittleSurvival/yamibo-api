package io.github.littlesurvival.v1test

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.model.AlbumPhotoDestination
import io.github.littlesurvival.dto.model.AlbumPrivacy
import io.github.littlesurvival.dto.payload.*
import io.github.littlesurvival.dto.query.*
import io.github.littlesurvival.dto.value.AlbumCategoryId
import io.github.littlesurvival.dto.value.AlbumId
import io.github.littlesurvival.dto.value.AlbumPictureId
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.runBlocking
import kotlin.test.*

/** Protects URL-bound targets, partial settings and explicit opt-in for destructive changes. */
class AlbumMutationContractTest {
    private val hash = testHash()
    private val named = AlbumId(19)
    private val default = AlbumId(0)
    private val other = AlbumId(21)
    private val picture = AlbumPictureId(44)
    private val single = EditAlbumPhotoQuery(named, picture)
    private val edit = EditAlbumQuery(named)
    private val delete = DeleteAlbumQuery(named)

    private fun HttpRequestData.assertTarget(op: String, vararg fields: Pair<String, String>) {
        assertEquals(HttpMethod.Post, method)
        assertEquals("/bbs/source/plugin/yami_restful_api/v1/home.php", url.encodedPath)
        url.parameters.assertFields("mod" to "spacecp", "ac" to "album", "op" to op, *fields)
    }

    private fun HttpRequestData.assertBody(submit: String, vararg fields: Pair<String, String>) {
        formFields().assertFields("formhash" to hash.value, submit to "1", *fields)
    }

    private fun success(data: String) = """{"success":true,"api_version":"1.0","data":$data}"""

    @Test
    fun albumCreationSendsExplicitPrivacyAndDistinguishesReuse(): Unit = runBlocking {
        val secret = testHash().value.take(9) + "🌻"
        val names = mutableListOf("readerA", "readerB")
        val selected = CreateAlbumPayload(hash, "Readers", AlbumPrivacy.Selected, targetNames = names)
        names.clear()
        val locked = CreateAlbumPayload(hash, "A & B", AlbumPrivacy.Password, "簡介", AlbumCategoryId(9), password = secret)
        assertFalse(locked.toString().contains(secret))
        var calls = 0
        fixture { request ->
            request.assertTarget("add")
            val created = ++calls != 2
            if (calls <= 2) {
                request.assertAudienceRequired("albumsubmit", "friend", "password")
                request.assertBody("albumsubmit", "albumname" to "A & B", "friend" to "4", "password" to secret,
                    "catid" to "9", "depict" to "簡介")
            } else {
                request.assertAudienceRequired("albumsubmit", "friend", "target_names")
                request.assertBody("albumsubmit", "albumname" to "Readers", "friend" to "2",
                    "target_names" to "readerA readerB")
            }
            val albumId = if (calls <= 2) 19 else 21
            respond(success("""{"operation":"add","albumid":$albumId,"created":$created}"""),
                if (created) HttpStatusCode.Created else HttpStatusCode.OK, jsonHeaders)
        }.use { api ->
            val albums = api.home.spacecp.album
            assertEquals(true, albums.post(locked).successValue().created)
            assertEquals(false, albums.post(locked).successValue().created)
            assertEquals(other, albums.post(selected).successValue().albumId)
        }
    }

    @Test
    fun editsOmitUnchangedSettingsAndPreserveExplicitEmptyAndZero(): Unit = runBlocking {
        val names = mutableListOf("readerA", "readerB")
        val secret = testHash().value.take(8)
        val audience = UpdateAlbumPayload(hash, targetNames = names)
        names[1] = "unintended"
        val patches = listOf(
            UpdateAlbumPayload(hash, name = "新名稱") to arrayOf("albumname" to "新名稱"),
            UpdateAlbumPayload(hash, description = "", categoryId = AlbumCategoryId(0)) to arrayOf("depict" to "", "catid" to "0"),
            UpdateAlbumPayload(hash, password = secret) to arrayOf("password" to secret),
            audience to arrayOf("target_names" to "readerA readerB"),
            UpdateAlbumPayload(hash, privacy = AlbumPrivacy.Private) to arrayOf("friend" to "3"),
            UpdateAlbumPayload(hash, privacy = AlbumPrivacy.Friends) to arrayOf("friend" to "1"),
            UpdateAlbumPayload(hash, privacy = AlbumPrivacy.Public) to arrayOf("friend" to "0"),
        )
        for ((patch, expected) in patches) {
            fixture { request ->
                request.assertTarget("edit", "albumid" to "19")
                request.assertBody("editsubmit", *expected)
                respond(success("""{"operation":"edit","albumid":19}"""), headers = jsonHeaders)
            }.use { api ->
                val result = api.home.spacecp.album.post(edit, patch).successValue()
                assertEquals(named, result.albumId)
                assertNull(result.created)
            }
        }
    }

    @Test
    fun deletingAnAlbumRequiresItsOwnDestinationAndNeverInfersConfirmation(): Unit = runBlocking {
        val keep = AlbumPhotoDestination.MoveTo(other)
        val keepInDefault = AlbumPhotoDestination.MoveTo(default)
        val remove = AlbumPhotoDestination.DeletePhotos
        var calls = 0
        fixture { request ->
            request.assertTarget("delete", "albumid" to "19")
            val destination = when (++calls) {
                1 -> {
                    request.assertBody("deletesubmit", "moveto" to "21")
                    21
                }
                2 -> {
                    request.assertBody("deletesubmit", "moveto" to "0", "allow_visibility_change" to "1")
                    0
                }
                else -> {
                    request.assertBody("deletesubmit", "moveto" to "-1")
                    -1
                }
            }
            respond(success("""{"operation":"delete","albumid":19,"moveto":$destination,"photo_count":2}"""),
                headers = jsonHeaders)
        }.use { api ->
            val albums = api.home.spacecp.album
            for (target in listOf(keep, keepInDefault, remove)) {
                val payload = DeleteAlbumPayload(hash, target, allowVisibilityChange = target == keepInDefault)
                val result = albums.delete(delete, payload).successValue()
                assertEquals(target, result.destination)
                assertEquals(2, result.photoCount)
            }
        }
    }

    @Test
    fun makingAnAlbumPrivateRequiresConfirmationForThatAlbum(): Unit = runBlocking {
        val change = UpdateAlbumPayload(hash, privacy = AlbumPrivacy.Private)
        for (result in listOf("""{"operation":"edit","albumid":21}""", """{"operation":"delete","albumid":19}""")) {
            fixture { respond(success(result), headers = jsonHeaders) }.use { api ->
                assertIs<YamiboResult.Failure>(api.home.spacecp.album.post(edit, change))
            }
        }
        for (result in listOf("""{"operation":"edit","albumid":19}""", """{"operation":"add","albumid":0}""")) {
            fixture { respond(success(result), headers = jsonHeaders) }.use { api ->
                val create = CreateAlbumPayload(hash, "Example", AlbumPrivacy.Private)
                assertIs<YamiboResult.Failure>(api.home.spacecp.album.post(create))
            }
        }
    }

    @Test
    fun deletionCannotConfirmPermanentPhotoLossWhenTheUserChoseAMove(): Unit = runBlocking {
        val keep = DeleteAlbumPayload(hash, AlbumPhotoDestination.MoveTo(other))
        val receipt = """{"operation":"delete","albumid":19,"moveto":21,"photo_count":2}"""
        for (data in listOf(receipt.replace("21", "-1"), receipt.replace("21", "0"),
            receipt.replace("19", "18"), receipt.replace("delete", "edit"), receipt.replace(":2}", ":-1}"))) {
            var calls = 0
            fixture { request ->
                calls++
                request.assertBody("deletesubmit", "moveto" to "21")
                respond(success(data), headers = jsonHeaders)
            }.use { api -> assertIs<YamiboResult.Failure>(api.home.spacecp.album.delete(delete, keep)) }
            assertEquals(1, calls)
        }
    }

    @Test
    fun aPhotoWriteMustConfirmTheSameSourceActionAndDestination(): Unit = runBlocking {
        val deleted = """{"operation":"editpic","albumid":19,"picid":44,"subop":"delete","status":0}"""
        val moved = deleted.replace("delete", "move").dropLast(1) + ""","newalbumid":21}"""
        for (data in listOf(moved, deleted.replace("44", "45"), deleted.replace("19", "0"),
            deleted.replace("editpic", "setpic"), deleted.dropLast(1) + ""","newalbumid":21}""")) {
            fixture { respond(success(data), headers = jsonHeaders) }.use { api ->
                assertIs<YamiboResult.Failure>(api.home.spacecp.album.delete(single, DeleteAlbumPhotoPayload(hash)))
            }
        }
        for (data in listOf(deleted, moved.replace("21", "0"), moved.replace(""","newalbumid":21""", ""))) {
            fixture { respond(success(data), headers = jsonHeaders) }.use { api ->
                assertIs<YamiboResult.Failure>(api.home.spacecp.album.move(single, MoveAlbumPhotoPayload(hash, other)))
            }
        }
    }

    @Test
    fun visibilityConflictRequiresAnotherExplicitMoveAndPreservesSourceAndDestination(): Unit = runBlocking {
        var attempts = 0
        fixture { request ->
            request.assertTarget("editpic", "albumid" to "19", "picid" to "44", "subop" to "move")
            if (++attempts == 1) {
                request.assertBody("editpicsubmit", "newalbumid" to "0")
                respond("""{"success":false,"api_version":"1.0","error":{"code":"album_visibility_change",
                    "message":"Confirm the change of audience before moving photos"}}""", HttpStatusCode.Conflict, jsonHeaders)
            } else {
                request.assertBody("editpicsubmit", "newalbumid" to "0", "allow_visibility_change" to "1")
                respond(success("""{"operation":"editpic","albumid":19,"picid":44,"subop":"move","status":0,"newalbumid":0}"""),
                    headers = jsonHeaders)
            }
        }.use { api ->
            val albums = api.home.spacecp.album
            val denied = assertIs<YamiboResult.ApiFailure>(albums.move(single, MoveAlbumPhotoPayload(hash, default)))
            assertEquals(409, denied.statusCode)
            assertEquals("album_visibility_change", denied.code)
            assertEquals(1, attempts)
            val confirmed = MoveAlbumPhotoPayload(hash, default, allowVisibilityChange = true)
            val result = albums.move(single, confirmed).successValue()
            assertEquals(named, result.albumId)
            assertEquals(default, result.newAlbumId)
            assertEquals(picture, result.pictureId)
        }
        assertEquals(2, attempts)
    }

    @Test
    fun coverTitleAndDeletionTargetExactlyOnePhotoAndKeepModerationStatus(): Unit = runBlocking {
        val unfiled = EditAlbumPhotoQuery(default, picture)
        var calls = 0
        fixture { request ->
            val result = when (++calls) {
                1 -> {
                    request.assertTarget("setpic", "albumid" to "19", "picid" to "44")
                    request.assertBody("editpicsubmit")
                    """{"operation":"setpic","albumid":19,"picid":44,"subop":null,"status":0}"""
                }
                2, 3 -> {
                    val title = if (calls == 2) "A & B + 圖" else ""
                    request.assertTarget("editpic", "albumid" to "0", "picid" to "44", "subop" to "update")
                    request.assertBody("editpicsubmit", "title" to title)
                    """{"operation":"editpic","albumid":0,"picid":44,"subop":"update","status":1,"title":"$title"}"""
                }
                else -> {
                    request.assertTarget("editpic", "albumid" to "0", "picid" to "44", "subop" to "delete")
                    request.assertBody("editpicsubmit")
                    """{"operation":"editpic","albumid":0,"picid":44,"subop":"delete","status":1}"""
                }
            }
            respond(success(result), headers = jsonHeaders)
        }.use { api ->
            val albums = api.home.spacecp.album
            val cover = albums.setCover(single, SetAlbumCoverPayload(hash)).successValue()
            assertNull(cover.subOperation)
            for (title in listOf("A & B + 圖", "")) {
                val result = albums.post(unfiled, UpdateAlbumPhotoPayload(hash, title)).successValue()
                assertEquals(title, result.title)
                assertEquals(1, result.status)
            }
            val deleted = albums.delete(unfiled, DeleteAlbumPhotoPayload(hash)).successValue()
            assertEquals("delete", deleted.subOperation)
            assertNull(deleted.title)
        }
    }

    @Test
    fun rejectsMissingAudienceInvalidTargetsAndAmbiguousDestinationsBeforeSending(): Unit = runBlocking {
        val secret = testHash().value.take(5)
        val invalid = listOf("", "0", " $secret", "$secret ", secret + "\u0001", "$secret&", secret.repeat(3), "\uD800")
        for (value in invalid) {
            assertFailsWith<IllegalArgumentException> { UpdateAlbumPayload(hash, password = value) }
        }
        assertFailsWith<IllegalArgumentException> { CreateAlbumPayload(hash, "Album", AlbumPrivacy.Selected) }
        assertFailsWith<IllegalArgumentException> { CreateAlbumPayload(hash, "Album", AlbumPrivacy.Password) }
        assertFailsWith<IllegalArgumentException> { UpdateAlbumPayload(hash) }
        assertFailsWith<IllegalArgumentException> { UpdateAlbumPayload(hash, targetNames = emptyList()) }
        assertFailsWith<IllegalArgumentException> { UpdateAlbumPayload(hash, targetNames = listOf("a,b")) }
        assertFailsWith<IllegalArgumentException> { UpdateAlbumPayload(hash, targetNames = listOf("a\u0085b")) }
        assertFailsWith<IllegalArgumentException> { UpdateAlbumPayload(hash, privacy = AlbumPrivacy.Public, password = secret) }
        assertFailsWith<IllegalArgumentException> { AlbumListQuery(perPage = 51) }
        assertFailsWith<IllegalArgumentException> { AlbumPhotoQuery(AlbumPictureId(0)) }
        assertFailsWith<IllegalArgumentException> { EditAlbumQuery(default) }
        assertFailsWith<IllegalArgumentException> { DeleteAlbumQuery(default) }
        assertFailsWith<IllegalArgumentException> { DeleteAlbumPayload(hash, AlbumPhotoDestination.DeletePhotos, true) }
        fixture { fail("Invalid album operation reached the network") }.use { api ->
            val albums = api.home.spacecp.album
            assertFailsWith<IllegalArgumentException> {
                albums.setCover(EditAlbumPhotoQuery(default, picture), SetAlbumCoverPayload(hash))
            }
            assertFailsWith<IllegalArgumentException> { albums.move(single, MoveAlbumPhotoPayload(hash, named)) }
            assertFailsWith<IllegalArgumentException> {
                albums.delete(delete, DeleteAlbumPayload(hash, AlbumPhotoDestination.MoveTo(named)))
            }
        }
    }
}
