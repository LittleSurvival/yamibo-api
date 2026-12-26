package io.github.littlesurvival.dto.payload

import io.github.littlesurvival.dto.value.AlbumCategoryId
import io.github.littlesurvival.dto.value.AlbumId
import io.github.littlesurvival.dto.value.FormHash

/** The client sends one file. Discuz validates its contents, size, and permissions. */
class UploadFile(val filename: String, bytes: ByteArray) {
    init {
        require(filename.isNotBlank() && filename != "." && filename != "..") { "A filename is required" }
        require(filename.none { it.isISOControl() || it == '/' || it == '\\' || it == '"' }) {
            "Filename must be a single name without control characters or quotes"
        }
        require(bytes.isNotEmpty()) { "The image is empty" }
    }

    internal val bytes = bytes.copyOf()
}

class UploadPayload(
    val formHash: FormHash,
    val file: UploadFile,
    val albumId: AlbumId? = null,
    val title: String? = null,
    val categoryId: AlbumCategoryId? = null,
) {
    init { require(formHash.value.isNotBlank()) }
}
