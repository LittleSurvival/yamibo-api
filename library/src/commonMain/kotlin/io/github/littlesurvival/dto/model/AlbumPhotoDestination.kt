package io.github.littlesurvival.dto.model

import io.github.littlesurvival.dto.value.AlbumId
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

/** The caller must choose what happens to every photo when removing a named album. */
@Serializable(with = AlbumPhotoDestinationSerializer::class)
sealed interface AlbumPhotoDestination {
    data object DeletePhotos : AlbumPhotoDestination

    /** AlbumId(0) retains the photos in the default album. */
    data class MoveTo(val albumId: AlbumId) : AlbumPhotoDestination {
        init { require(albumId.value <= 16_777_215) }
    }
}

internal val AlbumPhotoDestination.wireValue: Int
    get() = when (this) {
        AlbumPhotoDestination.DeletePhotos -> -1
        is AlbumPhotoDestination.MoveTo -> albumId.value
    }

internal object AlbumPhotoDestinationSerializer : KSerializer<AlbumPhotoDestination> {
    override val descriptor = Int.serializer().descriptor

    override fun deserialize(decoder: Decoder): AlbumPhotoDestination = when (val id = decoder.decodeInt()) {
        -1 -> AlbumPhotoDestination.DeletePhotos
        else -> AlbumPhotoDestination.MoveTo(AlbumId(id))
    }

    override fun serialize(encoder: Encoder, value: AlbumPhotoDestination) = encoder.encodeInt(value.wireValue)
}
