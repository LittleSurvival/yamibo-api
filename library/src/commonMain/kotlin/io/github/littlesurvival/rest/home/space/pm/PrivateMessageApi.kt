package io.github.littlesurvival.rest.home.space.pm

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.core.flatMapSuccess
import io.github.littlesurvival.dto.page.AnnouncementListPage
import io.github.littlesurvival.dto.page.AnnouncementPage
import io.github.littlesurvival.dto.page.GroupMessagePage
import io.github.littlesurvival.dto.page.PrivateMessageListPage
import io.github.littlesurvival.dto.page.PrivateMessagePage
import io.github.littlesurvival.dto.query.AnnouncementListQuery
import io.github.littlesurvival.dto.query.AnnouncementQuery
import io.github.littlesurvival.dto.query.GroupMessageQuery
import io.github.littlesurvival.dto.query.PageQuery
import io.github.littlesurvival.dto.query.PrivateMessageQuery
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.codec.announcementListSerializer
import io.github.littlesurvival.rest.codec.announcementSerializer
import io.github.littlesurvival.rest.codec.groupMessageSerializer
import io.github.littlesurvival.rest.codec.privateMessageListSerializer
import io.github.littlesurvival.rest.codec.privateMessageSerializer
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.page
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters

/** Native home.php?mod=space&do=pm endpoint. */
class PrivateMessageApi internal constructor(private val transport: RestTransport) {
    private val endpoint = route("home", "mod" to "space", "do" to "pm")

    suspend fun get(query: PageQuery = PageQuery()): YamiboResult<PrivateMessageListPage> =
        transport.get(endpoint, privateMessageListSerializer, Parameters.build { page(query.page) })

    suspend fun get(query: PrivateMessageQuery): YamiboResult<PrivateMessagePage> =
        transport.get(endpoint, privateMessageSerializer, Parameters.build {
            append("subop", "view")
            id("touid", query.userId.value)
            query.page?.let { page(it) }
        }).withTarget { it.target.uid == query.userId }

    suspend fun get(query: GroupMessageQuery): YamiboResult<GroupMessagePage> =
        transport.get(endpoint, groupMessageSerializer, Parameters.build {
            append("subop", "view")
            id("plid", query.plid.value)
            append("type", "1")
            query.page?.let { page(it) }
        }).withTarget { it.plid == query.plid }

    suspend fun get(query: AnnouncementListQuery): YamiboResult<AnnouncementListPage> =
        transport.get(endpoint, announcementListSerializer, Parameters.build {
            append("filter", "announcepm")
            page(query.page)
        })

    suspend fun get(query: AnnouncementQuery): YamiboResult<AnnouncementPage> =
        transport.get(endpoint, announcementSerializer, Parameters.build {
            append("subop", "viewg")
            id("pmid", query.announcementId.value)
        }).withTarget { it.announcement.announcementId == query.announcementId }

    private inline fun <T> YamiboResult<T>.withTarget(matches: (T) -> Boolean) = flatMapSuccess {
        if (matches(it)) YamiboResult.Success(it) else YamiboResult.Failure("Unexpected mailbox target")
    }
}
