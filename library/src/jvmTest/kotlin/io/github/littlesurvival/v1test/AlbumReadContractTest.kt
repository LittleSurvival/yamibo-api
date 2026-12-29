package io.github.littlesurvival.v1test

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.model.AlbumPrivacy
import io.github.littlesurvival.dto.query.AlbumListQuery
import io.github.littlesurvival.dto.query.AlbumPhotoQuery
import io.github.littlesurvival.dto.query.AlbumPhotosQuery
import io.github.littlesurvival.dto.query.EditAlbumPhotoQuery
import io.github.littlesurvival.dto.query.EditAlbumQuery
import io.github.littlesurvival.dto.value.AlbumCategoryId
import io.github.littlesurvival.dto.value.AlbumId
import io.github.littlesurvival.dto.value.AlbumPictureId
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpMethod
import kotlinx.coroutines.runBlocking
import kotlin.test.*

/** PHP v1 home/space/album, home/spacecp/album/get and forum/post/albumphoto with synthetic data. */
class AlbumReadContractTest {
    private val hash = testHash()
    private val named = AlbumId(19)
    private val default = AlbumId(0)
    private val picture = AlbumPictureId(44)
    private val listing = arrayOf("mod" to "space", "do" to "album", "view" to "me")
    private val editor = arrayOf("mod" to "spacecp", "ac" to "album")
    private val pagination = """{"page":1,"page_size":20,"total":1,"total_pages":1,"returned":1,"has_more":false}"""
    private val defaultAlbum = """{"albumid":0,"albumname":"默认相册","depict":"","catid":0,"friend":0,
        "picnum":1,"cover_picid":0,"cover_url":"","updatetime":{"timestamp":0,"datetime":""}}"""
    private val album = """{"albumid":19,"albumname":"更名","depict":"A & B","catid":9,"friend":2,
        "picnum":3,"cover_picid":44,"cover_url":"https://example.org/cover.png",
        "updatetime":{"timestamp":1798476313,"datetime":"2026-12-29 00:45:13"}}"""

    private fun success(data: String) = """{"success":true,"api_version":"1.0","data":$data}"""

    private fun photoData(id: Int, picture: Int, flags: String = "", extra: String = ""): String {
        val summary = if (id == 0) defaultAlbum else album
        val photo = """{"picid":$picture,"albumid":$id,"title":"","filename":"test.png","size":185,"status":1,
            "url":"","thumbnail_url":"","dateline":{"timestamp":1798476312,"datetime":"2026-12-29 00:45:12"}$flags}"""
        return success("""{"album":$summary,"pagination":$pagination,"photos":[$photo]$extra}""")
    }

    @Test
    fun namedAlbumPaginationExcludesTheDefaultAndSingleLookupUsesOnlyPicid(): Unit = runBlocking {
        var requests = 0
        fixture { request ->
            assertEquals(HttpMethod.Get, request.method)
            assertEquals("/bbs/source/plugin/yami_restful_api/v1/home.php", request.url.encodedPath)
            val params = request.url.parameters
            val response = when (++requests) {
                1 -> {
                    params.assertFields(*listing, "page" to "1", "per_page" to "1")
                    success("""{"albums":[$album],"default_album":$defaultAlbum,
                        "pagination":{"page":1,"page_size":1,"total":4,"total_pages":4,"returned":1,"has_more":true}}""")
                }
                2 -> {
                    params.assertFields(*listing, "id" to "-1", "page" to "1")
                    photoData(0, 46, ""","can_move":true,"can_edit":true,"can_set_cover":false,"can_delete":true""")
                }
                3 -> {
                    params.assertFields(*listing, "id" to "19", "page" to "2", "per_page" to "50")
                    photoData(19, 43, ""","can_edit":"true","can_set_cover":1,"can_move":null""")
                }
                else -> {
                    params.assertFields(*listing, "picid" to "44")
                    photoData(19, 44)
                }
            }
            respond(response, headers = jsonHeaders)
        }.use { api ->
            val albums = api.home.space.album
            val page = albums.get(AlbumListQuery(perPage = 1)).successValue()
            assertEquals(4, page.pagination.total)
            assertEquals(true, page.pagination.hasMore)
            assertEquals(default, page.defaultAlbum.albumId)
            assertEquals(0L, page.defaultAlbum.timeUpdate?.epoch)
            val summary = page.albums.single()
            assertEquals(AlbumPrivacy.Selected, summary.privacy)
            assertEquals(AlbumCategoryId(9), summary.categoryId)
            assertEquals(picture, summary.coverPictureId)
            assertEquals("A & B", summary.description)
            val current = albums.get(AlbumPhotosQuery(default)).successValue().photos.single()
            assertEquals(true, current.canEdit)
            assertEquals(true, current.canMove)
            assertEquals(false, current.canSetCover)
            assertEquals(true, current.canDelete)
            val invalid = albums.get(AlbumPhotosQuery(named, 2, 50)).successValue().photos.single()
            assertNull(invalid.canEdit)
            assertNull(invalid.canSetCover)
            assertNull(invalid.canMove)
            assertNull(invalid.canDelete)
            val single = albums.get(AlbumPhotoQuery(picture)).successValue()
            assertEquals(3, single.album.pictureCount)
            assertEquals(1, single.pagination.total)
            assertEquals(picture, single.photos.single().pictureId)
        }
    }

    @Test
    fun pickerUsesZeroAndNeverInventsUrlsForPendingOrForumBackedRows(): Unit = runBlocking {
        fixture { request ->
            assertEquals(HttpMethod.Get, request.method)
            assertEquals("/bbs/source/plugin/yami_restful_api/v1/forum.php", request.url.encodedPath)
            request.url.parameters.assertFields("mod" to "post", "action" to "albumphoto", "aid" to "0",
                "page" to "2", "per_page" to "3")
            val created = """"dateline":{"datetime":"2026-12-28 19:39:12","timestamp":1798457952}"""
            val data = """{"album":{"albumid":0,"albumname":"默认相册","picnum":6},
                "pagination":{"page":2,"page_size":3,"total":6,"total_pages":2,"returned":3,"has_more":false},
                "photos":[{"albumid":0,"filename":"sample.png","picid":13,"size":185,"status":0,
                "thumbnail_url":"https://example.org/thumb.png","title":"Photo","url":"https://example.org/full.png",$created},
                {"albumid":0,"filename":"pending.png","picid":12,"size":185,"status":1,
                "thumbnail_url":"","title":"","url":"",$created},
                {"albumid":0,"filename":"alias.png","picid":11,"size":10,"status":0,
                "thumbnail_url":"","title":"","url":"",$created}]}"""
            respond(success(data), headers = jsonHeaders)
        }.use { api ->
            val picked = api.forum.post.albumphoto.get(AlbumPhotosQuery(default, 2, 3)).successValue()
            assertEquals(2, picked.pagination.page)
            assertNull(picked.album.privacy)
            val first = picked.photos.first()
            assertEquals(185L, first.size)
            assertEquals("https://example.org/full.png", first.url)
            assertEquals("https://example.org/thumb.png", first.thumbnailUrl)
            assertNull(first.canEdit)
            assertEquals(listOf(1, 0), picked.photos.drop(1).map { it.status })
            assertTrue(picked.photos.drop(1).all { it.url == "" && it.thumbnailUrl == "" })
        }
    }

    @Test
    fun addAndEditFormsRetainCategoryRulesAndUnresolvedReaderLists(): Unit = runBlocking {
        val categories = """[{"catid":8,"upid":0,"catname":"First"},{"catid":9,"upid":8,"catname":"Second"}]"""
        fixture { request ->
            val params = request.url.parameters
            val op = params["op"]
            val current = if (op == "add") {
                params.assertFields(*editor, "op" to "add")
                "null"
            } else {
                params.assertFields(*editor, "op" to "edit", "albumid" to "19")
                album.dropLast(1) + ""","has_password":false,"target_names":null}"""
            }
            val data = """{"op":"$op","formhash":"${hash.value}","album":$current,
                "categories":$categories,"category_required":true}"""
            respond(success(data), headers = jsonHeaders)
        }.use { api ->
            val albumApi = api.home.spacecp.album
            val empty = albumApi.get().successValue()
            assertNull(empty.album)
            assertTrue(empty.formHash == hash)
            assertEquals(true, empty.categoryRequired)
            assertEquals(AlbumCategoryId(8), empty.categories.last().parentId)
            val form = albumApi.get(EditAlbumQuery(named)).successValue()
            val current = assertNotNull(form.album)
            assertNull(current.targetNames)
            assertEquals(false, current.hasPassword)
            assertEquals(AlbumPrivacy.Selected, current.privacy)
            assertFalse(form.toString().contains(hash.value))
            assertFalse(form.toString().contains(current.name))
        }
    }

    @Test
    fun editPhotoFormSeparatesPagesFromSingleTargetsAndRejectsMismatches(): Unit = runBlocking {
        var requests = 0
        fixture { request ->
            assertEquals(HttpMethod.Get, request.method)
            val query = request.url.parameters
            val data = ""","op":"editpic","formhash":"${hash.value}""""
            val body = when (++requests) {
                1 -> {
                    query.assertFields(*editor, "op" to "editpic", "albumid" to "0", "page" to "1", "per_page" to "5")
                    photoData(0, 46, extra = data)
                }
                else -> {
                    query.assertFields(*editor, "op" to "editpic", "albumid" to "19", "picid" to "44")
                    photoData(19, if (requests == 2) 44 else 45, ""","can_set_cover":false""", data)
                }
            }
            respond(body, headers = jsonHeaders)
        }.use { api ->
            val albums = api.home.spacecp.album
            val form = albums.get(AlbumPhotosQuery(default, perPage = 5)).successValue()
            assertTrue(form.formHash == hash)
            val query = EditAlbumPhotoQuery(named, picture)
            val pending = albums.get(query).successValue().photos.single()
            assertEquals(1, pending.status)
            assertEquals(false, pending.canSetCover)
            assertIs<YamiboResult.Failure>(albums.get(query))
        }
    }
}
