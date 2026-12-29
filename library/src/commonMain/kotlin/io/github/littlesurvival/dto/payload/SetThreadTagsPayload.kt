package io.github.littlesurvival.dto.payload

import io.github.littlesurvival.dto.value.FormHash

/** Replace all tags. An explicitly empty list clears the thread's tags. */
class SetThreadTagsPayload(val formHash: FormHash, tags: List<String>) {
    val tags = tags.toList()

    init { require(formHash.value.isNotBlank()) }

    internal val field = encodeTagNames(this.tags)
}

/** Both thread and blog mutations use Discuz tag::update_field. */
internal fun encodeTagNames(tags: List<String>): String {
    // update_field replaces all links even when add_tag filters every submitted name.
    // X3.5 builds differ in whether they count characters or UTF-8 bytes.
    require(tags.distinct().size <= 5)
    require(tags.all(String::isSafeTag))

    // Discuz splits on spaces when the input contains no comma. Keep a single phrase intact.
    return tags.joinToString(
        separator = ",",
        postfix = if (tags.singleOrNull()?.any { it.isWhitespace() } == true) "," else "",
    )
}

private fun String.isSafeTag(): Boolean =
    length >= 2 && encodeToByteArray().size <= 20 && this == trim() &&
        all { it.isLetterOrDigit() || it == ' ' || it == '-' || it == '_' } && !hasLegacySeparator()

/** Discuz also replaces the GBK and Big5 comma byte pairs before parsing UTF-8 tags. */
private fun String.hasLegacySeparator(): Boolean {
    val bytes = encodeToByteArray()
    return (1 until bytes.size).any { i ->
        (bytes[i - 1] == 0xa3.toByte() && bytes[i] == 0xac.toByte()) ||
            (bytes[i - 1] == 0xa1.toByte() && bytes[i] == 0x41.toByte())
    }
}
