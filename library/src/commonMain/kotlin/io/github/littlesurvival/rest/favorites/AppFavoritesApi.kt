package io.github.littlesurvival.rest.favorites

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.page.ShelfPage
import io.github.littlesurvival.dto.payload.ShelfBatch
import io.github.littlesurvival.dto.payload.ShelfMutationPayload
import io.github.littlesurvival.dto.payload.ShelfRefreshPayload
import io.github.littlesurvival.dto.payload.ShelfResetPayload
import io.github.littlesurvival.dto.query.ShelfChangesQuery
import io.github.littlesurvival.dto.query.ShelfSnapshotQuery
import io.github.littlesurvival.dto.response.ShelfReceipt
import io.github.littlesurvival.dto.response.ShelfRefreshResponse
import io.github.littlesurvival.dto.response.ShelfResetResponse
import io.github.littlesurvival.dto.response.ShelfSessionResponse
import io.github.littlesurvival.dto.value.FormHash
import io.github.littlesurvival.dto.value.ThreadId
import io.github.littlesurvival.dto.value.UserId
import io.github.littlesurvival.fetch.FetchFactory
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.codec.encodeBatch
import io.github.littlesurvival.rest.codec.shelfPageSerializer
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters
import io.ktor.http.URLBuilder
import io.ktor.http.encodedPath

/** The shelf plugin mirrors thread membership to the website within the same write. */
class AppFavoritesApi internal constructor(fetcher: FetchFactory, apiBaseUrl: String) {
    /** Forum origin and installation path, without a trailing slash, for per-site account storage. */
    val site: String = URLBuilder(apiBaseUrl).apply {
        encodedPath = encodedPath.trimEnd('/').removeSuffix("/source/plugin/yami_restful_api/v1")
    }.buildString().trimEnd('/')

    private val transport = RestTransport(fetcher, "$site/source/plugin/yami_app_favorites/")

    private fun endpoint(op: String) = route("api", "op" to op)

    suspend fun session(): YamiboResult<ShelfSessionResponse> =
        transport.get(endpoint("session"), ShelfSessionResponse.serializer())

    suspend fun snapshot(query: ShelfSnapshotQuery = ShelfSnapshotQuery()): YamiboResult<ShelfPage> =
        transport.get(endpoint("snapshot"), shelfPageSerializer, Parameters.build {
            if (query.pageToken != null) append("page_token", query.pageToken)
            else query.limit?.let { append("limit", it.toString()) }
        })

    suspend fun changes(query: ShelfChangesQuery): YamiboResult<ShelfPage> =
        transport.get(endpoint("changes"), shelfPageSerializer, Parameters.build {
            when (query) {
                is ShelfChangesQuery.Next -> append("page_token", query.pageToken)
                is ShelfChangesQuery.Since -> {
                    append("epoch", query.epoch)
                    append("since", query.since)
                    query.limit?.let { append("limit", it.toString()) }
                }
            }
        })

    /** Persist this string before the first send. Reuse it verbatim even if the form hash changes. */
    fun encode(batch: ShelfBatch): String = encodeBatch(batch)

    suspend fun mutate(payload: ShelfMutationPayload): YamiboResult<ShelfReceipt> =
        transport.post(endpoint("mutate"), ShelfReceipt.serializer(), Parameters.Empty, Parameters.build {
            append("formhash", payload.formHash.value)
            append("batch", payload.batch)
        })

    private fun revisionForm(hash: FormHash, uid: UserId, epoch: String, baseRev: String, afterTid: ThreadId? = null) =
        Parameters.build {
            append("formhash", hash.value)
            append("expected_uid", uid.value.toString())
            append("epoch", epoch)
            append("base_rev", baseRev)
            afterTid?.let { append("after_tid", it.value.toString()) }
        }

    /** Refresh at most 100 distinct cards, then continue with the committed revision and nextTid. */
    suspend fun refresh(payload: ShelfRefreshPayload): YamiboResult<ShelfRefreshResponse> =
        transport.post(endpoint("refresh"), ShelfRefreshResponse.serializer(), Parameters.Empty,
            revisionForm(payload.formHash, payload.expectedUid, payload.epoch, payload.baseRev, payload.afterTid))

    suspend fun reset(payload: ShelfResetPayload): YamiboResult<ShelfResetResponse> =
        transport.post(endpoint("reset"), ShelfResetResponse.serializer(), Parameters.Empty,
            revisionForm(payload.formHash, payload.expectedUid, payload.epoch, payload.baseRev))
}
