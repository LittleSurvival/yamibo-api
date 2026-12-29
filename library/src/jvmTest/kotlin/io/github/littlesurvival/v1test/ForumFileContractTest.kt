package io.github.littlesurvival.v1test

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.payload.PostPasswordPayload
import io.github.littlesurvival.dto.query.ForumAttachmentQuery
import io.github.littlesurvival.dto.query.ForumImageQuery
import io.github.littlesurvival.dto.query.PostPasswordQuery
import io.github.littlesurvival.dto.value.AttachmentId
import io.github.littlesurvival.dto.value.PostId
import io.github.littlesurvival.dto.value.ThreadId
import io.ktor.client.engine.mock.respond
import io.ktor.http.*
import kotlinx.coroutines.runBlocking
import kotlin.test.*

/** Files are authorized at read time, independently of the thread or thumbnail metadata. */
class ForumFileContractTest {
    private val aid = AttachmentId(43)
    private val floor = PostId(8)
    private val bytes = byteArrayOf(0, 1, 3, 127, -128, -1)
    private val query = ForumAttachmentQuery(aid, bytes.size, floor, noThumb = true, noUpdate = true)

    private fun fileHeaders(
        type: String = "application/octet-stream",
        length: Int? = bytes.size,
        range: String? = null,
        disposition: String? = "attachment",
    ) = Headers.build {
        append(HttpHeaders.ContentType, type)
        disposition?.let { append(HttpHeaders.ContentDisposition, it) }
        length?.let { append(HttpHeaders.ContentLength, it.toString()) }
        range?.let { append(HttpHeaders.ContentRange, it) }
    }

    @Test
    fun onlyTheRequestedFloorGrantAccompaniesFilesAndItNeverAppearsInTheUrl(): Unit = runBlocking {
        var calls = 0
        val grant = "site_postpw_8=${testHash().value.replace("-", "")}"
        val image = ForumImageQuery(aid, 1024, floor, width = 0, height = 0, noCache = true)
        fixture { request ->
            if (request.method == HttpMethod.Post) {
                return@fixture respond("""{"success":true,"api_version":"1.0","data":{
                    "operation":"postpw","tid":3,"pid":8,"unlocked":true}}""",
                    headers = headersOf(HttpHeaders.SetCookie, "$grant; Path=/bbs/; Secure"))
            }
            assertEquals(HttpMethod.Get, request.method)
            assertEquals("app", request.headers["Yamibo-Client"])
            assertEquals("android", request.headers["Yamibo-Platform"])
            val isImage = request.url.parameters["mod"] == "image"
            if (isImage) {
                request.url.parameters.assertFields("mod" to "image", "aid" to "43", "size" to "0x0", "nocache" to "1")
            } else {
                request.url.parameters.assertFields("mod" to "attachment", "aid" to "43", "nothumb" to "1", "noupdate" to "1")
            }
            val allowed = ++calls in 2..3
            assertTrue((grant in request.headers[HttpHeaders.Cookie].orEmpty()) == allowed)
            if (!allowed) {
                respond("""{"success":false,"api_version":"1.0","error":{
                    "code":"attachment_content_hidden","message":"hidden"}}""", HttpStatusCode.Forbidden, jsonHeaders)
            } else if (isImage) {
                respond(bytes, headers = fileHeaders("image/png", disposition = "inline"))
            } else {
                respond(bytes, headers = fileHeaders())
            }
        }.use { api ->
            val files = api.forum.attachment
            assertIs<YamiboResult.ApiFailure>(files.get(query))
            api.forum.ajax.postpw.post(PostPasswordQuery(ThreadId(3), floor),
                PostPasswordPayload(testHash(), testHash().value)).successValue()
            val result = files.get(query).successValue()
            assertContentEquals(bytes, result.bytes)
            assertEquals(bytes.size.toLong(), result.totalSize)
            assertNull(result.range)
            assertEquals("image/png", api.forum.image.get(image).successValue().contentType)
            assertIs<YamiboResult.ApiFailure>(files.get(query.copy(postId = PostId(9))))
            assertIs<YamiboResult.ApiFailure>(api.forum.image.get(image.copy(postId = null)))
            api.cookies.clearAuthenticationCookies()
            val denial = assertIs<YamiboResult.ApiFailure>(files.get(query))
            assertEquals(403, denial.statusCode)
            assertEquals("attachment_content_hidden", denial.code)
        }
        assertEquals(6, calls)
    }

    @Test
    fun byteRangeMatchesTheRequestAndClipsOnlyAtTheFileEnd(): Unit = runBlocking {
        val part = query.copy(range = 4L..9L)
        var calls = 0
        fixture { request ->
            assertEquals("identity", request.headers[HttpHeaders.AcceptEncoding])
            assertEquals("bytes=4-9", request.headers[HttpHeaders.Range])
            val data = bytes.copyOfRange(4, 6)
            when (++calls) {
                1 -> respond(data, HttpStatusCode.PartialContent, fileHeaders(length = 2, range = "bytes 4-5/6"))
                2 -> respond(data, HttpStatusCode.PartialContent, fileHeaders(length = 2, range = "bytes 2-3/6"))
                3 -> respond(data, HttpStatusCode.PartialContent, fileHeaders(length = 2, range = "bytes 4-5/7"))
                4 -> respond(bytes, headers = fileHeaders())
                5 -> respond("""{"success":false,"api_version":"1.0","error":{
                    "code":"range_not_satisfiable","message":"invalid"}}""", HttpStatusCode.RequestedRangeNotSatisfiable, jsonHeaders)
                else -> fail("An invalid range must not be retried as a full file")
            }
        }.use { api ->
            val files = api.forum.attachment
            val slice = files.get(part).successValue()
            assertEquals(4L..5L, slice.range)
            assertEquals(6L, slice.totalSize)
            assertContentEquals(bytes.copyOfRange(4, 6), slice.bytes)
            repeat(3) { assertIs<YamiboResult.Failure>(files.get(part)) }
            assertEquals(416, assertIs<YamiboResult.ApiFailure>(files.get(part)).statusCode)
        }
        assertEquals(5, calls)
        assertFailsWith<IllegalArgumentException> { query.copy(range = -1L..0L) }
        assertFailsWith<IllegalArgumentException> { query.copy(range = 9L..1L) }
        assertFailsWith<IllegalArgumentException> { query.copy(range = 0L..Long.MAX_VALUE) }
    }

    @Test
    fun fileErrorsHaveTheirOwnBudgetAndUnexpectedContentEncodingIsRejected(): Unit = runBlocking {
        val rejection = """{"success":false,"api_version":"1.0","error":{"code":"unavailable","message":"denied"}}"""
        var calls = 0
        fixture {
            when (++calls) {
                1 -> respond(rejection, HttpStatusCode.Forbidden, jsonHeaders)
                2 -> respond(rejection + " ".repeat(256 * 1024), HttpStatusCode.Forbidden, jsonHeaders)
                3 -> respond(bytes, headers = Headers.build {
                    appendAll(fileHeaders())
                    append(HttpHeaders.ContentEncoding, "gzip")
                })
                else -> fail("No fallback to an unbounded request")
            }
        }.use { api ->
            val files = api.forum.attachment
            val single = query.copy(maxBytes = 1, range = 0L..0L)
            assertEquals(403, assertIs<YamiboResult.ApiFailure>(files.get(single)).statusCode)
            assertIs<YamiboResult.Failure>(files.get(single))
            assertIs<YamiboResult.Failure>(files.get(query))
        }
    }

    @Test
    fun malformedAndOversizedResponsesNeverBecomeUsableDownloads(): Unit = runBlocking {
        for (headers in listOf(
            fileHeaders(length = null), fileHeaders(length = 5), fileHeaders(length = 7),
            fileHeaders(disposition = null), fileHeaders("text/html"), fileHeaders("image/svg+xml"),
        )) {
            fixture { respond(bytes, headers = headers) }.use { api ->
                assertIs<YamiboResult.Failure>(api.forum.attachment.get(query))
            }
        }
        fixture { respond(bytes, headers = fileHeaders()) }.use { api ->
            assertIs<YamiboResult.Failure>(api.forum.attachment.get(query.copy(maxBytes = 2)))
            assertIs<YamiboResult.Failure>(api.forum.image.get(ForumImageQuery(aid, 10)))
        }
        assertFailsWith<IllegalArgumentException> { query.copy(maxBytes = 0) }
        assertFailsWith<IllegalArgumentException> { ForumImageQuery(aid, 1, PostId(0)) }
    }
}
