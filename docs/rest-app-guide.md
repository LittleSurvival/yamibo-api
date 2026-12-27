# Yamibo App 的 REST SDK 用法

本頁對應目前分支的 SDK 原始碼。以下範例共用同一個已設定登入 Cookie 的 `YamiboClient`。App 專用 REST 插件的路徑為 `/source/plugin/yami_restful_api/v1/`。

## 2.0.3 的收藏、好友和論壇功能

更新 SDK 後請重新編譯 App。舊插件或舊快取沒有提供的新增欄位會讀成 `null`。只有明確回傳 `true` 的權限才應開啟相應操作。

| 使用情境 | SDK 讀取方式 |
|---|---|
| 網站收藏 | 主題收藏的 `item.authorName` 和 `item.replyCount` 可能為空。回覆數為 `0` 表示沒有回覆。需要作者 UID 時再讀帖子詳情。 |
| 個人空間 | 主題和回覆分組的 `ThreadSummary.highlightCss` 保留標題樣式。主題的 `images` 最多有 3 個預覽網址。回覆分組沒有圖片欄位。 |
| 未發表圖片 | 對本人發帖或回覆表單中 `isImage` 為真的附件，使用 `client.forum.image.url(item.aid)` 產生 300×300 預覽網址。圖片載入器須帶上本站 Cookie 和 App 標頭。 |
| 帖子定位 | `client.forum.redirect.findpost.get(FindPostQuery(pid, tid))` 的 `locatedPostId` 與 `locatedPage` 保留插件定位結果。依 `pagination.page` 顯示實際頁次。 |
| 投票 | `page.special?.poll` 包含 `hasVoted`、`isExpired`、`publicVoters` 和每個選項的 `color`。無期限時 `expirationTimestamp` 為 `0`。判斷是否可以投票時要一起看 `canVote`、已投票狀態與期限。 |
| 評分 | `client.forum.misc.rate.get(RateQuery(tid, pid))` 提供 `reasonRequired`、`noticeAuthorRequired` 和 `formHash`。依每種積分的 `scores` 顯示可選分數。 |
| 樓層點評 | `client.forum.misc.comment.get(PostCommentQuery(tid, pid))` 提供 `canSubmit`、`commentLength`、`commentItems`、`commentFirstPost` 和 `formHash`。訪客沒有提交憑證，送出仍走 `client.forum.post.reply.post`。 |

### 網站收藏的 JSON 與 DTO

這裡用同一筆網站主題收藏示範，只列出 `data.items[0]` 的相關欄位。舊版只有主題識別碼和名稱等資料。

```json
{"favorite_id":18,"target_type":"tid","target_id":3,"name":"雨後的書店"}
```

更新後，App 可直接從這份清單顯示作者和回覆數。

```json
{"favorite_id":18,"target_type":"tid","target_id":3,"name":"雨後的書店","author":"小葵","replies":36}
```

SDK 的 `FavoriteItem.authorName` 是 `"小葵"`，`FavoriteItem.replyCount` 是 `36`。舊回應缺少這兩個欄位，或新版回傳 `null` 時，App 應隱藏相應文字。這項改動只涉及網站收藏。

### 好友申請

假設小葵（UID 123）向小雨（UID 456）申請好友。兩人都用同一路徑，`uid` 填對方的編號。以下只列出相關 JSON 欄位，表單驗證值為示例。

| 誰在操作 | 請求的 uid | 畫面動作 | SDK 的 submitField |
|---|---|---|---|
| 小葵第一次看小雨 | 456 | 送出申請 | `FriendSubmitField.Request` |
| 小葵再次看小雨，對方還沒回覆 | 456 | 顯示「已送出」，停用按鈕 | `canSubmit == false`，不送出表單 |
| 小雨看小葵 | 123 | 接受申請 | `FriendSubmitField.Accept` |

小雨開啟小葵的資料時，SDK 呼叫 `client.home.spacecp.friend.get(AddFriendQuery(UserId(123)))`。舊版回應裡的這兩個值無法區分「可以主動申請」和「可以接受對方」。

```json
{"is_friend":false,"can_submit":true}
```

新版的 `data` 會告訴小雨，申請是小葵發來的。

```json
{"is_friend":false,"can_submit":true,"has_incoming_request":true,"has_outgoing_request":false,"submit_field":"add2submit","formhash":"demoB"}
```

此時 `AddFriendResponse.hasIncomingRequest` 為 `true`，`hasOutgoingRequest` 為 `false`，`submitField` 為 `FriendSubmitField.Accept`。讀取表單不會自動接受申請。

兩次 POST 都使用 `application/x-www-form-urlencoded`，每人各自使用同一登入狀態下 GET 取得的 `formhash` 和自己的好友分組 `gid`。以下示範先由小葵按「送出」，再由小雨按「接受」。

```http
POST /source/plugin/yami_restful_api/v1/home.php?mod=spacecp&ac=friend&op=add&uid=456
Content-Type: application/x-www-form-urlencoded

formhash=demoA&gid=0&addsubmit=true&note=Hi
```

```http
POST /source/plugin/yami_restful_api/v1/home.php?mod=spacecp&ac=friend&op=add&uid=123
Content-Type: application/x-www-form-urlencoded

formhash=demoB&gid=0&add2submit=true
```

SDK 會帶入 App 標頭和登入 Cookie。查看成功回應的 `FriendResponse.messageCode`，`request_has_been_sent` 表示已送出申請，`friends_add` 表示已成為好友。

#### App 何時送出

先呼叫 `client.home.spacecp.friend.get(AddFriendQuery(uid))`。已是好友時顯示「已加好友」，`hasOutgoingRequest == true` 時顯示「已送出」。如果 `canSubmit == false`，停用操作。此值也受到對方設定、黑名單和好友名額影響。

收到對方申請時，`hasIncomingRequest == true` 且 `submitField == FriendSubmitField.Accept`。只有在使用者確認後才送出。以下範例使用剛剛讀取的表單，目標 UID 取自同一份回應。

```kotlin
import io.github.littlesurvival.YamiboClient
import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.model.FriendSubmitField
import io.github.littlesurvival.dto.payload.AddFriendPayload
import io.github.littlesurvival.dto.query.AddFriendQuery
import io.github.littlesurvival.dto.response.AddFriendResponse
import io.github.littlesurvival.dto.response.FriendResponse

suspend fun acceptFriend(client: YamiboClient, form: AddFriendResponse, groupId: Int): YamiboResult<FriendResponse> {
    require(form.canSubmit && form.hasIncomingRequest == true)
    require(form.submitField == FriendSubmitField.Accept)
    return client.home.spacecp.friend.post(
        AddFriendQuery(form.target.uid),
        AddFriendPayload(requireNotNull(form.formHash), groupId = groupId, submitField = FriendSubmitField.Accept),
    )
}
```

主動申請沿用 `AddFriendPayload(hash, note, groupId)`。接收申請只送 `add2submit`，不夾帶新申請的附言。舊插件未回傳方向時，請勿把「尚未成為好友」當成已收到申請。

### 看帖、編輯和發帖

- 一般看帖維持 `ThreadQuery(tid)` 正序、`reverse = true` 倒序。也可指定 `orderType = ThreadOrder.Inherit` 沿用帖子設定，或用 `ThreadOrder.NativeAscending` 傳入原生正序值 `2`。後者只適用支援它的普通看帖接口。小說和漫畫仍使用 `ReaderQuery`。
- 編輯自己的帖子時，先檢查 `post.permissions.canEdit == true`。用 `val query = EditPostQuery(fid, tid, pid)` 和 `client.forum.ajax.getpost.get(query)` 取得含 BBCode 的 `message` 與 `subject`。只有作者能取回原文。請保留附件標記，避免將畫面上的 `contentHtml` 存回去。確認後呼叫 `client.forum.post.edit.post(query, EditPostPayload(hash, message, subject))`，編輯回覆時可省略標題。
- 發帖表單的 `allowPostTag == true` 時可傳 `NewThreadPayload.tags`。通知開關為 `allowNoticeAuthor`。發帖與回覆皆可指定 `bbCodeOff`、`smileyOff`、`parseUrlOff` 關閉相應解析。這些新參數預設省略，舊插件會拒絕不認識的欄位。

## 2.0.2 的版面清單

新版 `ForumQuery(fid)` 預設傳送 `compact=1`，取得 App 顯示與導覽用的欄位。兩種模式都會回傳 `thread.listing?.cover`，沒有封面時是空字串。需要作者認證、管理權限等完整資料時使用 `ForumQuery(fid, compact = false)`。未傳回的 `ThreadListing` 欄位為 `null`。升級後請重新編譯，並檢查使用這些欄位的程式。舊插件忽略精簡參數時，SDK 仍能讀取完整清單。

每頁篇數依站方手機版設定，跨版置頂可另外出現。請依回應的 `pagination.page` 和 `pagination.hasMore` 續頁。

## DTO 如何分工

| 套件 | 用途 | 例子 |
|---|---|---|
| `dto.value` | 識別碼和表單驗證值 | `ThreadId`、`PostId`、`FormHash` |
| `dto.model` | 跨頁共用的資料 | `User`、`Viewer`、`TimeInfo`、`ThreadSummary`、`Post` |
| `dto.query` | URL 參數 | `ThreadQuery`、`ReplyQuery` |
| `dto.payload` | POST 表單或檔案 | `ReplyPayload`、`UploadPayload` |
| `dto.page` | 供畫面使用的結果 | `ThreadPage`、`FavoritePage`、`SearchPage` |
| `dto.response` | 表單、工作階段及操作結果 | `ReplyComposeResponse`、`ReplyResponse`、`SessionResponse` |

以讀帖為例，`client.forum.viewthread.get(ThreadQuery(tid))` 成功時取得 `ThreadPage`。讀取 `page.thread.title`、`post.author.name`、`post.timeCreate.text` 和 `post.permissions.canReply`。顯示正文前檢查 `post.contentVisible` 和 `post.contentState`，受限內容的 `contentHtml` 可能只有提示。頁面 DTO 可序列化供本機快取，插件原始 JSON 由 SDK 內部解碼。升級時請更新舊快取格式。

論壇數字 ID 沿用 1.x 的 `Int`，例如 `ThreadId(654321)`。時間戳與檔案大小保留 `Long`。版面、搜尋和個人空間共用 `ThreadSummary`。版面附加資訊在 `listing`，分頁請用 `pagination` 的實際頁碼、可讀頁數及 `hasMore`。網站重設頁碼時 `requestedPage` 和 `page` 可以不同。總筆數未知時保留 `null`。

## 從 1.x 與 2.0.0 遷移

SDK 只提供 REST。原 2.0.0 的 `rest.*` DTO 改從以上套件匯入。把 `ForumDisplayQuery`、`ViewThreadQuery` 分別換成 `ForumQuery`、`ThreadQuery`，POST 的 `*Request` 依下列範例改為查詢與表單兩部分。搜尋 POST 和 GET 都回傳 `SearchPage`。原 1.x 的 `fetch*` 呼叫按下表遷移。表內 `fid`、`tid`、`pid`、`uid` 均為 `dto.value` 型別。

| 1.x 方法 | 新 DTO 用法 |
|---|---|
| `fetchHomePage` | `client.forum.index.get()` |
| `fetchForumById`、`fetchConstantForum` | `client.forum.forumdisplay.get(ForumQuery(fid))`。版面常數可取 `YamiboForum.SEA.forumId`。 |
| `fetchThreadById`、`fetchExtractTagsInThreadById` | `client.forum.viewthread.get(ThreadQuery(tid))`。標籤在 `thread.tags`。 |
| `fetchFindPost` | `client.forum.redirect.findpost.get(FindPostQuery(pid, tid))` |
| `fetchTagPageById` | `client.misc.tag.get(TagQuery(tagId))` |
| `fetchSearch`、`fetchSearchById` | `client.search.forum.post(SearchPayload(hash, query))`、`client.search.forum.get(SearchQuery(searchId, page))` |
| `fetchProfileInfo` | `client.home.space.profile.get(ProfileQuery(uid))`。省略 UID 查自己。 |
| `fetchUserSpaceThreads`、`fetchUserSpaceThreadReplies` | `client.home.space.thread.get(SpaceThreadQuery(uid))`、`client.home.space.thread.get(SpaceThreadQuery(uid, SpaceThreadType.Reply))` |
| `fetchUserSpaceMyBlogs`、`fetchUserSpaceFriendBlogs`、`fetchUserSpaceViewAllBlogs` | `client.home.space.blog.get(BlogListQuery(view = BlogView.Mine))`，也可用 `Friends` 或 `All`。 |
| `fetchBlogPage` | `client.home.space.blog.get(BlogDetailQuery(blogId))` |
| `fetchAddPrivtaeBlog`、`fetchUpdateBlog`、`fetchDeleteBlog` | `client.home.spacecp.blog.post(...)`，依操作分別使用建立、編輯、刪除的請求型別。 |
| `fetchBlogComment`、`fetchCommentPost` | 日誌留言用 `client.home.spacecp.comment.post(...)`，樓層點評用 `client.forum.post.reply.post(PostCommentQuery(tid, pid), payload)`。 |
| `fetchUserSpaceFriends`、`fetchAddFriendPopoutScreen`、`fetchAddFriend` | `client.home.space.friend.get()`、`client.home.spacecp.friend.get(AddFriendQuery(uid))`、`client.home.spacecp.friend.post(AddFriendQuery(uid), payload)` |
| `fetchUserSpaceNotices` | `client.home.space.notice.get(PageQuery(page))` |
| `fetchUserSpacePrivateMessages`、`fetchPrivateMessagePage`、`fetchSendPrivateMessage` | `client.home.space.pm.get()`、`client.home.space.pm.get(PrivateMessageQuery(uid))`、`client.home.spacecp.pm.post(...)` |
| `fetchFavoritePage`、`fetchAddFavorite`、`fetchRemoveFavorite` | [網站原生收藏](#網站原生收藏)沿用 `home.space.favorite` 與 `home.spacecp.favorite`。 |
| `fetchRatePopoutPage`、`fetchRatePost`、`fetchRateResultPopoutPage` | `client.forum.misc.rate.get(RateQuery(tid, pid))`、`client.forum.misc.rate.post(...)`、`client.forum.misc.viewratings.get(RateQuery(tid, pid))` |
| `fetchViewVoters`、`votePoll` | `client.forum.misc.viewvote.get(VotersQuery(tid))`、`client.forum.misc.votepoll.post(...)` |
| `fetchSignPage`、`fetchSignAction` | 暫不提供。每日簽到與補簽需待站方提供插件接口。 |

`YamiboResult` 的四種結果為 `Success`、`ApiFailure`、`Failure` 和 `WafChallenge`。請從 `ApiFailure.statusCode`、`code`、`reason` 和 `details` 辨識插件錯誤，移除舊的 `NotLoggedIn`、`Maintenance` 和 `NoPermission` 分支。網路或解碼問題由 `Failure` 表示。

## App 請求標頭

Android 與 iOS 的 REST 請求會自動帶上 `Yamibo-Client: app` 和對應的 `Yamibo-Platform: android` 或 `Yamibo-Platform: ios`，不傳版本號。標頭只用來識別客戶端，會員權限仍由 Discuz 判定。獨立書架與 WAF 探測請求不附加這兩個標頭。

JVM 預設不宣告行動平台。驗收時可用 `YamiboClient(apiBaseUrl = localUrl, appPlatform = YamiboClient.AppPlatform.ANDROID)` 或改用 `YamiboClient.AppPlatform.IOS`。要求標頭的插件會對缺少或不符合要求的請求回傳 HTTP 403，SDK 對應為 `YamiboResult.ApiFailure`，錯誤碼為 `app_client_required`。

若自行載入 `apiDownloadUrl`、`apiSourceUrl`、`apiThumbnailUrl` 或漫畫的 `ComicImage.url`，請只對本站 REST v1 路徑的請求帶入這兩個標頭。不要轉送到一般圖片直連或第三方網站。

## 網站原生收藏

使用 REST 插件即可。以下三個操作都不會呼叫 `client.appFavorites`。

| 操作 | 呼叫 | 成功結果 |
|---|---|---|
| 讀取主題收藏 | `client.home.space.favorite.get(FavoriteQuery(FavoriteType.Thread, page))` | `FavoritePage` 的每個項目都有 `favoriteId` 和 `target` |
| 新增主題 | `client.home.spacecp.favorite.post(AddFavoriteQuery(FavoriteTarget.Thread(tid)), FavoritePayload(hash))` | `FavoriteResponse` 的 `favoriteId` 可用於刪除。版面使用 `FavoriteTarget.Forum(fid)` |
| 刪除 | `client.home.spacecp.favorite.post(DeleteFavoriteQuery(favoriteId), DeleteFavoritePayload(hash))` | `FavoriteResponse`，若伺服器沒提供目標類型，`target` 可以為空 |

刪除傳入收藏紀錄的 `FavoriteId`，請從列表或新增回應取得。帖子本身的 `ThreadId` 用來識別收藏目標。

## 選用的 App 書架同步

僅當站方另有啟用 `yami_app_favorites` 且 App 需要書架同步時才使用這一節。

`client.appFavorites` 使用同一站點、同一份 Cookie，直接呼叫獨立插件 `/source/plugin/yami_app_favorites/api.php`。若 Discuz 裝在子目錄，請把子目錄一併放入 `YamiboClient(apiBaseUrl = "https://forum.example/bbs/source/plugin/yami_restful_api/v1/")`。

1. 使用 `client.appFavorites.site` 和登入 UID 區分快取。首次呼叫 `snapshot()`，續頁用 `snapshot(ShelfSnapshotQuery(pageToken = token))`。之後呼叫 `changes(ShelfChangesQuery.Since(epoch, since))`，續頁用 `changes(ShelfChangesQuery.Next(token))`。每頁核對 UID、epoch 與版本，直到 `nextPageToken` 為空才替換快取。若缺少 `resetRev`，先升級插件再啟用自動寫入。
2. `ShelfPage.items` 區分 `ShelfItem.Thread`、`Novel`、`Manga`、`Search` 和 `Deleted`。修改使用 `ShelfOperation`。例如 `ShelfOperation.EditCard(id, cover = ShelfUpdate(null))` 明確清除封面，省略 `cover` 則保留。搜尋訂閱的 ID 由 `ShelfTarget.Search` 依查詢和版面產生。
3. 呼叫 `session()` 核對 UID 並取得 `formHash`。以 `val raw = client.appFavorites.encode(ShelfBatch(uid, epoch, deviceId, seq, baseRev, ops))` 取得待送字串，保存後呼叫 `client.appFavorites.mutate(ShelfMutationPayload(hash, raw))`。收不到回執時沿用原字串。收到回執後從原本讀取的版本繼續取得增量。插件會同步主題的原生收藏，無須重複呼叫原生增刪。
4. 刷新卡片用 `refresh(ShelfRefreshPayload(hash, uid, epoch, baseRev, afterTid))`。第一批省略 `afterTid`，後續用回應的 `committedRev` 和 `nextTid`，直到 `nextTid` 為空。每批最多 100 個不同主題。手選封面應同時提交 `coverManual = true`。
5. 初始化會重建書架。先取得最新快照，確認沒有待送操作，向使用者顯示影響範圍與 `nextResetAtMs`。確認後才呼叫 `reset(ShelfResetPayload(hash, uid, epoch, baseRev))`。成功後重抓快照。逾時先讀回狀態，勿自動重送。

## 發一個普通主題

1. 打開編輯器時呼叫 `client.forum.post.newthread.get(NewThreadQuery(ForumId(2)))`。成功時的 `value` 包含這個帳號在該版塊的 `formHash`、可選分類、字數限制、驗證要求，以及本人未使用的附件。
2. 確認 `modes.normal.allowed`。若 `threadTypeRequired` 為真，讓使用者從 `threadTypes` 選一項，送它的 `typeId`。若 `captcha.seccode` 或 `captcha.secqaa` 為真，請依下方的驗證流程處理。
3. 使用者按下「發表」時，將標題、正文和表單資料送到同一版塊。以下函數接收編輯器已收集好的輸入。

```kotlin
import io.github.littlesurvival.YamiboClient
import io.github.littlesurvival.dto.value.ForumFilterTypeId
import io.github.littlesurvival.dto.payload.PostVerification
import io.github.littlesurvival.dto.response.NewThreadComposeResponse
import io.github.littlesurvival.dto.query.NewThreadQuery
import io.github.littlesurvival.dto.payload.NewThreadPayload

suspend fun publishThread(
    client: YamiboClient,
    compose: NewThreadComposeResponse,
    subject: String,
    message: String,
    typeId: ForumFilterTypeId? = null,
    verification: PostVerification = PostVerification(),
) = client.forum.post.newthread.post(
    NewThreadQuery(compose.forum.fid),
    NewThreadPayload(
        formHash = compose.formHash,
        subject = subject,
        message = message,
        typeId = typeId,
        verification = verification,
    ),
)
```

普通帖送到 `POST forum.php?mod=post&action=newthread&fid=2&special=0`。Ktor 以 `application/x-www-form-urlencoded` 編碼表單，中文、換行、`&` 和 `+` 可以直接放入字串。成功的 `YamiboResult.Success.value` 有 `threadId`（新主題）、`postId`（首帖）、`url` 和 `moderated`。`moderated == true` 代表已收件待審。插件拒絕時可從 `YamiboResult.ApiFailure` 讀取 `statusCode`、`code`、`reason`。POST 逾時或斷線時，先確認帖子是否已建立，再讓使用者決定是否重送。

| 場景 | 需要填的資料 |
|---|---|
| 普通主題 | URL 帶 `fid`。表單帶 `formhash`、`subject`、`message`。可選 `typeid`、`readperm`、`usesig`。 |
| 驗證圖片／安全問答 | `PostVerification(captcha = CaptchaAnswer(hash, answer), question = SecurityAnswer(hash, answer))`。兩項分別取編輯器的 `seccodehash`、`secqaahash`，按實際要求填寫。 |
| 文字投票 | 開啟編輯器時用 `get(NewThreadQuery(forumId, poll = true))`，確認 `modes.poll.allowed`。POST 使用相同的查詢，並設定 `NewThreadPayload.poll = TextPoll(options = listOf("選項一", "選項二"))`。SDK 自動選 `special=1` 並送多個 `polloption[]`。期限欄位以天為單位。 |

**需要驗證時**，Discuz 還會核對簽發這次題目時的 Cookie。SDK 負責編碼 `PostVerification`，目前的 `YamiboClient` 使用呼叫端設定的 Cookie，沒有自動接收驗證頁的新 Cookie。App 可以在已登入的 WebView 開原站編輯器，讓使用者完成驗證並發表。若 App 自行整合驗證畫面，取得題目、顯示 `captchaUrl` 或 `question` 時要共用該站的 Cookie 工作階段。將同一題目的 hash、答案及更新後的完整 Cookie（`client.setCookie(...)`）用於送出。

## 上傳圖片與使用論壇附件

**手機剛選了一張照片，想插在內文**。用相簿上傳取得圖片 URL。先以 `client.home.spacecp.swfupload.get()` 讀取 `value.config`，其中有 `enabled`、允許的副檔名、`maxImageSize`（bytes）及可選相簿。上傳使用相同登入工作階段的 `formHash`，可取自發帖表單，或取自 `client.home.spacecp.appsession.get()` 的會員回應。訪客的 `formHash` 是 `null`。

```kotlin
import io.github.littlesurvival.YamiboClient
import io.github.littlesurvival.dto.value.FormHash
import io.github.littlesurvival.dto.payload.UploadFile
import io.github.littlesurvival.dto.payload.UploadPayload

suspend fun uploadCover(client: YamiboClient, hash: FormHash, imageBytes: ByteArray) =
    client.home.spacecp.swfupload.post(
        UploadPayload(
            formHash = hash,
            file = UploadFile("cover.jpg", imageBytes),
            title = "封面",
        )
    )
```

`imageBytes` 是從系統選檔器讀出的圖片原始位元組。SDK 對 `POST home.php?mod=spacecp&ac=swfupload` 送 `multipart/form-data`，檔案欄名為 `Filedata`，另帶 `formhash`。可選 `albumId`、`title`、`categoryId`。HTTP 201 時取 `value.pictureId`（相簿 `picid`）與 `value.url`。版塊的 `compose.editor.allowImageCode` 為真時，可將 `"[img]${value.url}[/img]"` 加進發帖或回覆的 `message`。這會建立一張相簿圖片。之後即使取消發帖，圖片仍在相簿。

**想以附件形式附加 PDF、ZIP 或原圖**。在發帖或回覆的 GET 表單讀取 `attachments.unused`，讓使用者選擇自己的未使用附件。將所選 `aid` 寫入正文，插件在發表時檢查擁有者、附件狀態與版塊權限。

```kotlin
import io.github.littlesurvival.dto.model.UnusedAttachment

fun attachmentTag(file: UnusedAttachment): String {
    val aid = file.aid.value
    return if (file.isImage) "[attachimg]$aid[/attachimg]" else "[attach]$aid[/attach]"
}
```

此版本的發帖表單回傳 `attachments.uploadSupported == false`。新選的 PDF、ZIP 等論壇附件，現階段要透過 Discuz 原生編輯器上傳。若附件保留為未使用狀態，可重新取得 compose 清單後選取。相簿上傳只產生 `picid`，而 `[attach]`、`[attachimg]` 必須填論壇附件的 `aid`。發帖 POST 本身只接收文字表單。

## 回覆、樓層點評、日誌與私訊

回覆時 GET 和 POST 使用同一個 `ReplyQuery`。確認可送出且已取得必要驗證資料後，可以用 `flatMapSuccess` 保留 GET 失敗的原因。

```kotlin
import io.github.littlesurvival.YamiboClient
import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.core.flatMapSuccess
import io.github.littlesurvival.dto.payload.PostVerification
import io.github.littlesurvival.dto.payload.ReplyPayload
import io.github.littlesurvival.dto.query.ReplyQuery
import io.github.littlesurvival.dto.response.ReplyComposeResponse
import io.github.littlesurvival.dto.response.ReplyResponse

suspend fun submitReply(
    client: YamiboClient,
    query: ReplyQuery,
    message: String,
    verify: suspend (ReplyComposeResponse) -> PostVerification?,
): YamiboResult<ReplyResponse> {
    val reply = client.forum.post.reply
    return reply.get(query).flatMapSuccess { form ->
        reply.post(query, ReplyPayload(form.formHash, message, verification = verify(form)))
    }
}
```

`ReplyResponse` 包含 `forumId`、`threadId`、`postId`、`moderated`、`messageCode` 和 `url`。即使有 `postId`，仍以 `moderated` 判斷是否待審。下表的 `hash` 來自當前登入工作階段。

| 想做的事 | Kotlin 呼叫 |
|---|---|
| 新增回帖樓層 | `client.forum.post.reply.post(ReplyQuery(fid, tid), ReplyPayload(hash, "正文"))` |
| 引用某一樓回覆 | `client.forum.post.reply.post(ReplyQuery(fid, tid, quotePostId = pid), ReplyPayload(hash, "正文"))`。插件用 `pid` 找原文。 |
| 在某樓下方點評 | `client.forum.post.reply.post(PostCommentQuery(tid, pid), PostCommentPayload(hash, "點評"))` |
| 建立私人日誌 | `client.home.spacecp.blog.post(CreatePrivateBlogPayload(hash, "標題", "正文", BlogClassSelection.Existing(BlogClassId(0))))`。現有 SDK 送 `friend=3`（僅自己可見）。 |
| 留言到日誌 | `client.home.spacecp.comment.post(BlogCommentQuery(blogId), BlogCommentPayload(hash, "留言"))` |
| 發私訊 | `client.home.spacecp.pm.post(SendPrivateMessageQuery(userId), SendPrivateMessagePayload(hash, "訊息"))` |

日誌留言的 `id` 和 `idtype=blogid` 由 SDK 同時寫入網址與表單。私訊列表回傳 `PrivateMessageListPage`，對話回傳 `PrivateMessagePage`。列表的 `plid` 是對話 ID，對話頁的 `firstMessageId` 是該頁第一則訊息 ID。發送後請分辨 `replyTo` 和 `messageId`，伺服器未回傳新 ID 時後者為空。

## 只看樓主、漫畫排序與日期

| 想取得的內容 | Kotlin 呼叫及結果 |
|---|---|
| 登入帳號與未讀提示 | `client.home.spacecp.appsession.get()` 回傳 `user`、`formHash`、`unread.pm` 與 `unread.notice`。查詢保留原未讀狀態。 |
| 小說只看樓主 | `client.forum.viewthread.read(ReaderQuery(tid, page = 1, reverse = true))`。插件辨識樓主，保留首樓在第一頁開頭，接著由新到舊列出可見的樓主回覆。每樓的 `contentHtml` 是 HTML。 |
| 漫畫章節目錄 | `client.forum.viewthread.comiccatalog.get(ReaderQuery(tid, page = 1, reverse = true))`。從同作品任一話的 `tid` 取得倒序候選章節。 |
| 漫畫單話圖片 | `client.forum.viewthread.comicpages.get(ReaderQuery(tid, page = 1))`。每張圖片有 `pid`、`url`、`occurrence`、`number`。 |

這三個閱讀接口預設 `reverse = false`，送出 `ordertype=0` 取得正序。指定 `reverse = true` 會送出 `ordertype=1`。只看樓主的排序值在 `pagination.orderType`（JSON 的 `pagination.order_type`），漫畫則在 `orderType`（JSON 的 `ordertype`）。漫畫倒序會先反轉整份結果再切頁，同一章或圖片的 `number` 始終是正序編號。

只看樓主倒序時，第一頁會額外帶上首樓，最多可收到 `pagination.pageSize + 1` 筆。`totalPosts` 包含首樓，`totalPages` 依樓主回覆數計算，至少一頁。翻頁請以回應的 `pagination.totalPages` 為準。

一般讀帖使用 `ThreadQuery`，可選 `authorId`、`postId`、`stand`、`archiveId`、`checkRush` 和 `contentPage`。長文一次讀完用 `ContentPage.All`。只看樓主和漫畫使用 `ReaderQuery`，僅帶主題、頁碼與排序。

時間使用 `TimeInfo.text` 保留 Discuz 顯示的日期或時間，`epoch` 是 Unix 秒數。缺值為 `null`，伺服器傳回的 0 會保留。

置頂回覆沿用插件的順序。`pid` 識別回覆，`isPinned` 是置頂旗標，`floor` 對應原始 `position`，`number` 是顯示編號。當 `number` 為 0 時，保留回覆並隱藏樓層標籤。

## 測試範圍

`./gradlew :library:jvmTest` 預設使用 JSON 樣本、模擬請求與本機 HTTP 伺服器。獨立書架整合測試需要另行提供一次性本機 Discuz 帳號。手動測試 `FetchTest` 可能對正式站寄送私訊、投票、評分及變更收藏，只有指定 `YAMIBO_RUN_LIVE_TESTS=1` 才會執行。
