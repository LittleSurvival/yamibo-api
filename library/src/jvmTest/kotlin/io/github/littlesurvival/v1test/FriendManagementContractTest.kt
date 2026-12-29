package io.github.littlesurvival.v1test

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.model.FriendSubmitField
import io.github.littlesurvival.dto.payload.*
import io.github.littlesurvival.dto.query.*
import io.github.littlesurvival.dto.value.UserId
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.*
import kotlin.test.*

/** home/space/friend and home/spacecp/friend, with synthetic names, notes and tokens. */
class FriendManagementContractTest {
    private val hash = testHash()
    private val target = FriendTargetQuery(UserId(3))
    private val form = "formhash" to hash.value
    private val action = FriendActionPayload(hash)
    private val space = arrayOf("mod" to "space", "do" to "friend")
    private val cp = arrayOf("mod" to "spacecp", "ac" to "friend")

    private fun page(name: String, edit: MutableMap<String, JsonElement>.() -> Unit = {}): String {
        val doc = Json.parseToJsonElement(saved(name)).jsonObject
        val data = doc.getValue("data").jsonObject.toMutableMap()
        data["formhash"] = JsonPrimitive(hash.value)
        return JsonObject(doc + ("data" to JsonObject(data.apply(edit)))).toString()
    }

    private fun changed(
        operation: String, uid: Int = 3, gid: Int? = null, code: String = "do_success", values: String = "[]",
    ): String {
        val group = gid?.let { ""","gid":$it""" }.orEmpty()
        return """{"success":true,"api_version":"1.0","data":{"operation":"$operation","message_code":"$code",
            "message":"ok","identifiers":{"uid":$uid$group},"values":$values}}"""
    }

    @Test
    fun ownerListKeepsTheDefaultGroupDistinctFromAnUnknownGroupAndPreservesLegacyViews(): Unit = runBlocking {
        fixture { request ->
            request.url.parameters.assertFields(*space, "view" to "me", "page" to "1")
            respond(page("friend-owner"), headers = jsonHeaders)
        }.use { api ->
            val list = api.home.space.friend.get().successValue()
            assertEquals(hash, list.formHash)
            assertNull(list.copy().formHash)
            assertFalse(hash.value in Json.encodeToString(list))
            assertEquals("Reading", list.friendGroups?.get(1)?.name)
            val row = list.users.single()
            assertEquals(0, row.groupId)
            assertEquals("Fixture note", row.description)
            assertTrue(row.canMessage)
            assertFalse(row.description in row.toString() || row.description in list.toString())
        }
        val views = listOf(FriendView.Friends to "me", FriendView.Online to "online",
            FriendView.Visitors to "visitor", FriendView.Visited to "trace")
        for ((view, wire) in views) {
            val body = page("friend-owner") {
                remove("formhash")
                remove("friend_groups")
                if (view != FriendView.Friends) put("type", JsonPrimitive(wire))
                val row = getValue("users").jsonArray.single().jsonObject
                put("users", JsonArray(listOf(JsonObject(row - "gid"))))
            }
            fixture { request ->
                val query = arrayOf(*space, "view" to wire, "page" to "1")
                if (view == FriendView.Online) request.url.parameters.assertFields(*query, "type" to "member")
                else request.url.parameters.assertFields(*query)
                respond(body, headers = jsonHeaders)
            }.use { api ->
                val old = api.home.space.friend.get(FriendQuery(view)).successValue()
                assertNull(old.friendGroups)
                assertNull(old.formHash)
                assertNull(old.users.single().groupId)
            }
        }
    }

    @Test
    fun incomingRequestsExposeTheOwnersGroupsAndPaginateWithoutATargetUid(): Unit = runBlocking {
        var pageNumber = 0
        fixture { request ->
            assertEquals(HttpMethod.Get, request.method)
            val number = ++pageNumber
            request.url.parameters.assertFields(*cp, "op" to "request", "page" to number.toString())
            val body = if (number == 1) page("friend-requests") else page("friend-requests") {
                put("requests", JsonArray(emptyList()))
                put("pagination", JsonObject(getValue("pagination").jsonObject + mapOf(
                    "page" to JsonPrimitive(2), "returned" to JsonPrimitive(0))))
            }
            respond(body, headers = jsonHeaders)
        }.use { api ->
            val requests = api.home.spacecp.friend.get(FriendRequestQuery()).successValue()
            assertEquals(hash, requests.formHash)
            assertNull(requests.copy().formHash)
            assertFalse(hash.value in Json.encodeToString(requests))
            assertEquals(20, requests.pagination.pageSize)
            assertEquals("Reading", requests.friendGroups[1].name)
            val row = requests.requests.single()
            assertEquals(target.userId, row.user.uid)
            assertEquals("Fixture request", row.note)
            assertEquals(1798460279L, row.timeCreate.epoch)
            assertFalse(row.note in requests.toString() || row.note in row.toString())
            val second = api.home.spacecp.friend.get(FriendRequestQuery(2)).successValue()
            assertEquals(2, second.pagination.page)
            assertTrue(second.requests.isEmpty())
        }
        assertEquals(2, pageNumber)
    }

    @Test
    fun onlyTheRequestedFormAndRealBooleanGrantsAreUsable(): Unit = runBlocking {
        val query = AddFriendQuery(target.userId)
        fixture { respond(page("friend-requests") { remove("formhash") }, headers = jsonHeaders) }.use { api ->
            assertIs<YamiboResult.Failure>(api.home.spacecp.friend.get(FriendRequestQuery()))
        }
        fixture { respond(page("friend-form"), headers = jsonHeaders) }.use { api ->
            assertIs<YamiboResult.Failure>(api.home.spacecp.friend.get(AddFriendQuery(UserId(5))))
        }
        fixture {
            respond(page("friend-form") { put("can_submit", JsonPrimitive("true")) }, headers = jsonHeaders)
        }.use { api ->
            assertIs<YamiboResult.Failure>(api.home.spacecp.friend.get(query))
        }
        fixture {
            respond(page("friend-form") {
                put("has_incoming_request", JsonPrimitive("true"))
                put("has_outgoing_request", JsonNull)
                put("can_submit", JsonPrimitive(false))
            }, headers = jsonHeaders)
        }.use { api ->
            val result = api.home.spacecp.friend.get(query).successValue()
            assertFalse(result.canSubmit)
            assertNull(result.hasIncomingRequest)
            assertNull(result.hasOutgoingRequest)
        }
        fixture { respond(page("friend-owner"), headers = jsonHeaders) }.use { api ->
            assertIs<YamiboResult.Failure>(api.home.space.friend.get(FriendQuery(FriendView.Blacklist)))
        }
    }

    @Test
    fun aGuestCannotUseAnotherSessionsRequestsOrFormHash(): Unit = runBlocking {
        fixture { request ->
            val name = if (request.url.parameters["op"] == "request") "friend-requests" else "friend-form"
            respond(page(name) {
                put("viewer", JsonObject(getValue("viewer").jsonObject + mapOf(
                    "uid" to JsonPrimitive(0), "is_logged_in" to JsonPrimitive(false),
                )))
            }, headers = jsonHeaders)
        }.use { api ->
            val friend = api.home.spacecp.friend
            assertIs<YamiboResult.Failure>(friend.get(FriendRequestQuery()))
            assertIs<YamiboResult.Failure>(friend.get(AddFriendQuery(target.userId)))
        }
    }

    @Test
    fun sendAndAcceptUseDistinctButtonsAndNeverChangeIntentOnAStaleResponse(): Unit = runBlocking {
        val query = AddFriendQuery(target.userId)
        val send = AddFriendPayload(hash, "Test + &", 2)
        var calls = 0
        fixture { request ->
            request.url.parameters.assertFields(*cp, "op" to "add", "uid" to "3")
            val accepted = changed("add_friend", gid = 1, code = "friends_add")
            val body = when (++calls) {
                1, 3 -> {
                    request.formFields().assertFields(form, "gid" to "2", "addsubmit" to "true", "note" to "Test + &")
                    if (calls == 1) changed("add_friend", gid = 2, code = "request_has_been_sent") else accepted
                }
                2 -> {
                    request.formFields().assertFields(form, "gid" to "1", "add2submit" to "true")
                    accepted
                }
                else -> fail("Unexpected replay")
            }
            respond(body, headers = jsonHeaders)
        }.use { api ->
            val friend = api.home.spacecp.friend
            assertEquals(2, friend.post(query, send).successValue().groupId)
            val accept = send.copy(groupId = 1, submitField = FriendSubmitField.Accept)
            assertEquals(1, friend.post(query, accept).successValue().groupId)
            assertIs<YamiboResult.Failure>(friend.post(query, send))
        }
        assertEquals(3, calls)
    }

    @Test
    fun declineAndUnfriendBindExactlyOneUidAndAnExplicitRelation(): Unit = runBlocking {
        var calls = 0
        fixture { request ->
            assertEquals(HttpMethod.Post, request.method)
            request.url.parameters.assertFields(*cp, "op" to "ignore", "uid" to "3")
            val relation = if (++calls == 2) "friend" else "request"
            request.formFields().assertFields(form, "friendsubmit" to "true", "relation" to relation)
            when (calls) {
                1 -> respond(changed("decline_friend_request"), headers = jsonHeaders)
                2 -> respond(changed("remove_friend"), headers = jsonHeaders)
                3 -> respond("""{"success":false,"api_version":"1.0","error":{"code":"friend_relation_changed","message":"refresh"}}""",
                    HttpStatusCode.Conflict, jsonHeaders)
                else -> fail("A declined request must never fall back to removing a friend")
            }
        }.use { api ->
            val friend = api.home.spacecp.friend
            assertEquals("decline_friend_request", friend.decline(target, action).successValue().operation)
            assertEquals("remove_friend", friend.remove(target, action).successValue().operation)
            val failed = assertIs<YamiboResult.ApiFailure>(friend.decline(target, action))
            assertEquals("friend_relation_changed", failed.code)
            assertEquals(409, failed.statusCode)
        }
        assertEquals(3, calls)
    }

    @Test
    fun aDifferentRelationshipOrMemberCannotAcknowledgeAWrite(): Unit = runBlocking {
        val responses = listOf(
            changed("remove_friend"), changed("decline_friend_request"), changed("unblock_user", uid = 4),
            changed("block_user", uid = 0), changed("edit_friend_note", values = """{"uid":4,"note":"example"}"""),
        )
        var calls = 0
        fixture { respond(responses[calls++], headers = jsonHeaders) }.use { api ->
            val friend = api.home.spacecp.friend
            assertIs<YamiboResult.Failure>(friend.decline(target, action))
            assertIs<YamiboResult.Failure>(friend.remove(target, action))
            assertIs<YamiboResult.Failure>(friend.unblock(target, action))
            assertIs<YamiboResult.Failure>(friend.block(BlockUserPayload(hash, "example")))
            assertIs<YamiboResult.Failure>(friend.editNote(target, EditFriendNotePayload(hash, "example")))
        }
        assertEquals(responses.size, calls)
    }

    @Test
    fun acceptingARequestRejectsAConflictingGroupButAllowsALegacyMissingGroup(): Unit = runBlocking {
        val accept = AddFriendPayload(hash, groupId = 1, submitField = FriendSubmitField.Accept)
        var sends = 0
        fixture { request ->
            request.formFields().assertFields(form, "gid" to "1", "add2submit" to "true")
            val group = if (++sends == 1) null else 2
            respond(changed("add_friend", gid = group, code = "friends_add"), headers = jsonHeaders)
        }.use { api ->
            val friend = api.home.spacecp.friend
            val query = AddFriendQuery(target.userId)
            assertNull(friend.post(query, accept).successValue().groupId)
            assertIs<YamiboResult.Failure>(friend.post(query, accept))
        }
        assertEquals(2, sends)
    }

    @Test
    fun changingTheGroupDoesNotClearTheNoteAndEmptyNoteDoesNotResetTheGroup(): Unit = runBlocking {
        var calls = 0
        fixture { request ->
            if (++calls == 1) {
                request.url.parameters.assertFields(*cp, "op" to "changegroup", "uid" to "3")
                request.formFields().assertFields(form, "changegroupsubmit" to "true", "group" to "0")
                respond(changed("change_friend_group", gid = 0, values = """{"gid":0}"""), headers = jsonHeaders)
            } else {
                val note = if (calls == 2) "  編輯 + &  " else ""
                val stored = if (calls == 2) "編輯 + &amp;" else ""
                request.url.parameters.assertFields(*cp, "op" to "editnote", "uid" to "3")
                request.formFields().assertFields(form, "editnotesubmit" to "true", "note" to note)
                respond(changed("edit_friend_note", values = """{"uid":3,"note":"$stored"}"""), headers = jsonHeaders)
            }
        }.use { api ->
            val friend = api.home.spacecp.friend
            val changed = friend.changeGroup(target, ChangeFriendGroupPayload(hash, 0)).successValue()
            assertEquals(0, changed.groupId)
            assertNull(changed.note)
            val payload = EditFriendNotePayload(hash, "  編輯 + &  ")
            val edited = friend.editNote(target, payload).successValue()
            assertEquals("編輯 + &amp;", edited.note)
            assertFalse("編輯" in payload.toString() || "編輯" in edited.toString())
            assertNull(edited.groupId)
            assertEquals("", friend.editNote(target, payload.copy(note = "")).successValue().note)
        }
        assertEquals(3, calls)
    }

    @Test
    fun blockingUsesOnlyAUsernameAndUnblockingADeletedAccountUsesItsOriginalUid(): Unit = runBlocking {
        val missing = UserId(16_777_214)
        val list = page("friend-blacklist") {
            val row = getValue("users").jsonArray.single().jsonObject
            val deleted = buildJsonObject { put("uid", missing.value); put("username", "") }
            put("users", JsonArray(listOf(JsonObject(row + ("user" to deleted)), row)))
            put("pagination", JsonObject(getValue("pagination").jsonObject + mapOf(
                "returned" to JsonPrimitive(2), "total" to JsonPrimitive(2))))
        }
        var calls = 0
        fixture { request ->
            when (++calls) {
                1 -> {
                    request.url.parameters.assertFields(*cp, "op" to "blacklist")
                    request.formFields().assertFields(form, "blacklistsubmit" to "true", "username" to "會員+甲")
                    respond(changed("block_user"), headers = jsonHeaders)
                }
                2 -> {
                    request.url.parameters.assertFields(*space, "view" to "blacklist", "page" to "1")
                    respond(list, headers = jsonHeaders)
                }
                3 -> {
                    request.url.parameters.assertFields(*cp, "op" to "blacklist", "subop" to "delete", "uid" to "16777214")
                    request.formFields().assertFields(form, "blacklistsubmit" to "true")
                    respond(changed("unblock_user", missing.value), headers = jsonHeaders)
                }
                else -> fail("Unexpected friendship write")
            }
        }.use { api ->
            val friend = api.home.spacecp.friend
            assertEquals(target.userId, friend.block(BlockUserPayload(hash, "會員+甲")).successValue().userId)
            val blocked = api.home.space.friend.get(FriendQuery(FriendView.Blacklist)).successValue()
            assertNull(blocked.friendGroups)
            assertEquals(2, blocked.pagination.returned)
            val (deleted, live) = blocked.users
            assertEquals(missing, deleted.user.uid)
            assertEquals("", deleted.user.name)
            assertEquals(target.userId, live.user.uid)
            assertNull(live.groupId)
            assertFalse(live.canMessage || live.isOnline)
            val unblocked = friend.unblock(FriendTargetQuery(deleted.user.uid), FriendActionPayload(assertNotNull(blocked.formHash)))
            assertEquals(missing, unblocked.successValue().userId)
        }
        assertEquals(3, calls)
    }

    @Test
    fun missingTargetsAndImplicitNoteClearsAreRejectedBeforeSubmission() {
        assertFailsWith<IllegalArgumentException> { FriendRequestQuery(0) }
        assertFailsWith<IllegalArgumentException> { FriendTargetQuery(UserId(0)) }
        assertFailsWith<IllegalArgumentException> { FriendTargetQuery(UserId(16_777_216)) }
        assertFailsWith<IllegalArgumentException> { BlockUserPayload(hash, " ") }
        assertFailsWith<IllegalArgumentException> { EditFriendNotePayload(hash, "  ") }
        assertFailsWith<IllegalArgumentException> { ChangeFriendGroupPayload(hash, -1) }
        assertFailsWith<IllegalArgumentException> { AddFriendPayload(hash, groupId = 65536) }
    }
}
