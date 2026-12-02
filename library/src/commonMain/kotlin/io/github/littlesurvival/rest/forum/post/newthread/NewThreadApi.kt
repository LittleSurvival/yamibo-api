package io.github.littlesurvival.rest.forum.post.newthread

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.value.FormHash
import io.github.littlesurvival.dto.value.ForumFilterTypeId
import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.forum.post.PostMutationResponse
import io.github.littlesurvival.rest.forum.post.PostVerification
import io.github.littlesurvival.rest.forum.post.verification
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters

class NewThreadApi internal constructor(private val transport: RestTransport) {
    private val route = route("forum", "mod" to "post", "action" to "newthread")

    suspend fun get(forumId: ForumId, poll: Boolean = false): YamiboResult<NewThreadComposeResponse> =
        transport.get(route, NewThreadComposeResponse.serializer(), query(forumId, poll))

    suspend fun post(forumId: ForumId, request: NewThreadRequest): YamiboResult<PostMutationResponse> =
        transport.post(route, PostMutationResponse.serializer(), query(forumId, request.poll != null), Parameters.build {
            append("formhash", request.formHash.value)
            append("subject", request.subject)
            append("message", request.message)
            append("usesig", if (request.useSignature) "1" else "0")
            request.typeId?.let { append("typeid", it.value.toString()) }
            request.readPermission?.let { append("readperm", it.toString()) }
            verification(request.verification)
            request.poll?.let { poll ->
                poll.options.forEach { append("polloption[]", it) }
                append("maxchoices", poll.maxChoices.toString())
                append("expiration", poll.expirationDays.toString())
                append("visibilitypoll", if (poll.resultsAfterVoting) "1" else "0")
                append("overt", if (poll.publicVoters) "1" else "0")
            }
        })

    private fun query(forumId: ForumId, poll: Boolean) = Parameters.build {
        require(forumId.value > 0)
        append("fid", forumId.value.toString())
        append("special", if (poll) "1" else "0")
    }
}

data class NewThreadRequest(
    val formHash: FormHash,
    val subject: String,
    val message: String,
    val typeId: ForumFilterTypeId? = null,
    val readPermission: Int? = null,
    val useSignature: Boolean = false,
    val verification: PostVerification = PostVerification(),
    val poll: TextPoll? = null,
) {
    init {
        require(formHash.value.isNotBlank() && subject.isNotBlank())
        require(poll != null || message.isNotBlank())
        require(typeId == null || typeId.value >= 0)
        require(readPermission == null || readPermission >= 0)
    }
}

data class TextPoll(
    val options: List<String>,
    val maxChoices: Int = 1,
    val expirationDays: Int = 0,
    val resultsAfterVoting: Boolean = false,
    val publicVoters: Boolean = false,
) {
    init {
        require(options.size >= 2 && options.none { it.isBlank() })
        require(maxChoices in 0..options.size && expirationDays >= 0)
    }
}
