package io.github.littlesurvival.dto.page

import io.github.littlesurvival.dto.model.ListPagination
import io.github.littlesurvival.dto.model.User
import io.github.littlesurvival.dto.model.Viewer
import io.github.littlesurvival.dto.value.PollOptionId
import io.github.littlesurvival.dto.value.ThreadId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class VotersPage(
    val viewer: Viewer,
    val tid: ThreadId,
    @SerialName("poll_options") val pollOptions: List<VoterPollOption>,
    @SerialName("selected_polloptionid") val selectedPollOptionId: PollOptionId,
    val pagination: ListPagination,
    val voters: List<User>,
)

@Serializable
data class VoterPollOption(
    @SerialName("polloptionid") val id: PollOptionId,
    val name: String,
    @SerialName("name_html") val nameHtml: String,
    val votes: Int,
)
