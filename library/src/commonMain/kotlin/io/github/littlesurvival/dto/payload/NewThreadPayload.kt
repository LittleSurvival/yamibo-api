package io.github.littlesurvival.dto.payload

import io.github.littlesurvival.dto.value.FormHash
import io.github.littlesurvival.dto.value.ForumFilterTypeId
import io.github.littlesurvival.dto.value.ThreadSortId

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
    /** Request a private draft only when the compose form explicitly allows saving. */
    val saveDraft: Boolean? = null,
    val isAnonymous: Boolean? = null,
    val hiddenReplies: Boolean? = null,
    val reverseOrder: Boolean? = null,
    val price: Int? = null,
    val threadSort: ThreadSortSelection? = null,
    val attachments: PostAttachmentChanges? = null,
) {
    init {
        require(formHash.value.isNotBlank() && subject.isNotBlank())
        require(poll != null || message.isNotBlank())
        require(typeId == null || typeId.value >= 0)
        require(readPermission == null || readPermission >= 0)
        require(price == null || price in 0..32767)
        require(poll == null || (price == null && threadSort == null)) {
            "Polls do not accept a thread price or structured sort"
        }
    }

    override fun toString(): String = "NewThreadPayload(****)"
}

/** A supported sort from the forum's compose form, independent of the thread type. */
data class ThreadSortSelection(
    val sortId: ThreadSortId,
    val fields: List<ThreadSortValue> = emptyList(),
) {
    init {
        require(sortId.value in 1..65535)
        // Ktor groups form parameters case-insensitively.
        require(fields.distinctBy { it.identifier.lowercase() }.size == fields.size)
    }

    override fun toString(): String = "ThreadSortSelection(sortId=$sortId)"
}

/** Values are scalar strings even for numbers and radio choices. Preserve "0" and empty text. */
data class ThreadSortValue(val identifier: String, val value: String) {
    init {
        require(fieldName.matches(identifier) && identifier.lowercase() !in reservedNames)
    }

    override fun toString(): String = "ThreadSortValue(****)"

    private companion object {
        val fieldName = Regex("[a-zA-Z][a-zA-Z0-9_]*")
        val reservedNames = setOf("tid", "fid", "dateline", "expiration")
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

    override fun toString(): String = "TextPoll(****)"
}
