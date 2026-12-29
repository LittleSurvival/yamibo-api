package io.github.littlesurvival.rest.home.spacecp.profile

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.core.flatMapSuccess
import io.github.littlesurvival.dto.payload.ProfileFieldChange
import io.github.littlesurvival.dto.payload.UpdateProfilePayload
import io.github.littlesurvival.dto.query.EditProfileQuery
import io.github.littlesurvival.dto.response.ProfileFormResponse
import io.github.littlesurvival.dto.response.ProfileWriteResponse
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.codec.profileWriteSerializer
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters

/** Only the signed-in member can be edited. The public profile remains under home.space.profile. */
class ProfileMutationApi internal constructor(private val transport: RestTransport) {
    private val endpoint = route("home", "mod" to "spacecp", "ac" to "profile")

    suspend fun get(query: EditProfileQuery = EditProfileQuery()): YamiboResult<ProfileFormResponse> =
        transport.get(endpoint, ProfileFormResponse.serializer(), query.parameters()).flatMapSuccess { form ->
            if (!form.viewer.isMember) {
                YamiboResult.Failure("Unexpected guest profile form")
            } else if (query.group != null && form.groups.singleOrNull()?.section != query.group) {
                YamiboResult.Failure("Unexpected profile section")
            } else {
                YamiboResult.Success(form)
            }
        }

    suspend fun post(payload: UpdateProfilePayload): YamiboResult<ProfileWriteResponse> =
        post(EditProfileQuery(), payload)

    suspend fun post(query: EditProfileQuery, payload: UpdateProfilePayload): YamiboResult<ProfileWriteResponse> =
        transport.post(endpoint, profileWriteSerializer, query.parameters(), Parameters.build {
            append("formhash", payload.formHash.value)
            payload.fields.forEach { field ->
                val id = field.id.value
                when (field) {
                    is ProfileFieldChange.Text -> append(id, field.value)
                    is ProfileFieldChange.Multiple -> {
                        // An empty array disappears during PHP form parsing. Only a scalar clears the selection.
                        if (field.values.isEmpty()) append(id, "")
                        else field.values.forEach { append("$id[]", it) }
                    }
                }
            }
            payload.birthday?.let { date ->
                date.year?.let { append("birthyear", it.toString()) }
                date.month?.let { append("birthmonth", it.toString()) }
                date.day?.let { append("birthday", it.toString()) }
            }
            payload.privacy.forEach { append("privacy[${it.id.value}]", it.privacy.value.toString()) }
            payload.signature?.let { append("sightml", it) }
            payload.customStatus?.let { append("customstatus", it) }
            // PHP may discard the tail after max_input_vars. A partial patch must never pass validation.
            append("profilesubmit", "1")
        }).flatMapSuccess { result ->
            // Text can be queued for review. Every submitted privacy control is applied immediately.
            val requested = payload.privacy.map { "privacy[${it.id.value}]" }.toSet()
            val confirmed = result.updated.filter { it.startsWith("privacy[") }.toSet()
            if (confirmed == requested) YamiboResult.Success(result)
            else YamiboResult.Failure("Unexpected profile privacy changes. Refresh the profile.")
        }

    private fun EditProfileQuery.parameters() = Parameters.build { group?.let { append("op", it.value) } }
}
