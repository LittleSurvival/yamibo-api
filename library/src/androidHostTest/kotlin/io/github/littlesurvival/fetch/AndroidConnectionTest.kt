package io.github.littlesurvival.fetch

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import io.ktor.client.plugins.timeout
import io.ktor.client.request.forms.FormDataContent
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.Parameters
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.InetSocketAddress
import java.util.concurrent.CopyOnWriteArrayList
import java.util.zip.GZIPOutputStream
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrl

class AndroidConnectionTest {
    @Test
    fun reusesConnectionAcrossIdlePageTurnWithoutRetainingCookies() = runBlocking {
        val requests = CopyOnWriteArrayList<Pair<Int, String?>>()
        val body = ByteArrayOutputStream().apply {
            GZIPOutputStream(this).use { it.write("page".toByteArray()) }
        }.toByteArray()
        withServer({ exchange ->
            requests += exchange.remoteAddress.port to exchange.requestHeaders.getFirst("Cookie")
            exchange.responseHeaders.add("Set-Cookie", "session=untrusted; Path=/")
            exchange.responseHeaders.add("Content-Encoding", "gzip")
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }) { url ->
            val client = createPlatformHttpClientNoRedirect()
            try {
                assertEquals("page", client.get(url) { header(HttpHeaders.Cookie, "session=first") }.bodyAsText())
                delay(9_000) // Wall time matters for the idle socket pool.
                assertEquals("page", client.get(url) { timeout { socketTimeoutMillis = 5_000 } }.bodyAsText())
                val port = requests.first().first
                assertEquals(listOf(port to "session=first", port to null), requests.toList())
            } finally {
                client.close()
            }
        }
    }

    @Test
    fun returnsRedirectsAndRetryableErrorsWithoutReplayingRequests() = runBlocking {
        val requests = CopyOnWriteArrayList<String>()
        val bodies = CopyOnWriteArrayList<Pair<String, ByteArray>>()
        withServer({ exchange ->
            requests += exchange.requestMethod + exchange.requestURI.path
            if (exchange.requestMethod == "POST") {
                bodies += exchange.requestHeaders.getFirst(HttpHeaders.ContentType) to
                    exchange.requestBody.use { it.readBytes() }
            }
            val status = exchange.requestURI.path.drop(1).toInt()
            exchange.responseHeaders.add("Location", "/200")
            exchange.responseHeaders.add("Retry-After", "0")
            exchange.sendResponseHeaders(status, -1)
            exchange.close()
        }) { url ->
            val client = createPlatformHttpClientNoRedirect()
            try {
                for (status in listOf(302, 408, 503)) {
                    assertEquals(status, client.get(url + status).status.value)
                    val response = client.post(url + status) {
                        setBody(FormDataContent(Parameters.build { append("key", "write") }))
                    }
                    assertEquals(status, response.status.value)
                }
                val image = byteArrayOf(0x89.toByte(), 0, 13, 10, 0xff.toByte())
                val upload = client.post(url + "503") {
                    setBody(MultiPartFormDataContent(formData {
                        append("Filedata", image, Headers.build {
                            append(HttpHeaders.ContentType, ContentType.Application.OctetStream.toString())
                            append(HttpHeaders.ContentDisposition, "filename=\"cover.png\"")
                        })
                    }))
                }
                assertEquals(503, upload.status.value)
                assertEquals(
                    listOf("GET/302", "POST/302", "GET/408", "POST/408", "GET/503", "POST/503", "POST/503"),
                    requests,
                )
                assertEquals(List(3) { "key=write" }, bodies.take(3).map { it.second.decodeToString() })
                val (type, body) = bodies.last()
                val contentType = ContentType.parse(type)
                assertEquals(ContentType.MultiPart.FormData, contentType.withoutParameters())
                val boundary = requireNotNull(contentType.parameter("boundary"))
                val part = body.toString(Charsets.ISO_8859_1)
                val headers = part.substringBefore("\r\n\r\n")
                assertContains(headers, Regex("""name="?Filedata"?"""))
                assertContains(headers, "filename=\"cover.png\"")
                assertContains(headers, "Content-Type: application/octet-stream")
                val bytes = part.substringAfter("\r\n\r\n").removeSuffix("\r\n--$boundary--\r\n")
                assertContentEquals(image, bytes.toByteArray(Charsets.ISO_8859_1))
            } finally {
                client.close()
            }
        }
    }

    @Test
    fun probeFollowsOnlySameOriginRedirects() = runBlocking {
        val paths = CopyOnWriteArrayList<String>()
        withServer({ exchange ->
            paths += exchange.requestURI.path
            val location = when (exchange.requestURI.path) {
                "/same" -> "/ok"
                "/other" -> "http://localhost:" + exchange.localAddress.port + "/external"
                else -> null
            }
            if (location != null) exchange.responseHeaders.add("Location", location)
            exchange.sendResponseHeaders(if (location == null) 200 else 302, -1)
            exchange.close()
        }) { url ->
            val client = createAndroidHttpClient(probeOrigin = url.toHttpUrl())
            try {
                assertEquals(200, client.get(url + "same").status.value)
                assertFailsWith<IOException> {
                    client.get(url + "other") { header(HttpHeaders.Cookie, "session=first") }
                }
                assertEquals(listOf("/same", "/ok", "/other"), paths)
            } finally {
                client.close()
            }
        }
    }

    private suspend fun withServer(handler: (HttpExchange) -> Unit, test: suspend (String) -> Unit) {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/", handler)
        server.start()
        try {
            test("http://127.0.0.1:" + server.address.port + "/")
        } finally {
            server.stop(0)
        }
    }
}
