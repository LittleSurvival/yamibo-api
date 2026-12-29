package io.github.littlesurvival.v1test

import io.github.littlesurvival.YamiboClient.AppPlatform
import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.value.FormHash
import io.github.littlesurvival.fetch.FetchFactory
import io.github.littlesurvival.rest.ForumApi
import io.github.littlesurvival.rest.HomeApi
import io.github.littlesurvival.rest.MiscApi
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.SearchApi
import io.github.littlesurvival.waf.ClientCookieStore
import io.github.littlesurvival.waf.WafRecoveryConfig
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.Parameters
import io.ktor.http.Url
import io.ktor.http.content.OutgoingContent
import io.ktor.http.headersOf
import io.ktor.http.parseQueryString
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.test.fail

internal val testAuthentication = "auth=${UUID.randomUUID()}"
internal val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")
internal fun testHash() = FormHash(UUID.randomUUID().toString())

internal fun saved(name: String): String = checkNotNull(RestFixture::class.java.getResourceAsStream("/v1test/$name.json"))
    .bufferedReader().use { it.readText() }

internal fun <T> YamiboResult<T>.successValue(): T = when (this) {
    is YamiboResult.Success -> value
    is YamiboResult.ApiFailure -> fail("Unexpected API rejection ($statusCode / $code)")
    is YamiboResult.WafChallenge -> fail("Unexpected WAF challenge")
    is YamiboResult.Failure -> fail("Request failed: $reason")
}

internal fun HttpRequestData.formFields(): Parameters {
    val content = assertIs<OutgoingContent.ByteArrayContent>(body)
    assertEquals(ContentType.Application.FormUrlEncoded, content.contentType?.withoutParameters())
    return parseQueryString(content.bytes().decodeToString())
}

/** A truncated PHP form must never be valid with the text but without its audience controls. */
internal fun HttpRequestData.assertAudienceRequired(submit: String, vararg audience: String) {
    val body = assertIs<OutgoingContent.ByteArrayContent>(this.body).bytes().decodeToString()
    val names = body.split('&').map { it.substringBefore('=') }
    val required = listOf("formhash", submit)
    assertTrue(names.containsAll(required + audience))
    val acceptedPrefix = names.take(required.maxOf { names.indexOf(it) } + 1)
    assertTrue(audience.all { it in acceptedPrefix }, "A partial form could omit privacy controls")
}

/** Compare keys and multiplicity without printing form contents on failure. */
internal fun Parameters.assertFields(vararg fields: Pair<String, String>) {
    val expected = fields.groupBy({ it.first }, { it.second })
    assertEquals(expected.keys, names())
    expected.forEach { (key, values) -> assertTrue(values == getAll(key), "Unexpected value(s) for $key") }
}

internal fun fixture(handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData): RestFixture {
    val client = HttpClient(MockEngine(handler)) { install(HttpTimeout); followRedirects = false }
    val store = ClientCookieStore().apply { setAuthenticationCookies(testAuthentication) }
    val fetcher = FetchFactory(2_000L, store, null, WafRecoveryConfig(enabled = false), Url("https://forum.example/"), client, client)
    return RestFixture(fetcher, store)
}

internal class RestFixture(private val fetcher: FetchFactory, val cookies: ClientCookieStore) : AutoCloseable {
    private val transport = RestTransport(fetcher, "https://forum.example/bbs/source/plugin/yami_restful_api/v1", AppPlatform.ANDROID)
    val forum = ForumApi(transport)
    val home = HomeApi(transport)
    val search = SearchApi(transport)
    val misc = MiscApi(transport)
    override fun close() = fetcher.close()
}
