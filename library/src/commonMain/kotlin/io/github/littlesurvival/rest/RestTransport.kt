package io.github.littlesurvival.rest

import io.github.littlesurvival.YamiboClient.AppPlatform
import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.fetch.FetchFactory
import io.github.littlesurvival.waf.WafRecoveryDisposition
import io.ktor.client.request.accept
import io.ktor.client.request.forms.FormDataContent
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.Parameters
import io.ktor.http.URLBuilder
import io.ktor.http.URLProtocol
import io.ktor.http.content.OutgoingContent
import io.ktor.http.encodedPath
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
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

    suspend fun <T> get(route: RestRoute, serializer: KSerializer<T>, query: Parameters = Parameters.Empty): YamiboResult<T> =
        execute(HttpMethod.Get, route, serializer, query, null)

    suspend fun <T> post(route: RestRoute, serializer: KSerializer<T>, query: Parameters, body: Parameters): YamiboResult<T> =
        execute(HttpMethod.Post, route, serializer, query, FormDataContent(body))

    suspend fun <T> postMultipart(
        route: RestRoute,
        serializer: KSerializer<T>,
        body: MultiPartFormDataContent,
    ): YamiboResult<T> = execute(HttpMethod.Post, route, serializer, Parameters.Empty, body)

    fun url(route: RestRoute, query: Parameters): String = URLBuilder(base).apply {
        encodedPath += route.script + ".php"
        parameters.appendAll(route.selectors)
        require(query.names().none { it in route.selectors.names() }) { "Query cannot override route selectors" }
        parameters.appendAll(query)
    }.buildString()

    private suspend fun <T> execute(
        method: HttpMethod,
        route: RestRoute,
        serializer: KSerializer<T>,
        query: Parameters,
        body: OutgoingContent?,
    ): YamiboResult<T> {
        val url = url(route, query)
        return try {
            val response = fetcher.performBuffered(method, url) {
                accept(ContentType.Application.Json)
                if (appPlatform != null) {
                    headers["Yamibo-Client"] = "app"
                    headers["Yamibo-Platform"] = appPlatform.header
                }
                body?.let { setBody(it) }
            }
            if (response.challenge != null) {
                return YamiboResult.WafChallenge(
                    response.status.value,
                    url,
                    response.recoveryDisposition ?: WafRecoveryDisposition.UNRESOLVED,
                )
            }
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
            try {
                YamiboResult.Success(json.decodeFromJsonElement(serializer, envelope.data))
            } catch (_: IllegalArgumentException) {
                YamiboResult.Failure("Invalid REST response")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: SerializationException) {
            // Do not expose response bodies: they may contain private posts, tokens or WAF HTML.
            YamiboResult.Failure("Invalid REST response")
        } catch (e: Exception) {
            YamiboResult.Failure("REST request failed", e)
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
