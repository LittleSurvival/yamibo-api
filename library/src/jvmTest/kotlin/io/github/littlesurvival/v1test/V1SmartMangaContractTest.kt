package io.github.littlesurvival.v1test

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.PostId
import io.github.littlesurvival.dto.value.ThreadId
import io.github.littlesurvival.fetch.FetchFactory
import io.github.littlesurvival.rest.ForumApi
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.forum.viewthread.ComicOrder
import io.github.littlesurvival.rest.forum.viewthread.comiccatalog.ComicCatalogResponse
import io.github.littlesurvival.rest.forum.viewthread.comicpages.ComicPagesResponse
import io.github.littlesurvival.waf.ClientCookieStore
import io.github.littlesurvival.waf.WafRecoveryConfig
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.encodedPath
import io.ktor.http.headersOf
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class V1SmartMangaContractTest {
    @Test
    fun catalogPreservesServerNumberingAndOptionalChapterNumbers(): Unit = runBlocking {
        // Same fields as the plugin's saved comiccatalog success response, with two final-page entries.
        val body = """
            {
                "success": true, "api_version": "1.0", "data": {
                    "seed_tid": 154, "fid": 2, "title": "Example Comic",
                    "source": "board_scan", "scan_truncated": false, "order": "desc",
                    "chapters": [
                        {"tid": 155, "title": "Example Comic 番外", "chapter_number": null, "part": 0, "number": 2},
                        {"tid": 154, "title": "Example Comic 第1話", "chapter_number": 1, "part": 0, "number": 1}
                    ],
                    "pagination": {"page": 2, "page_size": 20, "total_items": 22, "total_pages": 2}
                }
            }
        """.trimIndent()
        withComicResponse("comiccatalog", page = 2, order = "desc", body = body) { forum ->
            val result = assertIs<YamiboResult.Success<ComicCatalogResponse>>(
                forum.viewthread.comiccatalog.get(ThreadId(154), page = 2, order = ComicOrder.Desc),
            ).value
            assertEquals(ThreadId(154), result.seedTid)
            assertEquals(ForumId(2), result.fid)
            assertEquals("board_scan", result.source)
            assertEquals(false, result.scanTruncated)
            assertEquals(ComicOrder.Desc, result.order)
            assertEquals(listOf(2, 1), result.chapters.map { it.number })
            assertNull(result.chapters.first().chapterNumber)
            assertEquals(1, result.chapters.last().chapterNumber)
            assertEquals(22, result.pagination.totalItems)
            assertEquals(2, result.pagination.totalPages)
            assertEquals(20, result.pagination.pageSize)
        }
    }

    @Test
    fun imagesKeepRepeatedUrlsAndOccurrencesInWireOrder(): Unit = runBlocking {
        val imageUrl = "https://comic.example/source%2Bname.png?aid=17&nothumb=1#full"
        for ((order, wireValue, numbers) in listOf(
            Triple(ComicOrder.Asc, "asc", listOf(1, 2)),
            Triple(ComicOrder.Desc, "desc", listOf(2, 1)),
        )) {
            val images = numbers.joinToString(",") { number ->
                """{"pid": 3212, "url": "$imageUrl", "occurrence": ${number - 1}, "number": $number}"""
            }
            val body = """
                {
                    "success": true, "api_version": "1.0", "data": {
                        "tid": 154, "fid": 2, "title": "Example Comic 第1話", "order": "$wireValue",
                        "images": [$images],
                        "pagination": {"page": 1, "page_size": 50, "total_items": 2, "total_pages": 1}
                    }
                }
            """.trimIndent()
            withComicResponse("comicpages", page = 1, order = wireValue, body = body) { forum ->
                val pages = forum.viewthread.comicpages
                val response = if (order == ComicOrder.Asc) pages.get(ThreadId(154))
                    else pages.get(ThreadId(154), order = order)
                val result = assertIs<YamiboResult.Success<ComicPagesResponse>>(response).value
                assertEquals(ThreadId(154), result.tid)
                assertEquals(order, result.order)
                assertEquals(listOf(PostId(3212), PostId(3212)), result.images.map { it.pid })
                assertEquals(listOf(imageUrl, imageUrl), result.images.map { it.url })
                assertEquals(numbers.map { it - 1 }, result.images.map { it.occurrence })
                assertEquals(numbers, result.images.map { it.number })
                assertEquals(1, result.pagination.page)
            }
        }
    }

    private suspend fun withComicResponse(
        action: String,
        page: Int,
        order: String,
        body: String,
        use: suspend (ForumApi) -> Unit,
    ) {
        val client = HttpClient(MockEngine { request ->
            assertRequest(request, action, page, order)
            respond(body, headers = headersOf(HttpHeaders.ContentType, "application/json"))
        }) {
            install(HttpTimeout)
            followRedirects = false
        }
        val fetcher = FetchFactory(
            FetchFactory.Device.DESKTOP, 2_000L, ClientCookieStore(), null,
            WafRecoveryConfig(enabled = false), client, client,
        )
        try {
            use(ForumApi(RestTransport(fetcher, "https://forum.example/bbs/source/plugin/yami_restful_api/v1")))
        } finally {
            fetcher.close()
        }
    }

    private fun assertRequest(request: HttpRequestData, action: String, page: Int, order: String) {
        assertEquals(HttpMethod.Get, request.method)
        assertEquals("/bbs/source/plugin/yami_restful_api/v1/forum.php", request.url.encodedPath)
        assertEquals(
            mapOf("mod" to "viewthread", "action" to action, "tid" to "154", "page" to page.toString(), "order" to order),
            request.url.parameters.entries().associate { (key, values) -> key to values.single() },
        )
    }
}
