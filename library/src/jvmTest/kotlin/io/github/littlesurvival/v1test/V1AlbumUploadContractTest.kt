package io.github.littlesurvival.v1test

import com.sun.net.httpserver.HttpServer
import io.github.littlesurvival.YamiboClient
import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.value.FormHash
import io.github.littlesurvival.rest.home.spacecp.swfupload.AlbumCategoryId
import io.github.littlesurvival.rest.home.spacecp.swfupload.AlbumId
import io.github.littlesurvival.rest.home.spacecp.swfupload.AlbumPictureId
import io.github.littlesurvival.rest.home.spacecp.swfupload.AlbumUploadConfigResponse
import io.github.littlesurvival.rest.home.spacecp.swfupload.AlbumUploadFile
import io.github.littlesurvival.rest.home.spacecp.swfupload.AlbumUploadRequest
import io.github.littlesurvival.rest.home.spacecp.swfupload.AlbumUploadResponse
import io.ktor.http.parseQueryString
import kotlinx.coroutines.runBlocking
import java.net.InetSocketAddress
import java.net.URI
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class V1AlbumUploadContractTest {
    @Test
    fun readsNativeLimitsAndUploadsOneBinaryFileWithExplicitFormHash(): Unit = runBlocking {
        val received = LinkedBlockingQueue<Request>()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val imageUrl = "https://forum.example/data/attachment/album/cover.png?download=1&album=1"
        server.createContext("/") { exchange ->
            val request = Request(
                exchange.requestMethod,
                exchange.requestURI,
                exchange.requestHeaders.getFirst("Cookie"),
                exchange.requestHeaders.getFirst("Content-Type"),
                exchange.requestBody.use { it.readBytes() },
                exchange.requestHeaders.getFirst("Yamibo-Client"),
                exchange.requestHeaders.getFirst("Yamibo-Platform"),
            )
            received.add(request)
            // The configuration and result envelopes match the plugin's saved swfupload responses.
            val body = if (request.method == "GET") """
                {"success":true,"api_version":"1.0","data":{
                    "ac":"swfupload","viewer":{"uid":2,"username":"fixture","groupid":12,"is_logged_in":true,"is_admin":false},
                    "data":{"enabled":true,"image_extensions":"*.jpg;*.jpeg;*.gif;*.png","max_image_size":2048,
                            "upload_field":"Filedata","albums":[{"albumid":1,"albumname":"Fixture","friend":0,"picnum":2}]}
                }}
            """ else """
                {"success":true,"api_version":"1.0","data":{
                    "operation":"swfupload","picid":9,"albumid":1,"url":"$imageUrl","filename":"封面.png","size":6
                }}
            """
            val bytes = body.encodeToByteArray()
            exchange.responseHeaders.add("Content-Type", "application/json; charset=utf-8")
            exchange.sendResponseHeaders(if (request.method == "GET") 200 else 201, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
            exchange.close()
        }
        server.start()
        val client = client(server)
        try {
            client.setCookie("auth=synthetic")
            val album = client.home.spacecp.swfupload
            val config = assertIs<YamiboResult.Success<AlbumUploadConfigResponse>>(album.get()).value
            assertEquals("Filedata", config.data.uploadField)
            assertEquals(2048L, config.data.maxImageSize)
            assertEquals(AlbumId(1), config.data.albums.single().albumId)
            val get = assertNotNull(received.poll(5, TimeUnit.SECONDS))
            assertRequest(get, "GET")
            assertTrue(get.body.isEmpty())

            val image = byteArrayOf(0, 1, 2, 3, 0x89.toByte(), 0xff.toByte())
            val result = assertIs<YamiboResult.Success<AlbumUploadResponse>>(album.post(AlbumUploadRequest(
                formHash = FormHash("test-formhash"),
                file = AlbumUploadFile("封面.png", image),
                albumId = AlbumId(1),
                title = "封面 & 附錄",
                categoryId = AlbumCategoryId(3),
            ))).value
            assertEquals(AlbumPictureId(9), result.pictureId)
            assertEquals(AlbumId(1), result.albumId)
            assertEquals(imageUrl, result.url)
            assertEquals("封面.png", result.filename)
            assertEquals(6L, result.size)

            val post = assertNotNull(received.poll(5, TimeUnit.SECONDS))
            assertRequest(post, "POST")
            val contentType = assertNotNull(post.contentType)
            assertTrue(contentType.startsWith("multipart/form-data; boundary="), contentType)
            val boundary = contentType.substringAfter("boundary=").trim('"')
            val parts = post.body.toString(Charsets.ISO_8859_1).split("--$boundary")
                .filter { it.startsWith("\r\n") }.map { it.removePrefix("\r\n").removeSuffix("\r\n") }
            val partsByName = parts.associateBy {
                Regex("""(?:^|[; ])name="?([^";\r\n ]+)""").find(it)?.groupValues?.get(1)
            }
            assertEquals(setOf("formhash", "Filedata", "albumid", "title", "catid"), partsByName.keys)
            fun content(name: String) = requireNotNull(partsByName[name]).substringAfter("\r\n\r\n")
                .toByteArray(Charsets.ISO_8859_1)
            assertEquals("test-formhash", content("formhash").decodeToString())
            assertEquals("封面 & 附錄", content("title").decodeToString())
            assertEquals("1", content("albumid").decodeToString())
            assertEquals("3", content("catid").decodeToString())
            assertContentEquals(image, content("Filedata"))
            val uploadHeaders = requireNotNull(partsByName["Filedata"]).substringBefore("\r\n\r\n")
                .toByteArray(Charsets.ISO_8859_1).decodeToString()
            assertTrue(uploadHeaders.contains("filename=\"封面.png\""), uploadHeaders)
        } finally {
            client.close()
            server.stop(0)
        }
    }

    @Test
    fun multipartPostDoesNotFollowRedirectOrRepeatTheUpload(): Unit = runBlocking {
        val attempts = AtomicInteger()
        val redirected = AtomicInteger()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { exchange ->
            if (exchange.requestURI.path == "/unexpected") {
                redirected.incrementAndGet()
                exchange.sendResponseHeaders(200, -1)
            } else {
                attempts.incrementAndGet()
                exchange.requestBody.use { it.readBytes() }
                exchange.responseHeaders.add("Location", "/unexpected")
                exchange.sendResponseHeaders(307, -1)
            }
            exchange.close()
        }
        server.start()
        val client = client(server)
        try {
            val request = AlbumUploadRequest(FormHash("test"), AlbumUploadFile("tiny.png", byteArrayOf(1)))
            assertIs<YamiboResult.Failure>(client.home.spacecp.swfupload.post(request))
            assertEquals(1, attempts.get())
            assertEquals(0, redirected.get())
        } finally {
            client.close()
            server.stop(0)
        }
    }

    @Test
    fun rejectsFilenamesThatCouldAlterMultipartHeaders(): Unit {
        val image = byteArrayOf(1)
        listOf("nested/a.png", "nested\\a.png", "bad\".png", "x\r\nInjected: y.png", "n\u0000.png", ".", "..", "")
            .forEach { filename -> assertFailsWith<IllegalArgumentException> { AlbumUploadFile(filename, image) } }
        assertFailsWith<IllegalArgumentException> { AlbumUploadFile("empty.png", byteArrayOf()) }
    }

    private fun client(server: HttpServer) = YamiboClient(
        apiBaseUrl = "http://127.0.0.1:${server.address.port}/bbs/source/plugin/yami_restful_api/v1/",
        timeoutMillis = 5_000L,
        appPlatform = YamiboClient.AppPlatform.IOS,
    )

    private fun assertRequest(request: Request, method: String) {
        assertEquals(method, request.method)
        assertEquals("auth=synthetic", request.cookie)
        assertEquals("app", request.client)
        assertEquals("ios", request.platform)
        assertEquals("/bbs/source/plugin/yami_restful_api/v1/home.php", request.uri.path)
        val query = parseQueryString(request.uri.rawQuery)
        assertEquals(
            mapOf("mod" to listOf("spacecp"), "ac" to listOf("swfupload")),
            query.entries().associate { it.key to it.value },
        )
    }

    private data class Request(
        val method: String,
        val uri: URI,
        val cookie: String?,
        val contentType: String?,
        val body: ByteArray,
        val client: String?,
        val platform: String?,
    )
}
