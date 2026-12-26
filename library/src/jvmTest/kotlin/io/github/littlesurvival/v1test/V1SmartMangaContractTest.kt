package io.github.littlesurvival.v1test

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.page.ComicCatalogPage
import io.github.littlesurvival.dto.page.ComicPagesPage
import io.github.littlesurvival.dto.query.ReaderQuery
import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.PostId
import io.github.littlesurvival.dto.value.ThreadId
import io.github.littlesurvival.fetch.FetchFactory
import io.github.littlesurvival.rest.ForumApi
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.waf.ClientCookieStore
import io.github.littlesurvival.waf.WafRecoveryConfig
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.Url
import io.ktor.http.encodedPath
import io.ktor.http.headersOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlinx.coroutines.runBlocking

class V1SmartMangaContractTest {
    @Test
    fun catalogPreservesServerNumberingAndOptionalChapterNumbers(): Unit = runBlocking {
        // Same fields as the plugin's saved comiccatalog success response, with two final-page entries.
        val body = """
            {
                "success": true, "api_version": "1.0", "data": {
                    "seed_tid": 154, "fid": 2, "title": "Example Comic",
                    "source": "board_scan", "scan_truncated": false, "ordertype": 1,
                    "chapters": [
                        {"tid": 155, "title": "Example Comic 番外", "chapter_number": null, "part": 0, "number": 2},
                        {"tid": 154, "title": "Example Comic 第1話", "chapter_number": 1, "part": 0, "number": 1}
                    ],
                    "pagination": {"page": 2, "page_size": 20, "total_items": 22, "total_pages": 2}
                }
            }
        """.trimIndent()
        withComicResponse("comiccatalog", page = 2, orderType = 1, body = body) { forum ->
            val result = assertIs<YamiboResult.Success<ComicCatalogPage>>(
                forum.viewthread.comiccatalog.get(ReaderQuery(ThreadId(154), page = 2, reverse = true)),
            ).value
            assertEquals(ThreadId(154), result.seedTid)
            assertEquals(ForumId(2), result.fid)
            assertEquals("board_scan", result.source)
            assertEquals(false, result.scanTruncated)
            assertEquals(1, result.orderType)
            assertEquals(listOf(2, 1), result.chapters.map { it.number })
            assertNull(result.chapters.first().chapterNumber)
            assertEquals(1, result.chapters.last().chapterNumber)
            assertEquals(22, result.pagination.totalItems)
            assertEquals(2, result.pagination.totalPages)
            assertEquals(20, result.pagination.pageSize)
        }
    }

    @Test
    fun catalogDefaultsToAscendingWhenOnlyTheSeedMatches(): Unit = runBlocking {
        val body = """
            {
                "success": true, "api_version": "1.0", "data": {
                    "seed_tid": 154, "fid": 2, "title": "Example Comic",
                    "source": "board_scan", "scan_truncated": false, "ordertype": 0,
                    "chapters": [
                        {"tid": 154, "title": "Example Comic 第1話", "chapter_number": 1, "part": 0, "number": 1}
                    ],
                    "pagination": {"page": 1, "page_size": 20, "total_items": 1, "total_pages": 1}
                }
            }
        """.trimIndent()
        withComicResponse("comiccatalog", page = 1, orderType = 0, body = body) { forum ->
            val result = assertIs<YamiboResult.Success<ComicCatalogPage>>(
                forum.viewthread.comiccatalog.get(ReaderQuery(ThreadId(154))),
            ).value
            assertEquals(0, result.orderType)
            assertEquals(result.seedTid, result.chapters.single().tid)
        }
    }

    @Test
    fun imagesKeepRepeatedUrlsAndOccurrencesInWireOrder(): Unit = runBlocking {
        val imageUrl = "https://comic.example/source%2Bname.png?aid=17&nothumb=1#full"
        for ((orderType, numbers) in listOf(0 to listOf(1, 2), 1 to listOf(2, 1))) {
            val images = numbers.joinToString(",") { number ->
                """{"pid": 3212, "url": "$imageUrl", "occurrence": ${number - 1}, "number": $number}"""
            }
            val body = """
                {
                    "success": true, "api_version": "1.0", "data": {
                        "tid": 154, "fid": 2, "title": "Example Comic 第1話", "ordertype": $orderType,
                        "images": [$images],
                        "pagination": {"page": 1, "page_size": 50, "total_items": 2, "total_pages": 1}
                    }
                }
            """.trimIndent()
            withComicResponse("comicpages", page = 1, orderType = orderType, body = body) { forum ->
                val pages = forum.viewthread.comicpages
                val response = if (orderType == 0) pages.get(ReaderQuery(ThreadId(154)))
                    else pages.get(ReaderQuery(ThreadId(154), reverse = true))
                val result = assertIs<YamiboResult.Success<ComicPagesPage>>(response).value
                assertEquals(ThreadId(154), result.tid)
                assertEquals(orderType, result.orderType)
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
        orderType: Int,
        body: String,
        use: suspend (ForumApi) -> Unit,
    ) {
        val client = HttpClient(MockEngine { request ->
            assertRequest(request, action, page, orderType)
            respond(body, headers = headersOf(HttpHeaders.ContentType, "application/json"))
        }) {
            install(HttpTimeout)
            followRedirects = false
        }
        val fetcher = FetchFactory(
            2_000L, ClientCookieStore(), null,
            WafRecoveryConfig(enabled = false), Url("https://forum.example/"), client, client,
        )
        try {
            use(ForumApi(RestTransport(fetcher, "https://forum.example/bbs/source/plugin/yami_restful_api/v1")))
        } finally {
            fetcher.close()
        }
    }

    private fun assertRequest(request: HttpRequestData, action: String, page: Int, orderType: Int) {
        assertEquals(HttpMethod.Get, request.method)
        assertEquals("/bbs/source/plugin/yami_restful_api/v1/forum.php", request.url.encodedPath)
        assertEquals(
            mapOf(
                "mod" to "viewthread", "action" to action, "tid" to "154",
                "page" to page.toString(), "ordertype" to orderType.toString(),
            ),
            request.url.parameters.entries().associate { (key, values) -> key to values.single() },
        )
    }
}
