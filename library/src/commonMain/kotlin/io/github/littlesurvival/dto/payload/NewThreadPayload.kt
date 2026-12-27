package io.github.littlesurvival.dto.payload

import io.github.littlesurvival.dto.value.FormHash
import io.github.littlesurvival.dto.value.ForumFilterTypeId

data class NewThreadPayload(
    val formHash: FormHash,
    val subject: String,
    val message: String,
    val typeId: ForumFilterTypeId? = null,
    val readPermission: Int? = null,
    val useSignature: Boolean = false,
    val verification: PostVerification? = null,
    val poll: TextPoll? = null,
    /** Native Discuz tag text, sent in a single form field. */
    val tags: String? = null,
    val allowNoticeAuthor: Boolean? = null,
    val bbCodeOff: Boolean? = null,
    val smileyOff: Boolean? = null,
    val parseUrlOff: Boolean? = null,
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
