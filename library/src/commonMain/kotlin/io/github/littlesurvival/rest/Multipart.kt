package io.github.littlesurvival.rest

import io.github.littlesurvival.dto.payload.UploadFile
import io.github.littlesurvival.dto.value.FormHash
import io.ktor.client.request.forms.FormBuilder
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders

/** All native single-file uploads use the same field name and raw octets. */
internal fun uploadMultipart(
    file: UploadFile,
    formHash: FormHash,
    fields: FormBuilder.() -> Unit = {},
): MultiPartFormDataContent = MultiPartFormDataContent(formData {
    append("formhash", formHash.value)
    fields()
    append(
        "Filedata",
        file.bytes,
        Headers.build {
            append(HttpHeaders.ContentType, ContentType.Application.OctetStream.toString())
            append(HttpHeaders.ContentDisposition, "filename=\"${file.filename}\"")
        },
    )
})
