package io.github.littlesurvival.dto.payload

import io.github.littlesurvival.dto.value.FormHash

/** Pixel coordinates from the decoded image's top left. Discuz checks bounds against that source. */
data class AvatarCrop(val x: Int, val y: Int, val width: Int, val height: Int) {
    init {
        require(x in 0..99_999_999 && y in 0..99_999_999)
        require(width in 1..99_999_999 && height in 1..99_999_999)
    }
}

/** Null [crop] sends only the original file and the form credential. */
class AvatarUploadPayload(val formHash: FormHash, val file: UploadFile, val crop: AvatarCrop? = null) {
    init { require(formHash.value.isNotBlank()) }
}

/** Removes the current member's three ordinary avatars, leaving real-person variants untouched. */
data class DeleteAvatarPayload(val formHash: FormHash) {
    init { require(formHash.value.isNotBlank()) }
}
