package io.github.littlesurvival.rest

import io.github.littlesurvival.YamiboClient.AppPlatform
import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.response.ForumFileResponse
import io.github.littlesurvival.dto.response.SeccodeImage
import io.github.littlesurvival.dto.value.PostId
import io.github.littlesurvival.fetch.BufferedHttpResponse
import io.github.littlesurvival.fetch.FetchFactory
import io.github.littlesurvival.waf.DiscuzGrant
import io.github.littlesurvival.waf.WafRecoveryDisposition
import io.ktor.client.request.accept
import io.ktor.client.request.forms.FormDataContent
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.Parameters
import io.ktor.http.URLBuilder
import io.ktor.http.URLProtocol
import io.ktor.http.Url
import io.ktor.http.content.OutgoingContent
import io.ktor.http.encodedPath
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull

/** Native selectors are internal; callers supply endpoint-specific query and body models. */
internal data class RestRoute(val script: String, val selectors: Parameters)

internal fun route(script: String, vararg selectors: Pair<String, String>) =
    RestRoute(script, Parameters.build { selectors.forEach { (key, value) -> append(key, value) } })

/** One shared Cookie/WAF transport for the plugin's v1 JSON endpoints. */
internal class RestTransport(
    private val fetcher: FetchFactory,
    baseUrl: String,
    private val appPlatform: AppPlatform? = null,
) {
    init {
        require(Regex("^https?://", RegexOption.IGNORE_CASE).containsMatchIn(baseUrl)) {
            "API URL must be absolute and use HTTP or HTTPS"
        }
    }

    private val base = URLBuilder(baseUrl).apply {
        require(protocol == URLProtocol.HTTPS || protocol == URLProtocol.HTTP) { "API URL must use HTTP or HTTPS" }
        require(host.isNotBlank() && user == null && password == null && parameters.isEmpty() && fragment.isEmpty()) {
            "API URL must be an absolute directory URL without credentials, query or fragment"
        }
        encodedPath = encodedPath.trimEnd('/') + "/"
    }.build()

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun <T> get(
        route: RestRoute,
        serializer: KSerializer<T>,
        query: Parameters = Parameters.Empty,
        grant: ((T) -> DiscuzGrant?)? = null,
    ): YamiboResult<T> = execute(HttpMethod.Get, route, query, null, grant) { decodeJson(it, serializer) }

    suspend fun <T> post(
        route: RestRoute,
        serializer: KSerializer<T>,
        query: Parameters,
        body: Parameters,
        grant: ((T) -> DiscuzGrant?)? = null,
    ): YamiboResult<T> = execute(HttpMethod.Post, route, query, FormDataContent(body), grant) { decodeJson(it, serializer) }

    suspend fun <T> postMultipart(
        route: RestRoute,
        serializer: KSerializer<T>,
        body: MultiPartFormDataContent,
        query: Parameters = Parameters.Empty,
    ): YamiboResult<T> = execute(HttpMethod.Post, route, query, body) { decodeJson(it, serializer) }

    /** Validate the advertised URL, but always send to the locally constructed endpoint. */
    suspend fun image(
        route: RestRoute,
        query: Parameters,
        advertisedUrl: String,
        grant: DiscuzGrant,
    ): YamiboResult<SeccodeImage> {
        val expected = Url(url(route, query))
        val provided = runCatching { Url(advertisedUrl) }.getOrNull()
        if (provided == null || !advertisedUrl.startsWith("${base.protocol.name}://", ignoreCase = true) ||
            provided.protocol != base.protocol || provided.host != base.host || provided.port != base.port ||
            provided.user != null || provided.password != null || '#' in advertisedUrl ||
            provided.encodedPath != expected.encodedPath || provided.parameters.names() != expected.parameters.names() ||
            expected.parameters.names().any { provided.parameters.getAll(it) != expected.parameters.getAll(it) }
        ) return YamiboResult.Failure("Invalid captcha URL")
        return execute(HttpMethod.Get, route, query, null, { grant }, expectImage = true) { response ->
            val file = response.file
            when {
                file == null -> decodeJson(response, null)
                SeccodeImage.matches(file.contentType, file.bytes) -> YamiboResult.Success(SeccodeImage(file.contentType, file.bytes))
                else -> YamiboResult.Failure("Invalid captcha image")
            }
        }
    }

    /** An optional floor selects only its own grant. The server resolves the attachment's owner. */
    suspend fun file(
        route: RestRoute,
        query: Parameters,
        maxBytes: Int,
        postId: PostId?,
        range: LongRange? = null,
    ): YamiboResult<ForumFileResponse> {
        require(route.script == "forum" && route.selectors["mod"] in setOf("attachment", "image"))
        return execute(HttpMethod.Get, route, query, null, download = Download(maxBytes, postId, range)) { response ->
            val file = response.file ?: return@execute decodeJson(response, null)
            val image = route.selectors["mod"] == "image"
            if (image) require(file.contentType.startsWith("image/") && file.bytes.isNotEmpty())
            require(file.contentType != "text/html" && file.contentType != "image/svg+xml")
            if (response.status == HttpStatusCode.OK) {
                require(file.contentRange == null && (range == null || file.bytes.isEmpty()))
                YamiboResult.Success(ForumFileResponse(file.contentType, file.bytes, file.bytes.size.toLong(), null))
            } else {
                require(response.status == HttpStatusCode.PartialContent && range != null)
                val total = requireNotNull(file.contentRange?.substringAfterLast('/')?.toLongOrNull())
                require(total > range.first)
                val last = minOf(range.last, total - 1)
                require(file.contentRange == "bytes ${range.first}-$last/$total" &&
                    file.bytes.size.toLong() == last - range.first + 1)
                YamiboResult.Success(ForumFileResponse(file.contentType, file.bytes, total, range.first..last))
            }
        }
    }

    fun url(route: RestRoute, query: Parameters): String = URLBuilder(base).apply {
        encodedPath += route.script + ".php"
        parameters.appendAll(route.selectors)
        require(query.names().none { it in route.selectors.names() }) { "Query cannot override route selectors" }
        parameters.appendAll(query)
    }.buildString()

    private fun scopes(route: RestRoute, query: Parameters, body: OutgoingContent?): Set<String> = buildSet {
        if (route.script == "forum") {
            when (route.selectors["mod"]) {
                "viewthread" -> query["tid"]?.let { add("thread:$it") }
                "redirect" -> {
                    query["pid"]?.let { add("postpw_$it") }
                    // A findpost response includes other floors from the requested thread.
                    query["ptid"]?.let { add("thread:$it") }
                }
                "misc" -> when (route.selectors["action"]) {
                    "comment", "commentmore" -> query["pid"]?.let { add("postpw_$it") }
                }
                "post" -> {
                    if (route.selectors["action"] == "reply") {
                        (query["pid"] ?: query["repquote"])?.let { add("postpw_$it") }
                    }
                    (body as? FormDataContent)?.formData?.let { form ->
                        form["seccodehash"]?.let { add("code:$it") }
                        form["secqaahash"]?.let { add("question:$it") }
                    }
                }
            }
        }
        if (route.script == "home") {
            if (route.selectors["do"] == "blog") {
                add(query["id"]?.let { "rest_pwd_blog_$it" } ?: "blogs")
            }
            if (route.selectors["ac"] == "comment" && (route.selectors["idtype"] ?: query["idtype"]) == "blogid") {
                query["id"]?.let { add("rest_pwd_blog_$it") }
            }
        }
        if (route.script == "misc" && route.selectors["mod"] == "tag" &&
            (query["id"] != null || query["name"] != null) && (query["type"] == null || query["type"] == "blog")) {
            add("blogs")
        }
    }

    private class Download(val maxBytes: Int, val postId: PostId?, val range: LongRange?)

    private suspend fun <T> execute(
        method: HttpMethod,
        route: RestRoute,
        query: Parameters,
        body: OutgoingContent?,
        grant: ((T) -> DiscuzGrant?)? = null,
        expectImage: Boolean = false,
        download: Download? = null,
        decode: (BufferedHttpResponse) -> YamiboResult<T>,
    ): YamiboResult<T> {
        val url = url(route, query)
        val store = fetcher.cookieStore
        val session = store.openSession()
        return try {
            val requestedScopes = download?.postId?.let { setOf("postpw_${it.value}") } ?: scopes(route, query, body)
            val response = fetcher.performBuffered(method, url, session, requestedScopes, expectImage, download?.maxBytes) {
                accept(when {
                    expectImage -> ContentType.Image.Any
                    download != null -> ContentType.Any
                    else -> ContentType.Application.Json
                })
                if (download != null || expectImage) headers[HttpHeaders.AcceptEncoding] = "identity"
                download?.range?.let { headers[HttpHeaders.Range] = "bytes=${it.first}-${it.last}" }
                if (appPlatform != null) {
                    headers["Yamibo-Client"] = "app"
                    headers["Yamibo-Platform"] = appPlatform.header
                }
                body?.let { setBody(it) }
            }
            if (!store.isCurrent(session)) return YamiboResult.Failure("Login changed during request")
            if (response.challenge != null) {
                return YamiboResult.WafChallenge(
                    response.status.value,
                    url,
                    response.recoveryDisposition ?: WafRecoveryDisposition.UNRESOLVED,
                )
            }
            val result = decode(response)
            if (result is YamiboResult.Success && grant != null) {
                val expected = grant(result.value)
                if (expected != null && !store.receive(session, Url(url), response.cookies, expected)) {
                    return YamiboResult.Failure("Missing, expired or superseded session cookie")
                }
            }
            if (store.isCurrent(session)) result else YamiboResult.Failure("Login changed during request")
        } catch (e: CancellationException) {
            throw e
        } catch (_: IllegalArgumentException) {
            // Do not expose response bodies: they may contain private posts, tokens or WAF HTML.
            YamiboResult.Failure("Invalid REST response")
        } catch (e: Exception) {
            YamiboResult.Failure("REST request failed", e)
        }
    }

    private fun <T> decodeJson(response: BufferedHttpResponse, serializer: KSerializer<T>?): YamiboResult<T> {
        val document = json.parseToJsonElement(response.body) as? JsonObject
            ?: return YamiboResult.Failure("Invalid REST envelope")
        val success = document["success"] as? JsonPrimitive
        val version = document["api_version"] as? JsonPrimitive
        // kotlinx.serialization accepts quoted booleans and numeric strings for primitive
        // properties. Control fields must use the plugin's exact JSON wire types.
        if (success == null || success.isString || success.booleanOrNull == null || version?.isString != true) {
            return YamiboResult.Failure("Invalid REST envelope control fields")
        }
        val errorDocument = document["error"]
        if (errorDocument != null && errorDocument != JsonNull) {
            if (errorDocument !is JsonObject || listOf("code", "message").any {
                (errorDocument[it] as? JsonPrimitive)?.isString != true
            }) {
                return YamiboResult.Failure("Invalid REST error metadata")
            }
        }
        val envelope = json.decodeFromJsonElement(RestEnvelope.serializer(), document)
        if (envelope.api_version != "1.0") {
            return YamiboResult.Failure("Unsupported REST API version: ${envelope.api_version}")
        }
        if (!envelope.success) {
            val error = envelope.error ?: return YamiboResult.Failure("REST error response is missing error metadata")
            return YamiboResult.ApiFailure(response.status.value, error.code, error.message, error.details)
        }
        if (!response.status.isSuccess() || envelope.error != null || envelope.data == null || envelope.data == JsonNull) {
            return YamiboResult.Failure("Invalid REST success response (HTTP ${response.status.value})")
        }
        // JSON tree access and value class validation can throw outside SerializationException.
        // Keep decoding errors separate from transport failures, which retain their cause.
        if (serializer == null) return YamiboResult.Failure("Expected a binary response")
        return try {
            YamiboResult.Success(json.decodeFromJsonElement(serializer, envelope.data))
        } catch (_: IllegalArgumentException) {
            YamiboResult.Failure("Invalid REST response")
        }
    }
}

@Serializable
private data class RestEnvelope(
    val success: Boolean,
    val api_version: String,
    val data: JsonElement? = null,
    val error: RestError? = null,
)

@Serializable
private data class RestError(val code: String, val message: String, val details: JsonElement? = null)
