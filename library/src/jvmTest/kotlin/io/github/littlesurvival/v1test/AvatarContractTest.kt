package io.github.littlesurvival.v1test

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.payload.AvatarCrop
import io.github.littlesurvival.dto.payload.AvatarUploadPayload
import io.github.littlesurvival.dto.payload.DeleteAvatarPayload
import io.github.littlesurvival.dto.payload.UploadFile
import io.github.littlesurvival.dto.value.UserId
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.runBlocking
import kotlin.test.*

/** Exercises the three PHP home/spacecp/avatar outcomes with a synthetic session and URLs. */
class AvatarContractTest {
    private val hash = testHash()
    private val bytes = byteArrayOf(0x89.toByte(), 0, 13, 10, 0xff.toByte())
    private val file = UploadFile("頭像.png", bytes)
    private val fallback = "https://forum.example/data/avatar/noavatar.svg"

    private fun HttpRequestData.assertAvatar(method: HttpMethod) {
        assertEquals(method, this.method)
        assertEquals("forum.example", url.host)
        assertEquals("/bbs/source/plugin/yami_restful_api/v1/home.php", url.encodedPath)
        url.parameters.assertFields("mod" to "spacecp", "ac" to "avatar")
        assertTrue(headers[HttpHeaders.Cookie] == testAuthentication)
        assertEquals("app", headers["Yamibo-Client"])
        assertEquals("android", headers["Yamibo-Platform"])
    }

    private fun avatarUrl(size: String, timestamp: Int) =
        "https://images.example/avatar.php?uid=2&size=$size&ts=$timestamp"

    private fun writeResult(op: String, status: Int, timestamp: Int = 0): String {
        fun url(size: String) = if (status == 0) fallback else avatarUrl(size, timestamp)
        return """{"success":true,"api_version":"1.0","data":{"operation":"$op","uid":2,"avatarstatus":$status,
            "avatar_url":"${url("middle")}","avatars":{"big":"${url("big")}","middle":"${url("middle")}","small":"${url("small")}"}}}"""
    }

    @Test
    fun formProvidesCurrentMemberAndAllLimitsWithoutFetchingImageUrls(): Unit = runBlocking {
        var requests = 0
        fixture { request ->
            requests++
            request.assertAvatar(HttpMethod.Get)
            respond("""{"success":true,"api_version":"1.0","data":{"uid":2,"avatarstatus":0,"avatar_url":"$fallback",
                "avatars":{"big":"$fallback","middle":"$fallback","small":"$fallback"},
                "formhash":"${hash.value}","upload_field":"Filedata","formats":["jpeg","png","gif","bmp"],
                "max_upload_size":2097152,"max_pixels":16777216}}""", headers = jsonHeaders)
        }.use { api ->
            val form = api.home.spacecp.avatar.get().successValue()
            assertEquals(UserId(2), form.uid)
            assertEquals(0, form.avatarStatus)
            assertEquals(fallback, form.avatarUrl)
            assertTrue(form.formHash == hash)
            assertFalse(form.toString().contains(hash.value))
            assertEquals("Filedata", form.uploadField)
            assertEquals(listOf("jpeg", "png", "gif", "bmp"), form.formats)
            assertEquals(2_097_152L, form.maxUploadSize)
            assertEquals(16_777_216L, form.maxPixels)
        }
        assertEquals(1, requests)
    }

    @Test
    fun fullAndCroppedReplacementsKeepExactBinaryAndReturnAllFreshUrls(): Unit = runBlocking {
        var calls = 0
        fixture { request ->
            request.assertAvatar(HttpMethod.Post)
            val type = assertNotNull(request.body.contentType)
            assertEquals(ContentType.MultiPart.FormData, type.withoutParameters())
            val boundary = assertNotNull(type.parameter("boundary"))
            val parts = request.body.toByteArray().toString(Charsets.ISO_8859_1)
                .split("--$boundary").filter { it.startsWith("\r\n") }.map { it.removeSuffix("\r\n") }
            val fields = if (++calls == 1) emptyMap() else mapOf(
                "crop_x" to "200", "crop_y" to "0", "crop_width" to "200", "crop_height" to "300",
            )
            assertEquals(fields.size + 2, parts.size)
            fun content(name: String): ByteArray {
                val part = parts.single {
                    Regex("""[; ]name="?$name"?(?:[;\r\n ]|$)""").containsMatchIn(it.substringBefore("\r\n\r\n"))
                }
                return part.substringAfter("\r\n\r\n").toByteArray(Charsets.ISO_8859_1)
            }
            assertContentEquals(bytes, content("Filedata"))
            assertTrue(content("formhash").decodeToString() == hash.value)
            fields.forEach { (name, value) -> assertEquals(value, content(name).decodeToString()) }
            respond(writeResult("replace", 1, 1798460592 + calls), headers = jsonHeaders)
        }.use { api ->
            val avatar = api.home.spacecp.avatar
            val first = avatar.post(AvatarUploadPayload(hash, file)).successValue()
            assertEquals(avatarUrl("middle", 1798460593), first.avatarUrl)
            val replacement = avatar.post(AvatarUploadPayload(hash, file, AvatarCrop(200, 0, 200, 300))).successValue()
            assertEquals("replace", replacement.operation)
            assertEquals(1, replacement.avatarStatus)
            assertEquals(avatarUrl("big", 1798460594), replacement.avatars.big)
            assertEquals(avatarUrl("middle", 1798460594), replacement.avatars.middle)
            assertEquals(avatarUrl("small", 1798460594), replacement.avatars.small)
            assertEquals(replacement.avatars.middle, replacement.avatarUrl)
        }
        assertEquals(2, calls)
    }

    @Test
    fun deletionUsesOnlyExplicitUrlEncodedFieldsAndChecksTheAcknowledgement(): Unit = runBlocking {
        var calls = 0
        fixture { request ->
            request.assertAvatar(HttpMethod.Post)
            request.formFields().assertFields("formhash" to hash.value, "delete" to "1")
            val data = if (++calls == 1) writeResult("delete", 0) else writeResult("replace", 1)
            respond(data, headers = jsonHeaders)
        }.use { api ->
            val avatar = api.home.spacecp.avatar
            val result = avatar.delete(DeleteAvatarPayload(hash)).successValue()
            assertEquals("delete", result.operation)
            assertEquals(0, result.avatarStatus)
            assertEquals(fallback, result.avatars.big)
            assertEquals(fallback, result.avatars.middle)
            assertEquals(fallback, result.avatars.small)
            assertIs<YamiboResult.Failure>(avatar.delete(DeleteAvatarPayload(hash)))
        }
    }

    @Test
    fun uncertainStorageNeverReplaysOrFallsBackToAnotherHost(): Unit = runBlocking {
        var calls = 0
        fixture { request ->
            request.assertAvatar(HttpMethod.Post)
            calls++
            respond("""{"success":false,"api_version":"1.0","error":{"code":"avatar_unavailable",
                "message":"UCenter could not confirm the avatar change"}}""", HttpStatusCode.ServiceUnavailable, jsonHeaders)
        }.use { api ->
            val avatar = api.home.spacecp.avatar
            val replaced = assertIs<YamiboResult.ApiFailure>(avatar.post(AvatarUploadPayload(hash, file)))
            assertEquals(503, replaced.statusCode)
            assertEquals("avatar_unavailable", replaced.code)
            assertEquals(1, calls)
            assertIs<YamiboResult.ApiFailure>(avatar.delete(DeleteAvatarPayload(hash)))
        }
        assertEquals(2, calls)
    }

    @Test
    fun invalidPixelCoordinatesCannotBeSerialized() {
        assertFailsWith<IllegalArgumentException> { AvatarCrop(-1, 0, 1, 1) }
        assertFailsWith<IllegalArgumentException> { AvatarCrop(0, 0, 1, 0) }
        assertFailsWith<IllegalArgumentException> { AvatarCrop(0, 0, 100_000_000, 1) }
    }
}
