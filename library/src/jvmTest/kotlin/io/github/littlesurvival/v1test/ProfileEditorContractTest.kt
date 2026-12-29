package io.github.littlesurvival.v1test

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.model.ProfileFieldType
import io.github.littlesurvival.dto.model.ProfileFieldValue
import io.github.littlesurvival.dto.model.ProfilePrivacy
import io.github.littlesurvival.dto.model.ProfileSection
import io.github.littlesurvival.dto.payload.ProfileBirthdayChange
import io.github.littlesurvival.dto.payload.ProfileFieldChange
import io.github.littlesurvival.dto.payload.ProfilePrivacyChange
import io.github.littlesurvival.dto.payload.UpdateProfilePayload
import io.github.littlesurvival.dto.query.EditProfileQuery
import io.github.littlesurvival.dto.response.ProfileFormResponse
import io.github.littlesurvival.dto.value.ProfileFieldId
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.*
import kotlin.test.*

/** spacecp/profile fixtures with synthetic values and runtime-only credentials. */
class ProfileEditorContractTest {
    private val hash = testHash()
    private val route = arrayOf("mod" to "spacecp", "ac" to "profile")
    private val submit = arrayOf("formhash" to hash.value, "profilesubmit" to "1")

    private fun document(name: String = "profile-editor", change: MutableMap<String, JsonElement>.() -> Unit = {}): String {
        val doc = Json.parseToJsonElement(saved(name)).jsonObject
        val data = doc.getValue("data").jsonObject.toMutableMap()
        if (name == "profile-editor") data["formhash"] = JsonPrimitive(hash.value)
        data.change()
        return JsonObject(doc + ("data" to JsonObject(data))).toString()
    }

    @Test
    fun publishedProfileValuesKeepTheirTypesAndTheEditorNeverUsesRenderedHtml(): Unit = runBlocking {
        fixture { request ->
            assertEquals(HttpMethod.Get, request.method)
            assertEquals("/bbs/source/plugin/yami_restful_api/v1/home.php", request.url.encodedPath)
            if (request.url.parameters["mod"] == "space") {
                request.url.parameters.assertFields("mod" to "space", "do" to "profile")
                respond(document("profile") {
                    put("user", JsonObject(getValue("user").jsonObject + ("signature_html" to JsonPrimitive("<b>Example</b>"))))
                }, headers = jsonHeaders)
            } else {
                request.url.parameters.assertFields(*route)
                respond(document(), headers = jsonHeaders)
            }
        }.use { api ->
            val result = api.home.spacecp.profile.get()
            val form = result.successValue()
            assertTrue(form.formHash == hash)
            assertEquals(ProfileSection.entries.toList(), form.groups.map { it.section })
            val fields = form.fields.associateBy { it.id }
            val gender = fields.getValue(ProfileFieldId.Gender)
            assertEquals(ProfileFieldType.Select, gender.type)
            assertEquals("0", assertIs<ProfileFieldValue.Text>(gender.value).text)
            val birthday = fields.getValue(ProfileFieldId.Birthday)
            assertEquals(ProfileFieldValue.Date(2000, 2, 29), birthday.value)
            val choices = fields.getValue(ProfileFieldId.Field3)
            assertTrue(assertIs<ProfileFieldValue.Multiple>(choices.value).values.isEmpty())
            assertEquals(listOf("red", "blue", "green"), choices.choices)
            assertEquals(2, choices.size)
            assertEquals(true, fields.getValue(ProfileFieldId.Field1).required)
            assertEquals(true, fields.getValue(ProfileFieldId.Field4).readOnly)
            val review = fields.getValue(ProfileFieldId.Field2)
            assertEquals(true, review.needsVerification)
            assertEquals(true, review.pending)
            assertEquals("Published", assertIs<ProfileFieldValue.Text>(review.value).text)
            val bio = fields.getValue(ProfileFieldId.Bio)
            assertEquals(ProfilePrivacy.Private, bio.privacy)
            assertEquals(true, bio.invisible)
            assertEquals(false, bio.readOnly)
            assertEquals("Text & <example>", assertIs<ProfileFieldValue.Text>(bio.value).text)
            assertEquals(ProfilePrivacy.Public, fields.getValue(ProfileFieldId.Interest).privacy)
            assertEquals("[b]Example[/b]", form.signatureRaw)
            assertEquals("Example title", form.customStatus)
            val signature = assertNotNull(form.signature)
            assertEquals(100, signature.maxSize)
            assertEquals(true, signature.allowBbCode)
            assertEquals(false, signature.allowImageCode)
            assertEquals("<b>Example</b>", api.home.space.profile.get().successValue().profile.signatureHtml)
            assertFalse(result.message().contains(hash.value) || result.message().contains("Example"))
            assertEquals(form, Json.decodeFromString<ProfileFormResponse>(Json.encodeToString(form)))
        }
    }

    @Test
    fun guestResponsesCannotExposePrivateFieldsOrAnEditorToken(): Unit = runBlocking {
        for (viewer in listOf(mapOf("uid" to JsonPrimitive(0)), mapOf("is_logged_in" to JsonPrimitive(false)),
            mapOf("is_logged_in" to JsonPrimitive("true")))) {
            val response = document { put("viewer", JsonObject(getValue("viewer").jsonObject + viewer)) }
            fixture { respond(response, headers = jsonHeaders) }.use { api ->
                val rejected = assertIs<YamiboResult.Failure>(api.home.spacecp.profile.get())
                assertFalse(hash.value in rejected.message())
            }
        }
    }

    @Test
    fun siteDefinedRadioAndListValuesPreserveStringChoicesAndTheirOrder(): Unit = runBlocking {
        val response = document {
            val fields = getValue("fields").jsonArray.associateBy { it.jsonObject.getValue("id").jsonPrimitive.content }
            val radio = fields.getValue("field1").jsonObject + mapOf(
                "type" to JsonPrimitive("radio"), "choices" to JsonArray(listOf(JsonPrimitive("0"), JsonPrimitive("1"))),
                "value" to JsonPrimitive("0"),
            )
            val list = fields.getValue("field3").jsonObject + mapOf(
                "type" to JsonPrimitive("list"), "value" to JsonArray(listOf(JsonPrimitive("blue"), JsonPrimitive("red"))),
            )
            put("fields", JsonArray(listOf(JsonObject(radio), JsonObject(list))))
        }
        fixture { respond(response, headers = jsonHeaders) }.use { api ->
            val form = api.home.spacecp.profile.get().successValue()
            assertEquals("0", assertIs<ProfileFieldValue.Text>(form.fields.first().value).text)
            assertEquals(listOf("blue", "red"), assertIs<ProfileFieldValue.Multiple>(form.fields.last().value).values)
            assertEquals(form, Json.decodeFromString<ProfileFormResponse>(Json.encodeToString(form)))
        }
    }

    @Test
    fun selectedGroupsStayInTheQueryAndCanOmitSignatureAndTitle(): Unit = runBlocking {
        val sections = listOf(ProfileSection.Base to "base", ProfileSection.Contact to "contact",
            ProfileSection.Education to "edu", ProfileSection.Work to "work", ProfileSection.Info to "info")
        for ((section, op) in sections) {
            val query = EditProfileQuery(section)
            fixture { request ->
                request.url.parameters.assertFields(*route, "op" to op)
                if (request.method == HttpMethod.Get) {
                    respond(document {
                        put("groups", JsonArray(getValue("groups").jsonArray.filter { it.jsonObject["op"] == JsonPrimitive(op) }))
                        put("fields", JsonArray(getValue("fields").jsonArray.filter { it.jsonObject["group"] == JsonPrimitive(op) }))
                        put("signature_raw", JsonNull)
                        put("signature", JsonNull)
                        put("customstatus", JsonNull)
                    }, headers = jsonHeaders)
                } else {
                    request.formFields().assertFields(*submit, "education" to "本科")
                    respond(document("profile-updated") {
                        put("identifiers", buildJsonObject { put("op", op) })
                        put("updated", JsonArray(listOf(JsonPrimitive("education"))))
                        put("pending", JsonArray(emptyList()))
                    }, headers = jsonHeaders)
                }
            }.use { api ->
                val endpoint = api.home.spacecp.profile
                val form = endpoint.get(query).successValue()
                assertEquals(section, form.groups.single().section)
                assertTrue(form.fields.all { it.group == section })
                assertNull(form.signatureRaw)
                assertNull(form.signature)
                assertNull(form.customStatus)
                if (section == ProfileSection.Education) {
                    val payload = UpdateProfilePayload(form.formHash, listOf(ProfileFieldChange.Text(ProfileFieldId.Education, "本科")))
                    val result = endpoint.post(query, payload).successValue()
                    assertEquals(section, result.group)
                    assertEquals(listOf("education"), result.updated)
                    assertTrue(result.pending.isEmpty())
                }
            }
        }
        fixture { respond(document(), headers = jsonHeaders) }.use { api ->
            assertIs<YamiboResult.Failure>(api.home.spacecp.profile.get(EditProfileQuery(ProfileSection.Base)))
        }
    }

    @Test
    fun unknownFlagsDoNotBecomeGrantsAndUnexpectedValueShapesAreRejected(): Unit = runBlocking {
        val malformed = JsonPrimitive("true")
        val unknown = document {
            put("signature", JsonObject(getValue("signature").jsonObject + mapOf(
                "allow_bbcode" to malformed, "allow_imgcode" to JsonNull,
            )))
            val field = getValue("fields").jsonArray.first().jsonObject
            put("fields", JsonArray(listOf(JsonObject((field - "readonly") + mapOf(
                "pending" to malformed, "privacy" to JsonPrimitive(2), "invisible" to JsonNull,
            )))))
        }
        fixture { respond(unknown, headers = jsonHeaders) }.use { api ->
            val form = api.home.spacecp.profile.get().successValue()
            val field = form.fields.single()
            assertNull(field.readOnly)
            assertNull(field.pending)
            assertNull(field.privacy)
            assertEquals(2, field.privacyCode)
            assertNull(field.invisible)
            assertNull(form.signature?.allowBbCode)
            assertNull(form.signature?.allowImageCode)
        }
        for (invalid in listOf(JsonPrimitive(0), JsonArray(emptyList()), JsonNull)) {
            val response = document {
                val field = getValue("fields").jsonArray.first().jsonObject
                put("fields", JsonArray(listOf(JsonObject(field + ("value" to invalid)))))
            }
            fixture { respond(response, headers = jsonHeaders) }.use { api ->
                assertIs<YamiboResult.Failure>(api.home.spacecp.profile.get())
            }
        }
    }

    @Test
    fun changesMatchNativeFieldsAndReportOnlyThisSubmissionsPendingKeys(): Unit = runBlocking {
        val selected = mutableListOf("red", "blue")
        val changes = mutableListOf(
            ProfileFieldChange.Text(ProfileFieldId.Bio, "Updated & <text> +"),
            ProfileFieldChange.Text(ProfileFieldId.Field1, "OK12"),
            ProfileFieldChange.Multiple(ProfileFieldId.Field3, selected),
            ProfileFieldChange.Text(ProfileFieldId.Field5, "Review"),
        )
        val payload = UpdateProfilePayload(hash, changes, birthday = ProfileBirthdayChange(year = 2004),
            privacy = listOf(ProfilePrivacyChange(ProfileFieldId.Interest, ProfilePrivacy.Private)),
            signature = "[b]Fresh[/b]")
        selected.clear()
        changes.clear()
        fixture { request ->
            assertEquals(HttpMethod.Post, request.method)
            assertEquals("/bbs/source/plugin/yami_restful_api/v1/home.php", request.url.encodedPath)
            request.url.parameters.assertFields(*route)
            request.formFields().assertFields(*submit, "sightml" to "[b]Fresh[/b]", "bio" to "Updated & <text> +",
                "field1" to "OK12", "field3[]" to "red", "field3[]" to "blue", "field5" to "Review",
                "privacy[interest]" to "3", "birthyear" to "2004")
            respond(saved("profile-updated"), headers = jsonHeaders)
        }.use { api ->
            val result = api.home.spacecp.profile.post(payload).successValue()
            assertEquals(listOf("sightml", "bio", "field1", "field3", "birthyear", "privacy[interest]"), result.updated)
            assertEquals(listOf("field5"), result.pending)
            assertNull(result.group)
            assertFalse(payload.toString().contains("Fresh") || payload.toString().contains(hash.value))
        }
    }

    @Test
    fun aTextUpdateDoesNotConfirmOmittedOrUnrelatedPrivacyChanges(): Unit = runBlocking {
        val payload = UpdateProfilePayload(hash, fields = listOf(ProfileFieldChange.Text(ProfileFieldId.Bio, "example")),
            privacy = listOf(ProfilePrivacyChange(ProfileFieldId.Bio, ProfilePrivacy.Private)))
        for (updated in listOf(listOf("bio"), listOf("bio", "privacy[interest]"),
            listOf("bio", "privacy[bio]", "privacy[interest]"))) {
            var sends = 0
            fixture { request ->
                sends++
                request.formFields().assertFields(*submit, "bio" to "example", "privacy[bio]" to "3")
                respond(document("profile-updated") {
                    put("updated", JsonArray(updated.map(::JsonPrimitive)))
                    put("pending", JsonArray(emptyList()))
                }, headers = jsonHeaders)
            }.use { api -> assertIs<YamiboResult.Failure>(api.home.spacecp.profile.post(payload)) }
            assertEquals(1, sends)
        }
    }

    @Test
    fun explicitClearsUseScalarEmptyFieldsAndPreserveOmittedBirthComponents(): Unit = runBlocking {
        var calls = 0
        fixture { request ->
            request.url.parameters.assertFields(*route)
            val fields = request.formFields()
            when (++calls) {
                1 -> fields.assertFields(*submit, "customstatus" to "稱號 + &")
                2 -> fields.assertFields(*submit, "bio" to "", "gender" to "0", "field3" to "", "sightml" to "",
                    "customstatus" to "", "privacy[bio]" to "1", "privacy[birthday]" to "0")
                3 -> fields.assertFields(*submit, "birthmonth" to "2")
                4 -> fields.assertFields(*submit, "birthday" to "29")
                5 -> fields.assertFields(*submit, "birthyear" to "0", "birthmonth" to "0", "birthday" to "0")
                else -> fail("Unexpected profile submission")
            }
            respond(document("profile-updated") {
                val changed = fields.names() - setOf("formhash", "profilesubmit")
                put("updated", JsonArray(changed.map(::JsonPrimitive)))
                put("pending", JsonArray(emptyList()))
            }, headers = jsonHeaders)
        }.use { api ->
            val endpoint = api.home.spacecp.profile
            endpoint.post(UpdateProfilePayload(hash, customStatus = "稱號 + &")).successValue()
            val fields = listOf(ProfileFieldChange.Text(ProfileFieldId.Bio, ""),
                ProfileFieldChange.Text(ProfileFieldId.Gender, "0"), ProfileFieldChange.Multiple(ProfileFieldId.Field3, emptyList()))
            val privacy = listOf(ProfilePrivacyChange(ProfileFieldId.Bio, ProfilePrivacy.Friends),
                ProfilePrivacyChange(ProfileFieldId.Birthday, ProfilePrivacy.Public))
            endpoint.post(UpdateProfilePayload(hash, fields, privacy = privacy, signature = "", customStatus = "")).successValue()
            for (date in listOf(ProfileBirthdayChange(month = 2), ProfileBirthdayChange(day = 29), ProfileBirthdayChange(0, 0, 0))) {
                endpoint.post(UpdateProfilePayload(hash, birthday = date)).successValue()
            }
            assertEquals(5, calls)
        }
    }

    @Test
    fun pendingDateConflictReturnsOnceWithoutResubmittingOrDroppingOtherChanges(): Unit = runBlocking {
        var calls = 0
        fixture { request ->
            calls++
            request.formFields().assertFields(*submit, "birthmonth" to "1", "birthday" to "31", "customstatus" to "Title")
            respond("""{"success":false,"api_version":"1.0","error":{"code":"profile_conflict",
                "message":"Cannot preserve existing profile settings"}}""", HttpStatusCode.Conflict, jsonHeaders)
        }.use { api ->
            val payload = UpdateProfilePayload(hash, birthday = ProfileBirthdayChange(month = 1, day = 31), customStatus = "Title")
            val failure = assertIs<YamiboResult.ApiFailure>(api.home.spacecp.profile.post(payload))
            assertEquals(409, failure.statusCode)
            assertEquals("profile_conflict", failure.code)
            assertEquals(1, calls)
        }
    }

    @Test
    fun truncatedMultiSelectCannotSubmitTextWithoutItsPrivacySetting(): Unit = runBlocking {
        val choices = List(1100) { "choice$it" }
        val payload = UpdateProfilePayload(hash, fields = listOf(
            ProfileFieldChange.Text(ProfileFieldId.Bio, "sample"),
            ProfileFieldChange.Multiple(ProfileFieldId.Field3, choices),
        ), privacy = listOf(ProfilePrivacyChange(ProfileFieldId.Bio, ProfilePrivacy.Private)))
        fixture { request ->
            val encoded = assertIs<OutgoingContent.ByteArrayContent>(request.body).bytes().decodeToString()
            val parts = encoded.split('&')
            // PHP would accept the first 1000 fields as a complete patch if the flag came first.
            assertTrue(parts.take(1000).any { it.startsWith("bio=") })
            assertTrue(parts.take(1000).none { it.startsWith("profilesubmit=") || it.startsWith("privacy") })
            assertTrue(parts.count { it.startsWith("profilesubmit=") } == 1)
            assertTrue(parts.last() == "profilesubmit=1")
            assertTrue(parts[parts.lastIndex - 1].startsWith("privacy") && parts[parts.lastIndex - 1].endsWith("=3"))
            respond("""{"success":false,"api_version":"1.0","error":{"code":"invalid_profile","message":"invalid"}}""",
                HttpStatusCode.BadRequest, jsonHeaders)
        }.use { api ->
            assertIs<YamiboResult.ApiFailure>(api.home.spacecp.profile.post(payload))
        }
    }

    @Test
    fun invalidOrAmbiguousChangesAreRejectedBeforeEncoding() {
        val text = ProfileFieldChange.Text(ProfileFieldId.Bio, "text")
        val level = ProfilePrivacyChange(ProfileFieldId.Bio, ProfilePrivacy.Private)
        assertFailsWith<IllegalArgumentException> { UpdateProfilePayload(hash) }
        assertFailsWith<IllegalArgumentException> { UpdateProfilePayload(hash, listOf(text, text)) }
        assertFailsWith<IllegalArgumentException> { UpdateProfilePayload(hash, privacy = listOf(level, level)) }
        assertFailsWith<IllegalArgumentException> { UpdateProfilePayload(hash, signature = "bad\u0000input") }
        assertFailsWith<IllegalArgumentException> { UpdateProfilePayload(hash, signature = " \r\n") }
        assertFailsWith<IllegalArgumentException> { UpdateProfilePayload(hash, customStatus = " ") }
        assertFailsWith<IllegalArgumentException> { ProfileFieldChange.Text(ProfileFieldId.Bio, " \t") }
        assertFailsWith<IllegalArgumentException> { ProfileFieldChange.Multiple(ProfileFieldId.Field3, listOf("a", "a")) }
        assertFailsWith<IllegalArgumentException> { ProfileFieldChange.Text(ProfileFieldId.Birthday, "1") }
        assertFailsWith<IllegalArgumentException> { ProfileFieldChange.Text(ProfileFieldId.Gender, "8") }
        assertFailsWith<IllegalArgumentException> { ProfileBirthdayChange() }
        assertFailsWith<IllegalArgumentException> { ProfileBirthdayChange(2001, 2, 29) }
        assertFailsWith<IllegalArgumentException> { ProfileBirthdayChange(month = 4, day = 31) }
        assertFailsWith<IllegalArgumentException> { ProfileBirthdayChange(month = 0, day = 1) }
        ProfileBirthdayChange(2000, 2, 29)
        ProfileBirthdayChange(month = 2, day = 29)
    }
}
