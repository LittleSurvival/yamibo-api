package io.github.littlesurvival.v1test

import io.github.littlesurvival.dto.payload.UploadFile
import io.github.littlesurvival.dto.payload.UploadPayload
import io.github.littlesurvival.dto.value.AlbumCategoryId
import io.github.littlesurvival.dto.value.AlbumId
import io.github.littlesurvival.dto.value.AlbumPictureId
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.runBlocking
import kotlin.test.*

/** Extends the existing HTTP binary upload tests with the new album and quota contracts. */
class AlbumUploadContractTest {
    private val hash = testHash()
    private val file = UploadFile("photo.png", byteArrayOf(1, 2, 3))

    @Test
    fun bothConfigEndpointsExposeTheSameRulesAndPreserveUnlimitedExhaustedAndLegacyValues(): Unit = runBlocking {
        var step = 0
        fixture { request ->
            assertEquals(HttpMethod.Get, request.method)
            val action = if (++step % 2 == 1) "upload" else "swfupload"
            request.url.parameters.assertFields("mod" to "spacecp", "ac" to action)
            val settings = when (step) {
                1, 2 -> ""","formhash":"${hash.value}","categories":[{"catid":4,"upid":0,"catname":"Photos"}],
                    "category_required":true,"space_quota":{"used_bytes":100,"limit_bytes":2097152,"remaining_bytes":2097052}"""
                3 -> ""","categories":[],"category_required":false,
                    "space_quota":{"used_bytes":4294967296,"limit_bytes":null,"remaining_bytes":null}"""
                4 -> ""","space_quota":{"used_bytes":100,"limit_bytes":99,"remaining_bytes":0}"""
                else -> ""
            }
            respond("""{"success":true,"api_version":"1.0","data":{
                "ac":"$action","viewer":{"uid":2,"username":"fixture","groupid":12,"is_logged_in":true,"is_admin":false},
                "data":{"enabled":${step != 3},"image_extensions":"*.jpg;*.jpeg;*.gif;*.png","max_image_size":185,
                "upload_field":"Filedata","albums":[{"albumid":1,"albumname":"Example","friend":0,"picnum":1}]$settings}}}""",
                headers = jsonHeaders)
        }.use { api ->
            val cp = api.home.spacecp
            val config = cp.upload.get().successValue().config
            assertTrue(config == cp.swfupload.get().successValue().config)
            assertTrue(config.formHash == hash)
            assertEquals(AlbumCategoryId(4), config.categories?.single()?.categoryId)
            assertEquals(true, config.categoryRequired)
            assertEquals(2097052L, config.spaceQuota?.remainingBytes)
            val unlimited = cp.upload.get().successValue().config
            assertFalse(unlimited.enabled)
            assertEquals(4294967296L, unlimited.spaceQuota?.usedBytes)
            assertNull(unlimited.spaceQuota?.limitBytes)
            assertNull(unlimited.spaceQuota?.remainingBytes)
            assertEquals(false, unlimited.categoryRequired)
            assertTrue(assertNotNull(unlimited.categories).isEmpty())
            assertEquals(0L, cp.swfupload.get().successValue().config.spaceQuota?.remainingBytes)
            val legacy = cp.upload.get().successValue().config
            assertNull(legacy.formHash)
            assertNull(legacy.spaceQuota)
            assertNull(legacy.categories)
            assertNull(legacy.categoryRequired)
        }
    }

    @Test
    fun inlineCreationAndBothDefaultAlbumFormsUseExactMultipartTargets(): Unit = runBlocking {
        val inline = UploadPayload(hash, file, title = "", categoryId = AlbumCategoryId(4), newAlbumName = "旅行 & +")
        val explicit = UploadPayload(hash, file, albumId = AlbumId(0))
        val omitted = UploadPayload(hash, file)
        var step = 0
        fixture { request ->
            assertEquals(HttpMethod.Post, request.method)
            request.url.parameters.assertFields("mod" to "spacecp", "ac" to "swfupload")
            val type = assertNotNull(request.body.contentType)
            assertEquals(ContentType.MultiPart.FormData, type.withoutParameters())
            val boundary = assertNotNull(type.parameter("boundary"))
            val parts = request.body.toByteArray().decodeToString().split("--$boundary")
                .filter { it.startsWith("\r\n") }.map { it.removeSuffix("\r\n") }
            val expected = when (++step) {
                1 -> mapOf("albumid" to "new:旅行 & +", "title" to "", "catid" to "4")
                2 -> mapOf("albumid" to "0")
                else -> emptyMap()
            } + mapOf("formhash" to hash.value, "Filedata" to "\u0001\u0002\u0003")
            assertEquals(expected.size, parts.size)
            for ((name, value) in expected) {
                val pattern = Regex("""[; ]name="?$name"?(?:[;\r\n ]|$)""")
                val part = parts.single { pattern.containsMatchIn(it.substringBefore("\r\n\r\n")) }
                assertTrue(part.substringAfter("\r\n\r\n") == value, "Unexpected multipart value for $name")
            }
            val target = if (step == 1) 6 else 0
            respond("""{"success":true,"api_version":"1.0","data":{"operation":"swfupload","albumid":$target,
                "filename":"photo.png","picid":12,"size":185,"status":1,"url":""}}""", HttpStatusCode.Created, jsonHeaders)
        }.use { api ->
            val upload = api.home.spacecp.swfupload
            for (payload in listOf(inline, explicit, omitted)) {
                val result = upload.post(payload).successValue()
                assertEquals(AlbumId(if (payload == inline) 6 else 0), result.albumId)
                assertEquals(AlbumPictureId(12), result.pictureId)
                assertEquals(1, result.status)
                assertEquals("", result.url)
            }
        }
    }

    @Test
    fun inlineAlbumCannotSilentlyOverrideANumericTargetOrFallBackToDefault() {
        assertFailsWith<IllegalArgumentException> { UploadPayload(hash, file, albumId = AlbumId(0), newAlbumName = "A") }
        assertFailsWith<IllegalArgumentException> { UploadPayload(hash, file, newAlbumName = " 0 ") }
        assertFailsWith<IllegalArgumentException> { UploadPayload(hash, file, newAlbumName = " ") }
        assertFailsWith<IllegalArgumentException> {
            UploadPayload(hash, file, newAlbumName = "A", categoryId = AlbumCategoryId(65536))
        }
    }
}
