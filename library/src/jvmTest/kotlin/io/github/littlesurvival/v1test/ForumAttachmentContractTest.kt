package io.github.littlesurvival.v1test

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.payload.*
import io.github.littlesurvival.dto.query.*
import io.github.littlesurvival.dto.value.AttachmentId
import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.PostId
import io.github.littlesurvival.dto.value.ThreadId
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.*
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.*
import kotlin.test.*

/** Uses the upload and AJAX wire formats, with a synthetic host and test-only inputs. */
class ForumAttachmentContractTest {
    private val hash = testHash()
    private val fid = ForumId(2)
    private val tid = ThreadId(12)
    private val pid = PostId(18)
    private val first = AttachmentId(33)
    private val second = AttachmentId(35)
    private val edit = EditPostQuery(fid, tid, pid)

    @Test
    fun forumUploadsKeepTargetsInQueryAndSendOneUnmodifiedFile(): Unit = runBlocking {
        val bytes = byteArrayOf(0, 1, 0xff.toByte(), 0x89.toByte(), 13, 10)
        val preview = "https://forum.example/bbs/source/plugin/yami_restful_api/v1/forum.php?mod=image&aid=35&size="
        for (target in listOf(ForumAttachmentUploadQuery(fid), ForumAttachmentUploadQuery(fid, tid),
            ForumAttachmentUploadQuery(fid, tid, pid))) {
            val image = target.threadId == null
            val filename = if (image) "forum-upload.png" else "測試.zip"
            val requestFile = UploadFile(filename, bytes)
            fixture { request ->
                assertEquals(HttpMethod.Post, request.method)
                assertEquals("/bbs/source/plugin/yami_restful_api/v1/misc.php", request.url.encodedPath)
                val query = buildList {
                    add("mod" to "swfupload")
                    add("action" to "swfupload")
                    add("operation" to "upload")
                    add("fid" to "2")
                    if (target.threadId != null) add("tid" to "12")
                    if (target.postId != null) add("pid" to "18")
                }
                request.url.parameters.assertFields(*query.toTypedArray())
                assertEquals("app", request.headers["Yamibo-Client"])
                assertEquals("android", request.headers["Yamibo-Platform"])
                assertTrue(request.headers[HttpHeaders.Cookie] == testAuthentication)
                val type = assertNotNull(request.body.contentType)
                assertEquals(ContentType.MultiPart.FormData, type.withoutParameters())
                val boundary = assertNotNull(type.parameter("boundary"))
                val parts = request.body.toByteArray().toString(Charsets.ISO_8859_1)
                    .split("--$boundary").filter { it.startsWith("\r\n") }.map { it.removeSuffix("\r\n") }
                assertEquals(2, parts.size)
                fun part(name: String) = parts.single {
                    Regex("""[; ]name="?$name"?(?:[;\r\n ]|$)""").containsMatchIn(it.substringBefore("\r\n\r\n"))
                }
                assertTrue(part("formhash").substringAfter("\r\n\r\n") == hash.value)
                val file = part("Filedata")
                val headers = file.substringBefore("\r\n\r\n").toByteArray(Charsets.ISO_8859_1).decodeToString()
                assertTrue(headers.contains("filename=\"$filename\""))
                assertTrue(headers.contains("Content-Type: application/octet-stream", ignoreCase = true))
                assertContentEquals(bytes, file.substringAfter("\r\n\r\n").toByteArray(Charsets.ISO_8859_1))
                val full = if (image) preview + "0x0" else ""
                val thumb = if (image) preview + "300x300" else ""
                respond("""{"success":true,"api_version":"1.0","data":{"aid":35,"filename":"$filename","filesize":94,
                    "is_image":$image,"unused":true,"preview_url":"$full","thumbnail_url":"$thumb"}}""",
                    HttpStatusCode.Created, jsonHeaders)
            }.use { api ->
                val result = api.misc.swfupload.post(target, ForumAttachmentUploadPayload(hash, requestFile)).successValue()
                assertEquals(second, result.aid)
                assertEquals(filename, result.filename)
                assertEquals(94L, result.fileSize)
                assertTrue(result.unused)
                assertEquals(image, result.isImage)
                assertEquals(if (image) api.forum.image.url(second, 0, 0) else "", result.previewUrl)
                assertEquals(if (image) api.forum.image.url(second) else "", result.thumbnailUrl)
            }
        }
    }

    @Test
    fun rejectedUploadExposesNativeQuotaFailureWithoutRetry(): Unit = runBlocking {
        var calls = 0
        fixture {
            calls++
            respond("""{"success":false,"api_version":"1.0","error":{"code":"upload_failed","message":"rejected",
                "details":{"native_code":11}}}""", HttpStatusCode.TooManyRequests, jsonHeaders)
        }.use { api ->
            val file = UploadFile("example.png", byteArrayOf(1))
            val result = api.misc.swfupload.post(ForumAttachmentUploadQuery(fid), ForumAttachmentUploadPayload(hash, file))
            val error = assertIs<YamiboResult.ApiFailure>(result)
            assertEquals(429, error.statusCode)
            assertEquals("upload_failed", error.code)
            assertEquals(11, error.details?.jsonObject?.get("native_code")?.jsonPrimitive?.int)
        }
        assertEquals(1, calls)
    }

    @Test
    fun composeRetainsExhaustedAndLargeBalancesWithoutInventingLegacyValues(): Unit = runBlocking {
        val legacy = Json.parseToJsonElement(saved("newthread-compose")).jsonObject
        val data = legacy.getValue("data").jsonObject
        val files = data.getValue("attachments").jsonObject
        val upload = "https://forum.example/bbs/source/plugin/yami_restful_api/v1/misc.php?mod=swfupload&action=swfupload&operation=upload&fid=2"
        val current = JsonObject(files + mapOf(
            "upload_supported" to JsonPrimitive(true), "upload_url" to JsonPrimitive(upload),
            "remaining_count" to JsonPrimitive(0), "remaining_bytes" to JsonPrimitive(4294967296L),
        ))
        for (attachments in listOf(files, current)) {
            val body = JsonObject(legacy + ("data" to JsonObject(data + ("attachments" to attachments))))
            fixture { respond(body.toString(), headers = jsonHeaders) }.use { api ->
                val response = api.forum.post.newthread.get(NewThreadQuery(fid)).successValue().attachments
                if (attachments == files) {
                    assertFalse(response.uploadSupported)
                    assertNull(response.uploadUrl)
                    assertNull(response.remainingCount)
                    assertNull(response.remainingBytes)
                } else {
                    assertTrue(response.uploadSupported)
                    assertEquals(upload, response.uploadUrl)
                    assertEquals(0, response.remainingCount)
                    assertEquals(4294967296L, response.remainingBytes)
                }
            }
        }
    }

    @Test
    fun filteredListsKeepUnusedAndUsedFilesSeparateAndLegacyAttributesUnknown(): Unit = runBlocking {
        fixture { request ->
            assertEquals(HttpMethod.Get, request.method)
            assertEquals("/bbs/source/plugin/yami_restful_api/v1/forum.php", request.url.encodedPath)
            if (request.url.parameters["action"] == "attachlist") {
                request.url.parameters.assertFields("mod" to "ajax", "action" to "attachlist")
                respond("""{"success":true,"api_version":"1.0","data":{"operation":"attachlist","attachments":[
                    {"aid":35,"filename":"example.txt","filesize":590,"is_image":false,"unused":true}],"total":1}}""",
                    headers = jsonHeaders)
            } else {
                request.url.parameters.assertFields("mod" to "ajax", "action" to "imagelist",
                    "fid" to "2", "pid" to "18", "posttime" to "0", "aids" to "33|35")
                respond("""{"success":true,"api_version":"1.0","data":{"operation":"imagelist","attachments":[
                    {"aid":33,"filename":"yami_restful_api_unused_owned.png","filesize":98,"is_image":true,
                    "unused":true,"description":"","price":0,"readperm":0}],"total":1,"used_attachments":[
                    {"aid":35,"filename":"test.png","filesize":100,"is_image":true,"unused":false,
                    "description":"Caption","price":4,"readperm":20}]}}""", headers = jsonHeaders)
            }
        }.use { api ->
            val ajax = api.forum.ajax
            val legacy = ajax.attachlist.get().successValue()
            assertNull(legacy.usedAttachments)
            val oldFile = legacy.attachments.single()
            assertNull(oldFile.description)
            assertNull(oldFile.price)
            assertNull(oldFile.readPermission)
            val images = ajax.imagelist.get(ForumAttachmentListQuery(fid, pid, 0, listOf(first, second))).successValue()
            assertEquals(1, images.total)
            val available = images.attachments.single()
            assertEquals(first, available.aid)
            assertEquals(true, available.unused)
            assertEquals("", available.description)
            assertEquals(0, available.readPermission)
            val bound = assertNotNull(images.usedAttachments).single()
            assertEquals(second, bound.aid)
            assertEquals(false, bound.unused)
            assertEquals(4, bound.price)
            assertEquals(20, bound.readPermission)
            assertNull(bound.canDelete)
        }
    }

    @Test
    fun standaloneDeletionUsesExplicitTargetsAndReturnsOnlyTheActualCount(): Unit = runBlocking {
        fixture { request ->
            assertEquals(HttpMethod.Post, request.method)
            request.url.parameters.assertFields("mod" to "ajax", "action" to "deleteattach", "fid" to "2", "pid" to "18")
            request.formFields().assertFields("formhash" to hash.value, "aids[]" to "33", "aids[]" to "35")
            respond("""{"success":true,"api_version":"1.0","data":{"operation":"deleteattach","deleted":1}}""",
                headers = jsonHeaders)
        }.use { api ->
            val payload = ForumAttachmentDeletePayload(hash, listOf(first, second))
            val result = api.forum.ajax.deleteattach.post(ForumAttachmentDeleteQuery(fid, pid), payload).successValue()
            assertEquals(1, result.deleted)
        }
    }

    @Test
    fun changingTheSelectionCannotRetargetAPreviouslyConfirmedRemoval(): Unit = runBlocking {
        val selected = mutableListOf(first)
        val delete = ForumAttachmentDeletePayload(hash, selected)
        val patch = EditPostPayload(hash, "example", removeAids = selected)
        selected[0] = second
        fixture { request ->
            val body = request.formFields()
            if (request.url.parameters["action"] == "edit") {
                assertEquals(listOf("33"), body.getAll("remove_aids[]"))
                respond("""{"success":true,"api_version":"1.0","data":{"operation":"post_edit",
                    "message_code":"post_edit_succeed","message":"ok","identifiers":{"fid":2,"tid":12,"pid":18}}}""",
                    headers = jsonHeaders)
            } else {
                assertEquals(listOf("33"), body.getAll("aids[]"))
                selected.clear() // The UI has already dismissed its selection before the result arrives.
                respond("""{"success":true,"api_version":"1.0","data":{"operation":"deleteattach","deleted":1}}""",
                    headers = jsonHeaders)
            }
        }.use { api ->
            api.forum.ajax.deleteattach.post(ForumAttachmentDeleteQuery(fid, pid), delete).successValue()
            api.forum.post.edit.post(edit, patch).successValue()
        }
    }

    @Test
    fun standaloneDeletionRejectsImpossibleCountsWithoutRepeatingPartialWork(): Unit = runBlocking {
        val payload = ForumAttachmentDeletePayload(hash, listOf(first, second))
        for ((op, count) in listOf("deleteattach" to -1, "deleteattach" to 3, "attachlist" to 1)) {
            var calls = 0
            fixture {
                calls++
                respond("""{"success":true,"api_version":"1.0","data":{"operation":"$op","deleted":$count}}""",
                    headers = jsonHeaders)
            }.use { api ->
                assertIs<YamiboResult.Failure>(api.forum.ajax.deleteattach.post(ForumAttachmentDeleteQuery(fid, pid), payload))
            }
            assertEquals(1, calls)
        }
    }

    @Test
    fun postsAndRepliesBindInlineAndTailFilesWithoutAddingEditFields(): Unit = runBlocking {
        val message = "[attachimg]33[/attachimg] & text"
        val changes = PostAttachmentChanges(
            attachIds = listOf(second, AttachmentId(36)),
            metadata = listOf(AttachmentMetadata(first, readPermission = 20), AttachmentMetadata(second, "檔案 & +", 4)),
        )
        fixture { request ->
            assertEquals(HttpMethod.Post, request.method)
            val fields = arrayOf("formhash" to hash.value, "message" to message, "usesig" to "0",
                "attach_ids[]" to "35", "attach_ids[]" to "36", "attach_meta[33][readperm]" to "20",
                "attach_meta[35][description]" to "檔案 & +", "attach_meta[35][price]" to "4")
            val action = request.url.parameters["action"]
            if (action == "newthread") {
                request.url.parameters.assertFields("mod" to "post", "action" to "newthread", "fid" to "2", "special" to "0")
                request.formFields().assertFields(*fields, "subject" to "主題")
            } else {
                request.url.parameters.assertFields("mod" to "post", "action" to "reply", "fid" to "2", "tid" to "12")
                request.formFields().assertFields(*fields)
            }
            respond("""{"success":true,"api_version":"1.0","data":{"operation":"post_$action","message_code":"post_${action}_succeed",
                "fid":2,"tid":12,"pid":18,"moderated":false,"url":"forum.php?mod=viewthread&tid=12"}}""", headers = jsonHeaders)
        }.use { api ->
            val post = api.forum.post
            post.newthread.post(NewThreadQuery(fid), NewThreadPayload(hash, "主題", message, attachments = changes)).successValue()
            post.reply.post(ReplyQuery(fid, tid), ReplyPayload(hash, message, attachments = changes)).successValue()
        }
    }

    @Test
    fun editCanPatchOneAttributeOrExplicitlyClearAndRemoveSeparateFiles(): Unit = runBlocking {
        var attempts = 0
        fixture { request ->
            request.url.parameters.assertFields("mod" to "post", "action" to "edit", "fid" to "2", "tid" to "12", "pid" to "18")
            val fixed = arrayOf("formhash" to hash.value, "editsubmit" to "true", "message" to "正文")
            if (++attempts == 1) {
                request.formFields().assertFields(*fixed, "attach_meta[33][description]" to "New caption")
            } else {
                request.formFields().assertFields(*fixed, "attach_ids[]" to "35", "attach_meta[33][description]" to "",
                    "attach_meta[33][price]" to "0", "attach_meta[33][readperm]" to "0",
                    "remove_aids[]" to "36", "remove_aids[]" to "37")
            }
            respond("""{"success":true,"api_version":"1.0","data":{"operation":"post_edit","message_code":"post_edit_succeed",
                "message":"ok","identifiers":{"fid":2,"tid":12,"pid":18}}}""", headers = jsonHeaders)
        }.use { api ->
            val change = PostAttachmentChanges(metadata = listOf(AttachmentMetadata(first, "New caption")))
            api.forum.post.edit.post(edit, EditPostPayload(hash, "正文", attachments = change)).successValue()
            val clear = PostAttachmentChanges(listOf(second), listOf(AttachmentMetadata(first, "", 0, 0)))
            api.forum.post.edit.post(edit, EditPostPayload(hash, "正文", attachments = clear,
                removeAids = listOf(AttachmentId(36), AttachmentId(37)))).successValue()
        }
        assertEquals(2, attempts)
    }

    @Test
    fun attachmentConflictAfterTextEditRequiresReloadAndDoesNotReplay(): Unit = runBlocking {
        var attempts = 0
        fixture { request ->
            attempts++
            request.formFields().assertFields("formhash" to hash.value, "editsubmit" to "true", "message" to "正文",
                "attach_ids[]" to "35")
            respond("""{"success":false,"api_version":"1.0","error":{"code":"attachment_changed",
                "message":"Post edited, reload before changing attachments"}}""", HttpStatusCode.Conflict, jsonHeaders)
        }.use { api ->
            val change = PostAttachmentChanges(attachIds = listOf(second))
            val result = api.forum.post.edit.post(edit, EditPostPayload(hash, "正文", attachments = change))
            val failure = assertIs<YamiboResult.ApiFailure>(result)
            assertEquals(409, failure.statusCode)
            assertEquals("attachment_changed", failure.code)
        }
        assertEquals(1, attempts)
    }

    @Test
    fun invalidTargetsAndConflictingEditsFailBeforeSending() {
        val many = List(101) { AttachmentId(it + 1) }
        val patch = AttachmentMetadata(first, price = 0)
        val changes = PostAttachmentChanges(listOf(second), listOf(patch))
        assertFailsWith<IllegalArgumentException> { ForumAttachmentUploadQuery(fid, postId = pid) }
        assertFailsWith<IllegalArgumentException> { ForumAttachmentListQuery(aids = emptyList()) }
        assertFailsWith<IllegalArgumentException> { ForumAttachmentDeletePayload(hash, many) }
        assertFailsWith<IllegalArgumentException> { ForumAttachmentDeletePayload(hash, listOf(AttachmentId(0))) }
        assertFailsWith<IllegalArgumentException> { PostAttachmentChanges(metadata = listOf(patch, patch)) }
        assertFailsWith<IllegalArgumentException> { AttachmentMetadata(first, readPermission = 256) }
        assertFailsWith<IllegalArgumentException> { EditPostPayload(hash, "正文", removeAids = emptyList()) }
        assertFailsWith<IllegalArgumentException> { EditPostPayload(hash, "正文", removeAids = many) }
        for (overlap in listOf(first, second)) {
            assertFailsWith<IllegalArgumentException> {
                EditPostPayload(hash, "正文", attachments = changes, removeAids = listOf(overlap))
            }
        }
    }
}
