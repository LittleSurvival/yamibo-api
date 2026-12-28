package io.github.littlesurvival.v1test

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.payload.DeleteAnnouncementPayload
import io.github.littlesurvival.dto.payload.DeleteConversationPayload
import io.github.littlesurvival.dto.payload.DeleteMailboxItemPayload
import io.github.littlesurvival.dto.payload.DeletePrivateMessagePayload
import io.github.littlesurvival.dto.payload.SendPrivateMessagePayload
import io.github.littlesurvival.dto.query.AnnouncementListQuery
import io.github.littlesurvival.dto.query.AnnouncementQuery
import io.github.littlesurvival.dto.query.GroupMessageQuery
import io.github.littlesurvival.dto.query.PrivateMessageQuery
import io.github.littlesurvival.dto.query.SendPrivateMessageQuery
import io.github.littlesurvival.dto.value.AnnouncementId
import io.github.littlesurvival.dto.value.ConversationId
import io.github.littlesurvival.dto.value.PrivateMessageId
import io.github.littlesurvival.dto.value.UserId
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import java.util.UUID
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MailboxContractTest {
    private val inbox = arrayOf("mod" to "space", "do" to "pm")
    private val plid = ConversationId(18)
    private val message = PrivateMessageId(149)
    private val peer = UserId(5)
    private val announcement = AnnouncementId(5)
    private val hash = testHash()

    @Test
    fun listIdsAndMessageIdsStayDistinctAcrossOldAndNewServers(): Unit = runBlocking {
        fixture { respond(saved("pm-list"), headers = jsonHeaders) }.use { api ->
            assertTrue(api.home.space.pm.get().successValue().conversations.all { it.pmType == null })
        }
        fixture { request ->
            when (request.url.parameters["subop"]) {
                null -> respond(saved("pm-conversations"), headers = jsonHeaders)
                else -> {
                    request.url.parameters.assertFields(*inbox, "subop" to "view", "type" to "1", "plid" to "20")
                    respond(saved("pm-group"), headers = jsonHeaders)
                }
            }
        }.use { api ->
            val list = api.home.space.pm.get().successValue().conversations
            assertEquals(listOf(1, 1, 2), list.map { it.pmType })
            val group = list.last()
            assertEquals(UserId(0), group.target.uid)
            assertEquals(PrivateMessageId(20), group.pmid)
            val page = api.home.space.pm.get(GroupMessageQuery(group.plid)).successValue()
            assertEquals(group.plid, page.plid)
            assertEquals(PrivateMessageId(151), page.firstMessageId)
            assertEquals(page.firstMessageId, page.messages.single().pmid)
        }
    }

    @Test
    fun groupHistoryDoesNotForceTheLatestPageOrSendAPeer(): Unit = runBlocking {
        fixture { request ->
            request.url.parameters.assertFields(*inbox, "subop" to "view", "type" to "1", "plid" to "20", "page" to "1")
            respond(saved("pm-group"), headers = jsonHeaders)
        }.use { api ->
            val page = api.home.space.pm.get(GroupMessageQuery(ConversationId(20), 1)).successValue()
            assertEquals(1, page.pagination.page)
            assertEquals(true, page.pagination.hasMore)
        }
    }

    @Test
    fun listingAnnouncementsDoesNotOpenOneAndDetailsUseGpmidWithoutPage(): Unit = runBlocking {
        fixture { request ->
            assertEquals(HttpMethod.Get, request.method)
            if ("subop" !in request.url.parameters) {
                request.url.parameters.assertFields(*inbox, "filter" to "announcepm", "page" to "1")
                respond(saved("pm-announcements"), headers = jsonHeaders)
            } else {
                request.url.parameters.assertFields(*inbox, "subop" to "viewg", "pmid" to "5")
                respond(saved("pm-announcement"), headers = jsonHeaders)
            }
        }.use { api ->
            val list = api.home.space.pm.get(AnnouncementListQuery()).successValue()
            assertEquals(2, list.unreadCount)
            assertNull(list.announcements.first().author)
            val item = list.announcements.last()
            assertTrue(item.isUnread)
            assertEquals(announcement, item.announcementId)
            val detail = api.home.space.pm.get(AnnouncementQuery(item.announcementId)).successValue().announcement
            assertFalse(detail.isUnread)
            assertEquals(item.author, detail.author)
            assertEquals("<b>example</b>", detail.contentHtml)
            assertEquals("example", detail.contentText)
        }
    }

    @Test
    fun unexpectedViewOrTargetCannotReturnAnotherConversation(): Unit = runBlocking {
        fixture { request ->
            val name = when {
                "plid" in request.url.parameters -> "pm-group"
                "pmid" in request.url.parameters -> "pm-announcement"
                else -> "pm"
            }
            respond(saved(name), headers = jsonHeaders)
        }.use { api ->
            val pm = api.home.space.pm
            assertIs<YamiboResult.Failure>(pm.get(PrivateMessageQuery(peer)))
            assertIs<YamiboResult.Failure>(pm.get(GroupMessageQuery(plid)))
            assertIs<YamiboResult.Failure>(pm.get(AnnouncementQuery(AnnouncementId(6))))
            assertIs<YamiboResult.Failure>(pm.get(AnnouncementListQuery()))
        }
    }

    @Test
    fun aSuccessEnvelopeCannotExposeMailboxDataToAGuestOrUnconfirmedViewer(): Unit = runBlocking {
        fun guest(name: String) = saved(name).replaceFirst("\"is_logged_in\": true", "\"is_logged_in\": false")
        val group = saved("pm-group").replaceFirst("\"uid\": 2", "\"uid\": 0")
        val delivery = saved("pm-announcement").replaceFirst("\"is_logged_in\": true", "\"is_logged_in\": \"true\"")
        fixture { request ->
            val params = request.url.parameters
            val body = when {
                "plid" in params -> group
                "touid" in params -> guest("pm")
                "pmid" in params -> delivery
                "filter" in params -> guest("pm-announcements")
                else -> guest("pm-list")
            }
            respond(body, headers = jsonHeaders)
        }.use { api ->
            val pm = api.home.space.pm
            assertIs<YamiboResult.Failure>(pm.get())
            assertIs<YamiboResult.Failure>(pm.get(PrivateMessageQuery(UserId(1))))
            assertIs<YamiboResult.Failure>(pm.get(GroupMessageQuery(ConversationId(20))))
            assertIs<YamiboResult.Failure>(pm.get(AnnouncementListQuery()))
            assertIs<YamiboResult.Failure>(pm.get(AnnouncementQuery(announcement)))
        }
    }

    @Test
    fun aReplyReceiptMustBelongToTheRequestedPeerAndSourceMessage(): Unit = runBlocking {
        val query = SendPrivateMessageQuery(peer, message)
        val payload = SendPrivateMessagePayload(hash, UUID.randomUUID().toString())
        val target = """{"touid":5,"pmid":149}"""
        val replies = listOf(
            target to "do_success",
            """{"touid":5,"topmuid":5,"pmid":149}""" to "message_send_result",
            """{"touid":6,"pmid":149}""" to "do_success",
            """{"touid":5,"topmuid":6,"pmid":149}""" to "do_success",
            """{"touid":5,"pmid":150}""" to "do_success",
            target to "delete_pm_success",
        )
        var sent = 0
        fixture { request ->
            assertEquals(HttpMethod.Post, request.method)
            val (ids, code) = replies[sent++]
            respond("""{"success":true,"api_version":"1.0","data":{"operation":"send_private_message",
                "message_code":"$code","message":"ok","identifiers":$ids,"values":{"pmid":"151"}}}""", headers = jsonHeaders)
        }.use { api ->
            for (i in replies.indices) {
                val result = api.home.spacecp.pm.post(query, payload)
                if (i < 2) assertEquals(PrivateMessageId(151), result.successValue().messageId)
                else assertIs<YamiboResult.Failure>(result)
                assertEquals(i + 1, sent)
            }
        }
    }

    @Test
    fun deleteSelectsExactlyOneMailboxItemInTheBodyAndChecksTheEcho(): Unit = runBlocking {
        data class Case(val payload: DeleteMailboxItemPayload, val fields: List<Pair<String, String>>, val ids: String)
        val cases = listOf(
            Case(DeletePrivateMessagePayload(hash, plid, message),
                listOf("plid" to "18", "deletepm_pmid[]" to "149"), """{"plid":18,"pmid":149}"""),
            Case(DeleteConversationPayload(hash, plid, peer),
                listOf("plid" to "18", "deletepm_deluid[]" to "5"), """{"plid":18,"touid":5}"""),
            Case(DeleteAnnouncementPayload(hash, announcement),
                listOf("deletepm_gpmid[]" to "5"), """{"gpmid":5}"""),
        )
        for (case in cases) {
            fixture { request ->
                assertEquals(HttpMethod.Post, request.method)
                request.url.parameters.assertFields("mod" to "spacecp", "ac" to "pm", "op" to "delete")
                request.formFields().assertFields("formhash" to hash.value, "deletesubmit" to "1", *case.fields.toTypedArray())
                respond(removal(case.ids), headers = jsonHeaders)
            }.use { api -> api.home.spacecp.pm.delete(case.payload).successValue() }
            fixture { respond(removal("""{"plid":18,"pmid":149,"touid":5}"""), headers = jsonHeaders) }.use { api ->
                assertIs<YamiboResult.Failure>(api.home.spacecp.pm.delete(case.payload))
            }
        }
        assertFailsWith<IllegalArgumentException> { DeletePrivateMessagePayload(hash, plid, PrivateMessageId(0)) }
        assertFailsWith<IllegalArgumentException> { DeleteConversationPayload(hash, plid, UserId(0)) }
        assertFailsWith<IllegalArgumentException> { DeleteAnnouncementPayload(hash, AnnouncementId(0)) }
    }

    @Test
    fun correctOperationCannotConfirmADifferentMailboxItemOrDelivery(): Unit = runBlocking {
        val single = DeletePrivateMessagePayload(hash, plid, message)
        val conversation = DeleteConversationPayload(hash, plid, peer)
        val announcementOnly = DeleteAnnouncementPayload(hash, announcement)
        for ((payload, ids) in listOf(
            single to """{"plid":19,"pmid":149}""",
            single to """{"plid":18,"pmid":150}""",
            conversation to """{"plid":18,"touid":6}""",
            announcementOnly to """{"gpmid":6}""",
            announcementOnly to """{"gpmid":5,"touid":5}""",
        )) {
            var calls = 0
            fixture {
                calls++
                respond(removal(ids), headers = jsonHeaders)
            }.use { api -> assertIs<YamiboResult.Failure>(api.home.spacecp.pm.delete(payload)) }
            assertEquals(1, calls)
        }
    }

    @Test
    fun lostMembershipOrDeliveryNeverFallsBackToAnotherMailboxViewOrDelete(): Unit = runBlocking {
        var calls = 0
        fixture {
            calls++
            respond("""{"success":false,"api_version":"1.0","error":{"code":"pm_not_found","message":"gone"}}""",
                HttpStatusCode.NotFound, jsonHeaders)
        }.use { api ->
            val inbox = api.home.space.pm
            for (result in listOf(
                inbox.get(GroupMessageQuery(ConversationId(20))),
                inbox.get(AnnouncementQuery(announcement)),
                api.home.spacecp.pm.delete(DeletePrivateMessagePayload(hash, plid, message)),
            )) {
                val failure = assertIs<YamiboResult.ApiFailure>(result)
                assertEquals(404, failure.statusCode)
                assertEquals("pm_not_found", failure.code)
            }
        }
        assertEquals(3, calls)
    }

    @Test
    fun unavailableStorageDoesNotFallBackOrReplay(): Unit = runBlocking {
        var attempts = 0
        fixture {
            attempts++
            respond("""{"success":false,"api_version":"1.0","error":{"code":"pm_storage_unavailable","message":"unavailable"}}""",
                HttpStatusCode.ServiceUnavailable, jsonHeaders)
        }.use { api ->
            val result = api.home.spacecp.pm.delete(DeletePrivateMessagePayload(hash, plid, message))
            assertEquals("pm_storage_unavailable", assertIs<YamiboResult.ApiFailure>(result).code)
        }
        assertEquals(1, attempts)
    }

    @Test
    fun diagnosticsDoNotIncludeTextFromMailOrTheSendForm(): Unit = runBlocking {
        val text = UUID.randomUUID().toString()
        assertFalse(text in SendPrivateMessagePayload(hash, text).toString())
        fixture { respond(saved("pm-group").replace("example", text), headers = jsonHeaders) }.use { api ->
            val result = api.home.space.pm.get(GroupMessageQuery(ConversationId(20)))
            val item = result.successValue().messages.single()
            assertTrue(item.contentText == text)
            assertFalse(text in result.message() || text in item.toString())
        }
    }

    private fun removal(ids: String) = """{"success":true,"api_version":"1.0","data":{
        "operation":"delete_private_message","message_code":"delete_pm_success","message":"ok",
        "identifiers":$ids,"values":[]}}"""
}
