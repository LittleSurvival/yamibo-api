package io.github.littlesurvival.rest.forum.forumdisplay

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.page.ForumPage
import io.github.littlesurvival.dto.query.ForumFilter
import io.github.littlesurvival.dto.query.ForumQuery
import io.github.littlesurvival.dto.query.ForumSpecialType
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.codec.forumPageSerializer
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.page
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters

class ForumDisplayApi internal constructor(private val transport: RestTransport) {
    suspend fun get(query: ForumQuery): YamiboResult<ForumPage> =
        transport.get(route("forum", "mod" to "forumdisplay"), forumPageSerializer, Parameters.build {
            id("fid", query.forumId.value)
            page(query.page)
            if (query.compact) append("compact", "1")
            val filter = query.filter ?: when {
                query.digest -> ForumFilter.Digest
                query.typeId != null -> ForumFilter.Type
                query.sortId != null -> ForumFilter.Sort
                query.specialType != null || query.rewardType != null -> ForumFilter.Special
                query.sinceSeconds != null -> ForumFilter.Date
                query.sortAll -> ForumFilter.AllSorts
                else -> null
            }
            filter?.let { append("filter", it.value) }
            query.order?.let { append("orderby", it.value) }
            query.typeId?.let { append("typeid", it.value.toString()) }
            query.sortId?.let { append("sortid", it.value.toString()) }
            query.archiveId?.let { append("archiveid", it.toString()) }
            query.sinceSeconds?.let { append("dateline", it.toString()) }
            val special = query.specialType ?: query.rewardType?.let { ForumSpecialType.Reward }
            special?.let { append("specialtype", it.value) }
            query.rewardType?.let { append("rewardtype", it.value) }
            if (query.digest || filter == ForumFilter.Digest) append("digest", "1")
            if (query.sortAll || filter == ForumFilter.AllSorts) append("sortall", "1")
            query.time?.let { append("time", it) }
        })
}
