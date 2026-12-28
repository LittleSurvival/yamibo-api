package io.github.littlesurvival.v1test

import io.github.littlesurvival.dto.query.ForumImageType
import io.github.littlesurvival.dto.value.AttachmentId
import io.ktor.http.Url
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.test.fail

class ForumAttachmentUrlTest {
    private val aid = AttachmentId(73)

    @Test
    fun downloadAndOriginalUrlsKeepThePluginPathAndOnlyExplicitFlags() {
        fixture { fail("Building an attachment URL must not download the file") }.use { api ->
            val files = api.forum.attachment
            checkUrl(files.url(aid), "attachment")
            checkUrl(files.url(aid, noThumb = true, noUpdate = true), "attachment",
                "nothumb" to "1", "noupdate" to "1")
            checkUrl(files.url(aid, noUpdate = false), "attachment", "noupdate" to "0")
            checkUrl(files.url(aid, noThumb = false), "attachment", "nothumb" to "0")
        }
    }

    @Test
    fun thumbnailModesPreserveTheOldUrlsAndAllowOnlyNativeSelectors() {
        fixture { fail("Building an image URL must not fetch it") }.use { api ->
            val images = api.forum.image
            val original: (AttachmentId, Int, Int) -> String = images::url
            checkUrl(images.url(aid), "image", "size" to "300x300")
            checkUrl(original(aid, 0, 0), "image", "size" to "0x0")
            checkUrl(images.url(aid, noCache = true), "image", "size" to "300x300", "nocache" to "1")
            for (mode in ForumImageType.entries) {
                val wire = when (mode) {
                    ForumImageType.FixWr -> "fixwr"
                    ForumImageType.FixNone -> "fixnone"
                }
                checkUrl(images.url(aid, 4096, 0, mode, noCache = false), "image",
                    "size" to "4096x0", "type" to wire, "nocache" to "0")
            }
            checkUrl(images.url(aid, 1, 4096, type = ForumImageType.FixNone), "image",
                "size" to "1x4096", "type" to "fixnone")
        }
    }

    @Test
    fun invalidIdsAndImageDimensionsAreRejectedBeforeReturningAnyUrl() {
        fixture { fail("Invalid URLs must never reach the network") }.use { api ->
            for (invalid in listOf(AttachmentId(0), AttachmentId(-1))) {
                assertFailsWith<IllegalArgumentException> { api.forum.attachment.url(invalid) }
                assertFailsWith<IllegalArgumentException> { api.forum.image.url(invalid, noCache = true) }
            }
            for ((width, height) in listOf(0 to 1, -1 to 0, 1 to -1, 4097 to 0, 300 to 4097)) {
                assertFailsWith<IllegalArgumentException> {
                    api.forum.image.url(aid, width, height, ForumImageType.FixWr)
                }
            }
        }
    }

    private fun checkUrl(value: String, mod: String, vararg options: Pair<String, String>) {
        val url = Url(value)
        assertTrue(url.user == null && url.password == null && url.fragment.isEmpty())
        assertEquals("https", url.protocol.name)
        assertEquals("forum.example", url.host)
        assertEquals("/bbs/source/plugin/yami_restful_api/v1/forum.php", url.encodedPath)
        url.parameters.assertFields("mod" to mod, "aid" to "73", *options)
    }
}
