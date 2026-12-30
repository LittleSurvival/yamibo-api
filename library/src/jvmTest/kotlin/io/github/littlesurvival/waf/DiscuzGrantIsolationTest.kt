package io.github.littlesurvival.waf

import io.ktor.http.Url
import java.util.UUID
import kotlin.test.*

/** Exercise the same store used by the REST client, without a clock delay or any real credentials. */
class DiscuzGrantIsolationTest {
    private val store = ClientCookieStore()
    private val origin = Url("https://forum.example/bbs/v1/forum.php")
    private val post = DiscuzGrant.post(12, 34)
    private fun token() = UUID.randomUUID().toString().replace("-", "")
    private fun header(grant: DiscuzGrant, url: Url = origin) =
        store.headerFor(store.openSession(), url, setOf(grant.scope)).orEmpty()

    @Test
    fun emptyGuestSyncPreservesGrantsButExplicitClearRejectsLateResponses() {
        val cookie = "site_postpw_34=${token()}"
        assertTrue(store.receive(store.openSession(), origin, listOf(cookie), post))
        val pending = store.openSession()

        store.setAuthenticationCookies("")
        assertTrue(store.isCurrent(pending))
        assertTrue(cookie in header(post))

        store.clearAuthenticationCookies()
        assertFalse(store.isCurrent(pending))
        assertFalse(store.receive(pending, origin, listOf(cookie), post))
        assertTrue(header(post).isEmpty())
    }

    @Test
    fun changingOnlyTheSaltInvalidatesInflightRequestsAndAllImportedGrants() {
        val auth = "site_auth=${token()}"
        val salt = "site_saltkey=${token()}"
        val nox = token()
        val old = "site_postpw_34=${token()}"
        store.importCookies("$auth; $salt; nox_jst_v1=$nox", 1)
        val session = store.openSession()
        assertTrue(store.receive(session, origin, listOf(old), post))
        store.setAuthenticationCookies("$salt; $auth; site_mobile=1")
        assertTrue(store.isCurrent(session) && old in header(post))

        val snapshot = listOf(old, "site_rest_pwd_blog_3=${token()}", "site_view_pwd_blog_3=${token()}",
            "site_seccodecS123=${token()}", "site_secqaaqS123=${token()}")
        store.importCookies("$auth; site_saltkey=${token()}; " + snapshot.joinToString("; "), 2)
        assertFalse(store.isCurrent(session))
        assertFailsWith<IllegalStateException> { store.headerFor(session, origin, setOf(post.scope)) }
        assertFailsWith<IllegalStateException> { store.probeHeader(session, token()) }
        assertFalse(store.receive(session, origin, listOf(old), post))
        assertNull(store.updateNoxIfCurrent(session, token()))
        val sent = header(post)
        assertTrue(auth in sent && nox in sent && snapshot.none { it in sent })
    }

    @Test
    fun anUnrelatedRefreshCannotReviveARevokedFloorFromALateResponse() {
        val cookie = "site_postpw_34=${token()}"
        assertTrue(store.receive(store.openSession(), origin, listOf(cookie), post))
        val delayed = store.openSession()
        val revocation = "site_postpw_34=; Path=/bbs; Max-Age=0"
        assertFalse(store.receive(store.openSession(), origin, listOf(revocation), post))
        assertTrue(header(post).isEmpty())

        val image = DiscuzGrant.image("cS123")
        assertTrue(store.receive(store.openSession(), origin, listOf("site_seccodecS123=${token()}"), image))
        assertFalse(store.receive(delayed, origin, listOf(cookie), post))
        assertTrue(header(post).isEmpty())
        assertTrue(store.receive(store.openSession(), origin, listOf(cookie), post))
        assertTrue(cookie in header(post))
    }

    @Test
    fun evictingARevocationCannotReopenTheFloorOrDisplaceANewerGrant() {
        val delayed = store.openSession()
        assertFalse(store.receive(store.openSession(), origin, listOf("site_postpw_34=; Max-Age=0"), post))
        val newest = DiscuzGrant.post(13, 100)
        for (pid in 37..100) {
            val cookie = "site_postpw_$pid=${token()}"
            assertTrue(store.receive(store.openSession(), origin, listOf(cookie), DiscuzGrant.post(13, pid)))
        }
        val before = header(newest)
        assertEquals(64, before.split("; ").size)
        assertFalse(store.receive(delayed, origin, listOf("site_postpw_34=${token()}"), post))
        assertTrue(header(post).isEmpty() && header(newest) == before)
    }

    @Test
    fun cookieScopeRequiresTheRequestedFloorAndACompletePathSegment() {
        val cookie = "site_postpw_34=${token()}"
        val set = "$cookie; Domain=.forum.example; Path=/bbs; Secure; HttpOnly"
        assertTrue(store.receive(store.openSession(), origin, listOf(set), post))
        assertTrue(cookie in header(post, Url("https://forum.example/bbs")))
        assertTrue(cookie in header(post, Url("https://forum.example/bbs/reader")))
        assertTrue(header(post, Url("https://forum.example/bbs-copy/reader")).isEmpty())
        assertTrue(header(DiscuzGrant.post(13, 35)).isEmpty())
        assertNull(store.headerFor(store.openSession(), origin, setOf("postpw_35")))
        assertNull(store.headerFor(store.openSession(), origin))
        assertNull(store.currentHeader())
    }

    @Test
    fun anInvalidCookieCannotReplaceTheCurrentFloorAndMaxAgeZeroRevokesIt() {
        val good = "site_postpw_34=${token()}"
        val other = "site_postpw_34=${token()}"
        assertTrue(store.receive(store.openSession(), origin, listOf(good), post))
        for (invalid in listOf("$other; Domain=notforum.example", "$other; Path=/bb",
            "$other; Path=relative", other.replace("_34=", "_35="))) {
            assertFalse(store.receive(store.openSession(), origin, listOf(invalid), post))
        }
        val http = Url("http://forum.example/bbs/v1/forum.php")
        assertFalse(store.receive(store.openSession(), http, listOf("$other; Secure"), post))
        assertTrue(good in header(post) && other !in header(post))
        val expired = "$other; Max-Age=0; Expires=Wed, 01 Jan 2098 12:00:00 GMT"
        assertFalse(store.receive(store.openSession(), origin, listOf(expired), post))
        assertTrue(header(post).isEmpty())
    }
}
