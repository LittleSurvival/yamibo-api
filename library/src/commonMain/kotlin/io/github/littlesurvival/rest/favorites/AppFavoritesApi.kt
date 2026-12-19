package io.github.littlesurvival.rest.favorites

import io.github.littlesurvival.fetch.FetchFactory
import io.github.littlesurvival.rest.RestTransport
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

    suspend fun session() = transport.get(endpoint("session"), FavoriteSession.serializer())

    suspend fun snapshot(limit: Int? = null, pageToken: String? = null) =
        transport.get(endpoint("snapshot"), FavoritePage.serializer(), page(limit, pageToken))

    suspend fun changes(epoch: String, since: String, limit: Int? = null, pageToken: String? = null) =
        transport.get(endpoint("changes"), FavoritePage.serializer(), page(limit, pageToken, epoch, since))

    private fun page(limit: Int?, token: String?, epoch: String? = null, since: String? = null) =
        Parameters.build {
            if (token != null) {
                append("page_token", token)
            } else {
                epoch?.let { append("epoch", it) }
                since?.let { append("since", it) }
                limit?.let { append("limit", it.toString()) }
            }
        }

    /** Pass the persisted [FavoriteBatch.encode] result unchanged, even when refreshing formhash. */
    suspend fun mutate(formhash: String, batch: String) =
        transport.post(endpoint("mutate"), FavoriteReceipt.serializer(), Parameters.Empty, Parameters.build {
            append("formhash", formhash)
            append("batch", batch)
        })

    private fun revisionForm(formhash: String, expectedUid: Long, epoch: String, baseRev: String, afterTid: Long? = null) =
        Parameters.build {
            append("formhash", formhash)
            append("expected_uid", expectedUid.toString())
            append("epoch", epoch)
            append("base_rev", baseRev)
            afterTid?.let { append("after_tid", it.toString()) }
        }

    /** Refresh at most 100 distinct thread cards. Continue with the returned revision and next_tid. */
    suspend fun refresh(formhash: String, expectedUid: Long, epoch: String, baseRev: String, afterTid: Long? = null) =
        transport.post(endpoint("refresh"), FavoriteRefresh.serializer(), Parameters.Empty,
            revisionForm(formhash, expectedUid, epoch, baseRev, afterTid))

    suspend fun reset(formhash: String, expectedUid: Long, epoch: String, baseRev: String) =
        transport.post(endpoint("reset"), FavoriteReset.serializer(), Parameters.Empty,
            revisionForm(formhash, expectedUid, epoch, baseRev))
}
