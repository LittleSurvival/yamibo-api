package io.github.littlesurvival.dto.model

import io.github.littlesurvival.dto.value.TagId
import kotlin.jvm.JvmInline
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
@JvmInline
value class Tags(val value: List<TagValue>)

@Serializable
data class TagValue(@SerialName("tagid") val id: TagId, @SerialName("tagname") val name: String)
