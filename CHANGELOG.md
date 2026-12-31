# v2.0.6

- Filter public blogs by site category. Read category names, author pins and available actions on blog lists and detail pages. Authors can pin or unpin an entry with `SetBlogPinQuery` and `SetBlogPinPayload`.
- Read visible online status, extended group names and friend actions on profiles. Forum favorites now include thread, post and daily post counts when available.
- Existing requests work with older servers. Missing fields stay `null`. Only enable actions when the server explicitly allows them. An unconfirmed category filter or pin change returns a failure. See the [upgrade guide](https://github.com/LittleSurvival/yamibo-api/blob/v2.0.6/docs/rest-app-guide.md#從-205-升級).

# v2.0.5

- Fix a regression in 2.0.4 that caused concurrent guest requests to fail with `Login changed during request`. Repeating `setCookie("")` or importing a NOX-only cookie now preserves the guest's pending requests and unlock grants.
- Call `client.clearCookies()` when signing out or handing the client to another guest. This still invalidates pending responses and clears grants, even for a guest. Switching accounts continues to reject responses from the previous account.
- Correct the Maven POMs to point to the project's [non-commercial license](https://github.com/LittleSurvival/yamibo-api/blob/v2.0.5/LICENSE). The license terms are unchanged.

# v2.0.4

- Load the author's edit form with raw source, settings, text poll details and attachments. Check `canGetEditForm`, `canEdit` and `canDelete` independently. Preserve omitted fields and submit deletion explicitly.
- Upload, list, bind and remove forum attachments. Read editor options, smileys and verification challenges. Support drafts, classification fields, comment pagination, tag management and password-protected posts.
- Add blog privacy controls, partial updates, classes, comments, password grants, album and photo management. Both private sync payloads retain `friend=3`. Photo moves that expand visibility require explicit confirmation.
- Edit profile fields, signatures, privacy and avatars. Manage incoming requests, friendships and blocks. Read group conversations and announcements, delete personal mailbox items and edit descriptions across native favorites.
- Read per-post actions, recommendation totals, reply notifications, debate votes and the live append form. Add scoped search, tag lookups, attachment URLs and session-bound image and file reads with explicit size limits and single-range downloads. Older responses keep missing capabilities unknown.
- Isolate verification and unlock cookies by login and scope. Reject stale responses after an account switch. Custom WAF hosts receive `safeProbeUrl` and an empty `WafBrowserSession.cookieHeader`. The SDK verifies the candidate in the active session. A verified WAF challenge permits one GET retry. Writes are never retried automatically.
- **Recompile callers when upgrading from 2.0.3.** Some constructors gained optional parameters. Review exhaustive `when` branches for `FriendView.Blacklist`, `FavoriteTarget.Article` and the expanded `FavoriteTarget.Writable`.

# v2.0.3

- Read native favorite author names and reply counts, member topic previews, post edit permissions, findpost locations, poll state, rating requirements and friend request direction. Missing metadata stays nullable on older plugins.
- Support accepting a friend request, loading the comment form, previewing an unused attachment by URL and editing an author's original post source. New posting switches are omitted by default. Ordinary thread reads can inherit the forum order or request Discuz's native ascending order.
- **Recompile callers when upgrading from 2.0.2.** The public Kotlin constructors have new optional parameters.

# v2.0.2

- `ForumQuery(fid)` now sends `compact=1` by default. Compatible servers return smaller forum rows with the same pagination, visibility and navigation. Use `ForumQuery(fid, compact = false)` for full metadata. Older plugins that ignore the parameter still return full rows.
- **Recompile callers when upgrading from 2.0.1.** The query constructor changed and full-only `ThreadListing` fields are now nullable. Check uses of author details, counts, flags and permissions. See the [integration guide](https://github.com/LittleSurvival/yamibo-api/blob/v2.0.2/docs/rest-app-guide.md).
- Android uses Ktor's OkHttp engine to reuse connections between page loads. The SDK keeps cookies under session control, limits probe redirects to the forum origin and prevents automatic retries of submitted writes.

# v2.0.1

- **Breaking API change from 2.0.0.** Move public REST types into `dto.value`, `dto.model`, `dto.page`, `dto.query`, `dto.payload` and `dto.response`. Update imports and method signatures, rebuild callers and migrate cached DTOs. See the [migration guide](https://github.com/LittleSurvival/yamibo-api/blob/v2.0.1/docs/rest-app-guide.md).
- Share users, thread summaries, posts, permissions and time values across screens. Preserve original post positions, display numbers, server pagination, restricted content and missing totals. Keep numeric forum identifiers as Kotlin `Int` values.
- Separate URL parameters from form fields and expose operation-specific results for replies, new threads, votes, ratings, favorites, messages, blogs and uploads. Keep reply targets distinct from newly created message IDs.
- Keep native Discuz favorites on REST. Sites with the optional shelf plugin can use typed batch operations, continuation tokens and exact retries.
- Support long-post sections, debate filters, archives and rush checks on regular thread reads. Author-only and comic readers share `ReaderQuery`.

# v2.0.0

- **Breaking change**  The SDK now uses REST exclusively. Replace `fetch*` and `votePoll` with the typed methods on `forum`, `home`, `search` and `misc`. See the [migration table](docs/rest-app-guide.md#從-1x-遷移到-20) for all 38 previous methods.
- Daily check-in and missed-day check-in are unavailable until the plugin provides endpoints. The optional `appFavorites` client requires the separate `yami_app_favorites` plugin.
- Android and iOS send the app and platform headers automatically on REST v1 requests. Author-only reading, comic catalogs and comic pages support ascending and descending order.
- Handle `Success`, `ApiFailure`, `Failure` and `WafChallenge` separately. Plugin errors include the HTTP status, code and details.
- Post and blog bodies keep their markup from the JSON response. The SDK no longer scrapes pages or falls back to website forms.

# v1.2.0

- Add opt-in REST v1 methods for forum and thread browsing, posting, profiles, messaging, favorites, search, tags and album uploads. Existing HTML methods share the same client session and keep their original behavior.
- Support ascending and descending order for author-only reading, comic catalogs and comic pages. Android and iOS automatically send the app and platform headers on REST v1 requests.
- Expose plugin status, code and details through `YamiboResult.ApiFailure`, a subtype of `Failure`. Check it before `Failure` for specific handling. Existing exhaustive result handlers remain valid.
- Add `client.appFavorites` for sites running the separate `yami_app_favorites` plugin.

# v1.1.30

- Keep pinned replies in website order when Discuz omits their original floor number. These replies have `isPinned = true` and `floor = 0`. Use `pid` for post identity and hide the floor label when the number is unknown.
- Preserve numbered replies and continue to skip unnumbered entries without a pin marker.

# v1.1.29

- Add `YamiboResult.flatMapSuccess` to chain operations that return another `YamiboResult` without nesting results. Non-success states pass through unchanged without invoking the transform.
- Make `mapSuccess` and `flatMapSuccess` inline, allowing suspend calls from suspending callers and non-local returns inside their transforms.

# v1.1.28

- Add an app-owned browser overload for `YamiboWafChallengeHost`, allowing JVM applications to supply their own verification UI without exposing the internal coordinator or introducing a browser dependency into the API.
- Expose a redacted `WafBrowserSession` with explicit cookie submission, failure and cancellation callbacks. Custom hosts must use isolated ephemeral browser cookies and trusted-origin navigation.
- Preserve the existing Android/iOS host API and the no-browser JVM fallback.

# v1.1.27

Clarify cookie management and WAF API boundaries :

- Update `YamiboClient.clearCookies(clearNox = false)` so logout clears authentication cookies while preserving the API-managed `nox_jst_v1` clearance cookie by default. Pass `clearNox = true` only for a complete network-cookie reset.
- Apply the same explicit `clearNox` behavior to the public fetcher cookie APIs.
- Keep WAF coordination, detection, and provider details internal while retaining the public recovery configuration, challenge host, and typed result APIs.
- Remove the internal WAF provider from the public `YamiboResult.WafChallenge` payload.

Rename user-space blog mutation APIs :

- `addBlog` → `fetchAddPrivtaeBlog`
- `updateBlog` → `fetchUpdateBlog`
- `deleteBlog` → `fetchDeleteBlog`

# v1.1.26

Fix iOS Kotlin/Native datetime linkage :

- Upgrade `kotlinx-datetime` from `0.6.1` to `0.7.1`.
- Rebuild the library against the `kotlin.time.Instant`-backed datetime ABI used by newer Compose Multiplatform iOS dependency graphs.
- Fix iOS `IrLinkageError` crashes while parsing `TimeInfo` when consumers resolve `kotlinx-datetime` `0.7.x`.

# v1.1.25

Update Yamibo client cookie management :
```kotlin notebook
fun setCookie(
    cookie: String,
    importNox: Boolean = false
)
```
Keep one composed client Cookie header. Routine cookie updates preserve the current `nox_jst_v1`; a complete cookie snapshot from a trusted app-owned WebView can explicitly replace it with `importNox = true`.

Add blog management API :
```kotlin notebook
sealed interface BlogClassSelection {
    data class Existing(val classId: BlogClassId) : BlogClassSelection
    data class Create(val className: String) : BlogClassSelection
}

data class BlogMutationResponse(
    val body: String,
    val statusCode: Int,
    val requestUrl: String,
    val finalUrl: String,
    val location: String?,
)

suspend fun addBlog(
    title: String,
    message: String,
    classSelection: BlogClassSelection,
    formHash: FormHash,
): YamiboResult<BlogMutationResponse>

suspend fun updateBlog(
    blogId: BlogId,
    title: String,
    message: String,
    classSelection: BlogClassSelection,
    formHash: FormHash,
): YamiboResult<BlogMutationResponse>

suspend fun deleteBlog(
    blogId: BlogId,
    formHash: FormHash,
): YamiboResult<BlogMutationResponse>
```
Add, update, and delete blog requests use repeatable request bodies and replay once only when the precise Baidu NOX response proves that the original write was rejected at the edge.

# v1.1.24

### Added

- Add transparent Baidu NOX WAF recovery for foreground Android and iOS Compose applications.
- Add `YamiboWafChallengeHost`, a silent API-owned host backed by the operating system's Android `WebView` or iOS `WKWebView`; no browser engine is bundled with the library.
- Add typed `WafChallenge` recovery outcomes for foreground-required, cancelled, timed-out, verification-failed, and replay-not-allowed cases.
- Add `WafRecoveryConfig` with an `enabled` rollback switch and bounded verification timeouts.
- Add `YamiboClient.clearCookies()` to clear both the Discuz authentication cookie and API-managed NOX state during logout.

- Make `YamiboClient` the sole owner of HTTP state, WAF coordination, and browser recovery state. The same client instance must be shared by repositories and `YamiboWafChallengeHost`.
- Detect the observed HTTP 405 Baidu NOX HTML conservatively, resolve concurrent challenges through one client-scoped verification flight, verify the resulting `nox_jst_v1` cookie with a safe Yamibo probe, and replay eligible requests at most once.
- Keep recovery completely silent: attach a normal-viewport platform WebView behind existing app content, poll cookies without waiting for page completion, and return `WafChallenge` for the app's existing refresh flow when recovery fails.
- Require every write route to declare an explicit replay policy. Non-replayable writes return `WafChallenge(REPLAY_NOT_ALLOWED)` after verification so the caller can safely repeat the user action.
- Keep `nox_jst_v1` isolated from Discuz authentication cookies and avoid persisting it as application-owned login state.
- Keep headless and background use deterministic: when no foreground host is available, return `YamiboResult.WafChallenge` instead of attempting to create platform UI.

- Bump Maven coordinates to `1.1.24`. The optional `-PskipSigning` flag is intended only for local publication; Maven Central publication remains signed unless that flag is explicitly supplied.

# v1.1.23

Add structured Baidu WAF browser-challenge detection:

- Return `YamiboResult.WafChallenge` with the provider, HTTP status, and intercepted URL when a
  403/405 response contains verified Baidu NOX body markers or WAF headers.
- Keep ordinary HTTP 405 responses on the existing permission-error path to avoid false positives.
- Preserve raw POST error bodies until WAF detection completes, then retain the existing friendly
  Discuz error-message parsing.

# v1.1.22

Improve HTTP error handling:

- Return a clear permission/login-expiration message for HTTP 405 responses.
- Preserve maintenance and illegal-request detection for HTTP 503 responses.

# v1.1.21

Update user-space blog class support :
```kotlin notebook
data class UserSpaceBlogPage(
    val blogs: List<BlogSummary>,
    val pageNav: PageNav? = null,
    val blogClasses: List<BlogPageClassInfo> = emptyList(),
)

data class BlogPageClassInfo(
    val name: String,
    val id: BlogClassId,
)

suspend fun fetchUserSpaceMyBlogs(
    userId: UserId? = null,
    blogClassId: BlogClassId? = null,
    page: Int = 1
): YamiboResult<UserSpaceBlogPage>
```
Parse user-space blog class links from the horizontal class list and support `classid` filtering in my-blog routes.

# v1.1.20

Add `YamiboResult.mapSuccess(transform)` for mapping successful values while preserving all existing failure result variants.

# v1.1.19

Update blog action buttons :
```kotlin notebook
data class BlogSummary(
    ...
    val manageButtons: List<ManageButton> = emptyList(),
)

data class BlogComment(
    ...
    val manageButtons: List<ManageButton> = emptyList(),
    ...
)
```
Parse blog summary action buttons such as `删除`, `置顶`, and `编辑` from user-space blog lists.
Parse blog root/comment action buttons such as `收藏`, `分享`, `邀请`, `编辑`, `删除`, and `回复` from blog pages.

# v1.1.18

Update Add Favorite response :
```kotlin notebook
data class AddFavoriteResult(
    val message: String,
    val favId: FavoriteId? = null,
)

suspend fun fetchAddFavorite(
    id: Id,
    formHash: FormHash,
    description: String = "手机收藏"
): YamiboResult<AddFavoriteResult>
```
Parse `favid` from Discuz favorite post responses such as `succeedhandle_favoriteform_...(..., {'id':'573762','favid':'2675784'})`.

# v1.1.17

Update SearchPage DTO :
```kotlin notebook
data class SearchPage(
    val searchId: SearchId? = null,
    val query: String,
    val forumId: ForumId? = null,
    val threads: List<ThreadSummary>,
    val totalCount: Int,
    val pageNav: PageNav? = null,
)
```
`fetchSearch(...)` now returns the input `forumId` in `SearchPage` so callers can know which forum-scoped search produced the result.

# v1.1.16

Update voter popout parsing and fetch API :
```kotlin notebook
data class VotersPopoutScreen(
    val pollOptions: List<VotersPollOption>,
    val selectedPollOptionId: PollOptionId,
    val voters: List<User>,
    val pageNav: PageNav? = null,
)

suspend fun fetchViewVoters(
    tId: ThreadId,
    pollOptionId: PollOptionId? = null,
    page: Int = 1,
): YamiboResult<VotersPopoutScreen>
```
Parse `pageNav` from the voter popup when the poll option has multiple pages, and default the fetch page parameter to `1` so the first page remains implicit in the route.

# v1.1.15

Fix ForumPage URL Builder failed to build filter type link with not setting order type.

# v1.1.14

Add rate-result popout parsing and fetch API :
```kotlin notebook
data class RateResultPopoutPage(
    val totalScore: Int? = null,
    val rates: List<RateResultItem>,
    val pageNav: PageNav? = null,
)

suspend fun fetchRateResultPopoutPage(tId: ThreadId, pId: PostId): YamiboResult<RateResultPopoutPage>
```
Parse the all-ratings popup from `forum.php?mod=misc&action=viewratings`, including the score list, optional total score, and popup pagination.

Add voter popout parsing and fetch API :
```kotlin notebook
data class VotersPopoutScreen(
    val pollOptions: List<VotersPollOption>,
    val selectedPollOptionId: PollOptionId,
    val voters: List<User>,
)

suspend fun fetchViewVoters(tId: ThreadId, pollOptionId: PollOptionId? = null): YamiboResult<VotersPopoutScreen>
```
Parse the poll voter popup from `forum.php?mod=misc&action=viewvote`, including selectable poll options and the voters for the selected option.

# v1.1.13

Fix ThreadPage parser prompt handling :
- Return `ParseResult.Failure` when a view-thread response is actually a Discuz prompt page without post nodes.
- Deleted-thread responses such as `本帖已经删除，错误权限代码50` are no longer parsed as a successful empty thread page.

# v1.1.12

Add YamiboLevels object as level util in YamiboConstant

# v1.1.11

Add new lastRecord property in ProfilePage.
```kotlin notebook
@Serializable
data class ProfilePage(
    ....
    val lastRecord? = null,
    ...
)
```

# v1.1.10

Adjust error message of 503 status code from fetch result 

# v1.1.9

Update ProfilePage DTO :
```kotlin notebook
data class ProfilePage(
    ...
    val qq: String? = null,
    val interests: String? = null,
    val graduateSchool: String? = null,
    ...
)
```
Parse additional user profile fields from mobile space pages.

Add AddFriend popout parsing and fetch API :
```kotlin notebook
data class AddFriendPopoutScreen(
    val user: User,
    val availableOption: List<AddFriendOption>,
)

data class AddFriendOption(
    val id: Int,
    val reason: String,
)

suspend fun fetchAddFriendPopoutScreen(userId: UserId): YamiboResult<AddFriendPopoutScreen>
```

Add AddFriend post feature :
```kotlin notebook
suspend fun fetchAddFriend(
    userId: UserId,
    formHash: FormHash,
    note: String = "",
    groupId: Int = 1
): YamiboResult<String>
```
Add `YamiboRoute.UserSpace.AddFriend.AddFriendPost` and `AddFriendFactory` for submitting add-friend requests.

# v1.1.8

Update HomePage DTO parsing :
```kotlin notebook
data class HomePage(
    val swiperImages: List<SwiperImages>,
    ...
    val hasNewMessage: Boolean = false,
)

data class SwiperImages(
    val imageUrl: String,
    val tId: ThreadId? = null,
)
```
Parse home page swiper images, including thread IDs when the banner links to a
thread page.

Parse `hasNewMessage` from the message footer entry when it contains `ico_msg`.

# v1.1.7

Add daily sign-in page parsing and fetch APIs :
```kotlin notebook
data class SignPage(
    val currentDateText: String? = null,
    val monthLabel: String? = null,
    val notice: String? = null,
    val calendarDays: List<SignCalendarDay> = emptyList(),
    val repairOptions: List<SignRepairOption> = emptyList(),
    val myActivity: List<String> = emptyList(),
    val statistics: List<String> = emptyList(),
    val extraSections: List<SignInfoSection> = emptyList(),
    val signActionUrl: String? = null,
    val repairActionPrefix: String? = null,
    val hasSignedToday: Boolean = false,
    val lastSignDateKey: String? = null,
)

suspend fun fetchSignPage(cookie: String? = null): YamiboResult<SignPage>
suspend fun fetchSignAction(actionUrl: String, cookie: String? = null): YamiboResult<SignActionResult>
```
`cookie` is an optional raw Cookie header override. Pass the merged login cookie string including
`cf_clearance` when Cloudflare has been cleared by a WebView. If omitted, the previously configured
`YamiboClient.setCookie(...)` value is used.

# v1.1.6
Update fetch thread parameter "reverse" :
```kotlin notebook
suspend fun fetchThreadById(tId: ThreadId, authorId: UserId? = null, reverse: Boolean = false, page: Int = 1)
```
It would get the reverse posts list of the whole thread, instead of the root post(first floor) always on top.

# v1.1.5

Add PrivateMessagePage parsing and fetch API :
```kotlin notebook
data class PrivateMessagePage(
    val toUser: UserId,
    val title: String,
    val pmId: PrivateMessageId,
    val messages: List<PrivateMessage>,
    val pageNav: PageNav? = null,
)

suspend fun fetchPrivateMessagePage(toUser: UserId, page: Int? = null): YamiboResult<PrivateMessagePage>
```
The private-message page URL omits `page` by default so Yamibo can jump to the latest page.

Add Private Message send feature :
```kotlin notebook
suspend fun fetchSendPrivateMessage(
    privateMessageId: PrivateMessageId,
    toUser: UserId,
    message: String,
    formHash: FormHash
): YamiboResult<String>
```
Add `YamiboRoute.SendPrivateMessage` and `PrivateMessageFactory` for PM form submission.

Update PageNav :
```kotlin notebook
data class PageNav(
    val nextUrl: String? = null,
    val nextPageIndex: Int? = null,
    val prevUrl: String? = null,
    val prevPageIndex: Int? = null,
    ...
)
```
Parse page indexes from `prevUrl` / `nextUrl`, and infer `currentPage` from adjacent page links when Yamibo omits the current page marker.

# v1.1.4

Update ProfilePage DTO :
```kotlin notebook
data class ProfilePage(
    ...
    val adminGroup: String? = null,
    val signatureHtml: String? = null,
    val birthplace: String? = null,
    val education: String? = null,
    val customTitle: String? = null,
    val homepage: String? = null,
    ...
)
```
Add 6 new optional fields to `ProfilePage` parsed from the Discuz profile page :
- `signatureHtml` — Personal signature raw HTML(個人簽名).
- `adminGroup` — Admin group name(管理組), parsed from `管理组` / `管理組` label.
- `homepage` — Personal homepage URL(個人主頁), filters out bare `http://` placeholders.
- `birthplace` — Birthplace(出生地).
- `education` — Education level(學歷).
- `customTitle` — Custom title(自定義頭銜).

# v1.1.3

Fix PageNav previous page parsing :
- Support Discuz mobile pagination where the previous page link is rendered as `.pgb a`.
- Fix `pageNav.prevUrl` being `null` on UserSpace thread pages such as `home.php?mod=space&do=thread&page=2`.

# v1.1.2

Update ForumPage DTO and parser :
```kotlin notebook
data class ForumPage(
    ...
    val filterTypes: List<FilterType>? = null,
    val orderType: List<OrderType>? = null,
    ...
)

data class FilterType(
    val name: String,
    val id: ForumFilterTypeId? = null,
)

data class OrderType(
    val name: String,
    val filter: String? = null,
    val orderBy: String? = null,
)
```
Parse forum filter tabs from `#dhnavs_li` and order tabs from `#dhnav_li`. `FilterType` uses `name` and `typeid`; `OrderType` uses `filter` and `orderby`.

Update Forum route filtering :
```kotlin notebook
suspend fun fetchForumById(
    fId: ForumId,
    filterType: FilterType? = null,
    orderType: OrderType? = null,
    page: Int = 1
): YamiboResult<ForumPage>
```
Forum route now appends `filter=typeid&typeid=...` for filter types and appends `filter` / `orderby` independently for order types.

Update UserSpace notice parsing :
`NoticeItem.contentHtml` now only uses `.mbody.html()` and no longer merges sibling `.quote` HTML into `contentHtml`. `quote` remains available as its own parsed field.

# v1.1.1

Add BlogPage parsing and fetch API :
```kotlin notebook
data class BlogPage(
    val blogInfo: BlogInfo,
    val rootBlog: BlogComment,
    val blogComments: List<BlogComment>,
    val pageNav: PageNav? = null
)

suspend fun fetchBlogPage(blogId: BlogId, userId: UserId? = null, page: Int = 1): YamiboResult<BlogPage>
```
`rootBlog` is parsed on every blog comment page, while `blogComments` and `pageNav` follow the selected page.

Add Blog Comment feature :
```kotlin notebook
suspend fun fetchBlogComment(
    blogId: BlogId,
    userId: UserId,
    message: String,
    formHash: FormHash
): YamiboResult<String>
```
Add `YamiboRoute.BlogComment` and `BlogCommentPostFactory` for Yamibo blog quick comments.

Update UserSpaceNotice DTO :
```kotlin notebook
data class NoticeItem(
    ...
    val contentHtml: String,
    ...
)
```
Replace parsed `message`, `actor`, and `links` with raw `contentHtml`.

Update UserSpace thread/reply parsing :
- Parse `ThreadSummary.fid` from "My threads" forum links.
- Add `ReplyItem.fid` for "My replies" when the source HTML contains a forum ID.

Add BlogCommentId and shared parse utility :
```kotlin notebook
@JvmInline value class BlogCommentId(val value: Int) : Id
```
Add `ParseUtils.extractBlogCommentId(...)`.

# v1.1.0

Add UserSpace page parsing and fetch APIs :
```kotlin notebook
suspend fun fetchUserSpaceThreads(userId: UserId? = null, page: Int = 1): YamiboResult<UserSpaceThreadPage>
suspend fun fetchUserSpaceThreadReplies(userId: UserId? = null, page: Int = 1): YamiboResult<UserSpaceThreadReplyPage>
suspend fun fetchUserSpaceMyBlogs(userId: UserId? = null, page: Int = 1): YamiboResult<UserSpaceBlogPage>
suspend fun fetchUserSpaceFriendBlogs(page: Int = 1): YamiboResult<UserSpaceBlogPage>
suspend fun fetchUserSpaceViewAllBlogs(type: YamiboRoute.UserSpace.Blog.ViewAllType, page: Int = 1): YamiboResult<UserSpaceBlogPage>
suspend fun fetchUserSpaceFriends(type: YamiboRoute.UserSpace.FriendPageType, page: Int = 1): YamiboResult<UserSpaceFriendPage>
suspend fun fetchUserSpacePrivateMessages(page: Int = 1): YamiboResult<UserSpacePrivateMessagePage>
suspend fun fetchUserSpaceNotices(page: Int = 1): YamiboResult<UserSpaceNoticePage>
```

Add RatePopout page parsing and fetch API :
```kotlin notebook
data class RatePopoutPage(
    val availableScores: List<Int>,
    val defaultReasons: List<String>,
)

suspend fun fetchRatePopoutPage(tId: ThreadId, pId: PostId): YamiboResult<RatePopoutPage>
```
When RatePopout returns a Discuz post response instead of form data, it now parses the message text as a parse failure.

Update ProfilePage DTO :
```kotlin notebook
data class ProfilePage(
    ...
    val avatarBackgroundUrl: String?,
    ...
)
```
Add `avatarBackgroundUrl` for profile avatar background image.

Add new typed ID and parse utilities for UserSpace pages :
```kotlin notebook
data class NoticeId(override val value: Long) : Id
```
Move shared thread, post, blog, notice, and user id extraction into ParseUtils.

# v1.0.24

- Change NotLoggedIn Result's message to "登入狀態已失效或尚未登入，請重新登入"
- Add New URL builder "PostThread".
```kotlin notebook
data class PostThread(val forumId: ForumId)
```

# v1.0.23

Stop getting all /static/image URLs as images in ThreadPage

# v1.0.22
Add official `kotlinx-datetime` dependency for robust date-time conversions in KMP (`commonMain`).

Introduce `TimeInfo` Model :
```kotlin notebook
data class TimeInfo(
    val text: String,
    val specialText: String? = null,
    val epoch: Long
)
```
Store time data with its computed UTC+8 epoch timestamp, raw date text, and explicit contextual text if exists (e.g., "本帖最后由...").

Update Post DTO :
```kotlin notebook
data class Post(
    ...
    val timeCreate: TimeInfo,
    val lastEditedTime: TimeInfo?,
    ...
)
```
Renamed `timeText` to `timeCreate` and `editedText` to `lastEditedTime`.

Refactor time string properties to `TimeInfo` across DTOs :
- `ThreadPage.PostComment` : `time`
- `ThreadPage.Attachment` : `timeUpload`
- `ThreadPage.Poll` : `endTime`
- `ThreadSummary` : Renamed `lastUpdateText` to `lastUpdate`
- `ProfilePage` : `registerTime`, `lastVisit`
# v1.0.21
Add removeFavorite feature
```kotlin notebook
suspend fun removeFavorite(favoriteId: FavoriteId): YamiboResult<String>
```
The FavoriteId can only get from FavoritePage.

# v1.0.20
Fix/Add kotlin serialization plugin compilation.

# v1.0.19
Make all data classes @Serializable.

# v1.0.18
Fix TagPage Link did not load page param issue.

# v1.0.17
Add tagName param to TagPage.
```kotlin notebook
data class TagPage(
    val tagName: String,
    val threadSummaries : List<ThreadSummary>,
    val pageNav: PageNav? = null
)
```

# v1.0.16
Add two function in YamiboForum
```kotlin notebook
fun toForumName(forumId: ForumId): String?
fun toForumId(forumName: String): ForumId?
```

# v1.0.15
Fix the issue of cannot get image from some type of thread

# v1.0.14
Add Forum Type classify function in YamiboForum
```kotlin notebook
fun isNovelForum(name: String)
fun isNovelForum(forumId: ForumId)
fun isMangaForum(name: String)
fun isMangaForum(forumId: ForumId)
```

# v1.0.13
Update Post DTO :
```kotlin notebook
data class Post(
    ...
    val tags: Tags,
    ...
)
```
Add `tags` to `Post` to represent the tag information associated with a thread. Tags are typically extracted from the first floor of a thread and are commonly used in forums like manga for cataloging.

Add Tag Search Result Parsing :
Implemented `TagPagParser` and `TagPage` DTO to support parsing for tag search result pages (e.g., `misc.php?mod=tag`).

Update ThreadSummary DTO :
```kotlin notebook
data class ThreadSummary(
    ...
    /** 
     * Forum Id (fid). 
     * @see TagPage only 
     */
    val fid: ForumId? = null,

    /** 
     * Attachment type. 
     * @see TagPage only 
     */
    val attachmentType: AttachmentType? = null,
    ...
)
```
Added `fid` and `attachmentType` to `ThreadSummary` specifically for tag search result pages, mapping common attachment icons to `Image` or `Other`.

# 1.0.12
Fix PostReply build the wrong url issue.

# 1.0.10
Add two link builder in YamiboRoute :
```kotlin notebook
//Reply a specific post(mention a post)
data class PostReply(val threadId: ThreadId, val postId: PostId, val page: Int = 1)
//Reply the thread : 
data class ThreadReply(val threadId: ThreadId, val page: Int = 1)
```

# v1.0.9
Old :
```html
<div id="postmessage_{id}" class="postmessage">
    {content}
</div>
```
New :
```html
{content}
```
Fix the issue that poll thread HTML content is not parsed correctly.

# v1.0.8
Update Post DTO :
```kotlin notebook
data class Post(
    ...
    val poll: Poll?,
    ...
)
```
Add `poll` to `Post` to represent the poll information located at the top of the thread page. Note that polls are unique in a thread and forced to be at the first floor.

Add VotePoll feature:
```kotlin notebook
suspend fun votePoll(formHash: FormHash, forumId: ForumId, threadId: ThreadId, options: List<PollOptionId>): FetchResult<String>
```
Perform a POST request to vote in a poll. It supports selecting multiple options since `options` is a `List`.

Update ThreadSummary DTO :
```kotlin notebook
data class ThreadSummary(
    ...
    val hasPoll: Boolean,
    ...
)
```
Add `hasPoll` to `ThreadSummary` to identify if a thread contains a poll when displayed in a thread list like forum or search pages.

# v1.0.7
Update FavoriteItem DTO :
```kotlin notebook
data class FavoriteItem(
    val name: String,
    val url: String,
    val favId: FavoriteId
)
```
Change delete url param to favoriteId.

Add Delete and AddForum to YamiboRoute.Favorite : 
```kotlin notebook
data class Delete(val favoriteId: FavoriteId) : YamiboRoute()
 data class AddForum(val forumId: ForumId, val formHash: FormHash) : YamiboRoute()
```

Make fetchFavorite can accept forum id and thread id.
The Id type is the interface that all type-safe id implements.
```kotlin notebook
suspend fun fetchAddFavorite(id: Id, formHash: FormHash): YamiboResult<String>
```

# v1.0.6
Update Parser System :
Clean up code, and rewrite the algorithm of parser, enhance the performance by 2x more efficiency and less memory cost.

Update Post DTO :
```kotlin notebook
data class Post(
    ...
    val title: String,
    ...
)
```
Add Title value for Post DTO, it parses the possibly title from the start of post content.
This feature is design for forum "文學區".

# v1.0.5
```kotlin notebook
fetchFindPost(threadId: ThreadId? = null, authorId: UserId? = null, postId: PostId)
```
Find the location of thread page where the post id locate.
Return type is ThreadPage.

# v1.0.4

Add new feature :
```kotlin notebook
fetchSearchById(query: String, searchId: SearchId, page: Int = 1)
```
Update SearchPage Dto :
```kotlin notebook
data class SearchPage(
    val searchId: SearchId? = null,
    val query: String,
    val threads: List<ThreadSummary>,
    val totalCount: Int,
    val pageNav: PageNav? = null,
)
```

# v1.0.3

Remove the hashTag"#" from SearchResult Param Tag(e.g. "#動漫區" → "動漫區")

