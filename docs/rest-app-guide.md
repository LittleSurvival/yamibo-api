# Yamibo App 的 REST SDK 用法

本頁對應 SDK 2.0.6。以下範例共用同一個已設定登入 Cookie 的 `YamiboClient`。App 專用 REST 插件的路徑為 `/source/plugin/yami_restful_api/v1/`。

## 從 2.0.5 升級

原有呼叫可沿用。舊插件或快取缺少新欄位時，SDK 保留 `null`。只有權限明確為 `true` 時才啟用操作。

- 個人頁的 `profile.isOnline` 為 `false` 時，會員可能隱身或離線。`profile.group.extendedGroups` 依伺服器順序提供群組名稱，名稱內的逗號須保留。
- 依 `permissions.canAddFriend`、`permissions.canRemoveFriend` 顯示好友操作。送出申請前仍須讀取[好友表單](#好友申請)的 `canSubmit`，確認申請狀態和人數限制。
- 收藏版塊可讀取 `FavoriteItem.threadCount`、`postCount`、`todayPostCount`。版塊已移除或無權檢視時請隱藏統計。個人主題及回覆的 `ThreadSummary` 沿用 `displayOrder`、`digest` 和 `closed`，移動轉向不代表鎖帖。
- [日誌分類篩選與置頂](#日誌分類與留言)需要伺服器支援。部分舊版伺服器在他人瀏覽作者日誌清單時會移除讀者看不到的私人置頂。這項行為須由伺服器更新修正。

## 從 2.0.4 升級

同一訪客重複呼叫 `client.setCookie("")`，或從可信任的 WebView 匯入只有 NOX 的 Cookie 時，SDK 會保留進行中的請求與解鎖授權。若原本用空字串結束訪客工作階段，請改用 [`client.clearCookies()`](#工作階段與帖子密碼)。

## 從 2.0.3 升級

若仍使用 2.0.3，請看[對應版本的指南](https://github.com/LittleSurvival/yamibo-api/blob/v2.0.3/docs/rest-app-guide.md)。

- 重新編譯呼叫端。既有編輯、私人日誌同步、收藏與閱讀方法可沿用。新增選填參數會改變部分建構子的二進位介面。以 `when` 窮舉 `FriendView` 或 `FavoriteTarget` 時，請處理 `Blacklist` 及下方[收藏類型](#網站原生收藏)。
- 先讀伺服器回傳的資格，再取得同一登入狀態的表單。舊插件缺少權限時保留 `null`，請只在 `== true` 時啟用操作。請勿僅依作者、版主身分或發表時間開啟入口。
- 更新時省略未更動的欄位。只有確定要清除或關閉時，才送該欄位支援的空字串、空集合、`0` 或 `false`。寫入失敗先核對伺服器現況，禁止自動重送。

常用流程包括[作者編輯與刪帖](#作者編輯與刪帖)、[論壇檔案與圖片](#論壇檔案與圖片)、[日誌、分類與留言](#日誌分類與留言)、[相簿管理](#本人相簿及照片)、[本人資料](#本人資料簽名與頭像)及[信箱](#本人信箱群聊與公告)。

## 收藏、好友和論壇功能

下表整理 2.0.3 已提供的功能。更新 SDK 後請重新編譯 App。舊插件或舊快取沒有提供的新增欄位會讀成 `null`。只有明確回傳 `true` 的權限才應開啟相應操作。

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

## 好友管理與黑名單

讀取 `client.home.spacecp.friend.get(FriendRequestQuery(page))` 取得收到的申請、可選分組及本次 `formHash`。接受前再讀取該會員的申請表單。本人好友清單 `client.home.space.friend.get()` 的 `users[].groupId` 為 0 時代表預設組，缺欄為未知。備註用 `description` 顯示。

以下以 `val friends = client.home.spacecp.friend`、`val target = FriendTargetQuery(uid)` 表示操作對象。每一列都對應使用者的單次選擇。

| 操作 | 呼叫 |
|---|---|
| 拒收一筆申請 | `friends.decline(target, FriendActionPayload(hash))` |
| 雙方解除好友 | `friends.remove(target, FriendActionPayload(hash))` |
| 變更分組 | `friends.changeGroup(target, ChangeFriendGroupPayload(hash, groupId))` |
| 修改備註 | `friends.editNote(target, EditFriendNotePayload(hash, note))`，明示 `""` 才清空 |
| 加入黑名單 | `friends.block(BlockUserPayload(hash, username))`，按完整帳號名稱封鎖，原生流程也會解除好友 |
| 查詢與解除封鎖 | `client.home.space.friend.get(FriendQuery(FriendView.Blacklist, page))`，再以 `friends.unblock(target, FriendActionPayload(hash))` 解封，不自動加回好友 |

## 看帖、編輯和發帖

- 一般看帖維持 `ThreadQuery(tid)` 正序、`reverse = true` 倒序。也可指定 `orderType = ThreadOrder.Inherit` 沿用帖子設定，或用 `ThreadOrder.NativeAscending` 傳入原生正序值 `2`。後者只適用支援它的普通看帖接口。小說和漫畫仍使用 `ReaderQuery`。
- 編輯入口依伺服器的三個獨立資格顯示。詳見[作者編輯與刪帖](#作者編輯與刪帖)。
- 發帖表單的 `allowPostTag == true` 時可傳 `NewThreadPayload.tags`。通知開關為 `allowNoticeAuthor`。發帖與回覆皆可指定 `bbCodeOff`、`smileyOff`、`parseUrlOff` 關閉相應解析。這些新參數預設省略，舊插件會拒絕不認識的欄位。

### 作者編輯與刪帖

SDK 仍保留舊版的 `forum.ajax.getpost.get(query)` 和 `EditPostPayload(hash, message, subject)`。伺服器未提供權限欄位時會讀成 `null`。請只在對應欄位為 `true` 時顯示操作。

| 讀取位置 | 用途 |
|---|---|
| `post.permissions.canGetEditForm` | 顯示作者編輯入口，取得原文與表單。 |
| `post.permissions.canEdit` | 有修改權。版主可能無法取得其他作者的表單。 |
| `post.permissions.canDelete` | 可要求刪帖。部分特殊帖只有此資格。若已開啟表單，也要看當次的 `form.canDelete`。 |

從 `viewthread.get` 回傳的樓層建立查詢。App 顯示 `form.post.subject` 和 `form.post.message`，保留 BBCode、換行與附件標記。畫面上的 `post.contentHtml` 及已轉義的 `form.thread.subject` 不適合直接存回。表單含未公開原文與驗證值，只留在當前編輯工作階段，切帳時丟棄。

```kotlin
import io.github.littlesurvival.YamiboClient
import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.model.Post
import io.github.littlesurvival.dto.page.ThreadPage
import io.github.littlesurvival.dto.payload.DeletePostPayload
import io.github.littlesurvival.dto.payload.EditPostPayload
import io.github.littlesurvival.dto.query.EditPostQuery
import io.github.littlesurvival.dto.query.ThreadQuery
import io.github.littlesurvival.dto.response.EditPostComposeResponse
import io.github.littlesurvival.dto.value.FormHash

suspend fun openEditor(client: YamiboClient, page: ThreadPage, post: Post) =
    if (post.permissions.canGetEditForm == true) {
        client.forum.post.edit.get(EditPostQuery(page.forum.fid, post.tid, post.pid))
    } else null

suspend fun saveEdit(
    client: YamiboClient,
    form: EditPostComposeResponse,
    message: String,
    changedTitle: String?,
    originalQuery: ThreadQuery,
    onRefresh: (YamiboResult<ThreadPage>) -> Unit,
) = client.forum.post.edit.post(
    EditPostQuery(form.thread.fid, form.thread.tid, form.post.pid),
    EditPostPayload(form.formHash, message, changedTitle),
).also { result ->
    if (result is YamiboResult.Success) onRefresh(client.forum.viewthread.get(originalQuery))
}

suspend fun deleteConfirmed(client: YamiboClient, page: ThreadPage, post: Post, hash: FormHash) =
    if (post.permissions.canDelete == true) {
        client.forum.post.edit.delete(
            EditPostQuery(page.forum.fid, post.tid, post.pid), DeletePostPayload(hash),
        )
    } else null
```

未改標題時傳 `changedTitle = null`。文字投票的 `form.poll` 只供顯示，不回送選項、票數、期限或其他設定。伺服器會重驗權限，草稿、排程、待審或不能保留設定的帖子可能回 409。修改成功後即使刷新失敗，也只重試讀取。若回應為待審，按 `messageCode` 提示使用者。

刪除前請讓使用者確認。沒有作者表單時，可從同一工作階段的 `client.home.spacecp.appsession.get()` 取得會員 `formHash`。成功刪除回覆後重讀原頁，刪除首帖後刷新版面。不要把改帖失敗轉成發新帖或刪帖。

### 互動狀態

| 來源 | 使用方式 |
|---|---|
| `page.thread.recommends` | 正負推薦的加權結果，可能為負數。`recommendAdd`、`recommendSub` 各自表示人數。0 和缺欄的語意不同。 |
| `page.thread.replyNotice` | 只有收到布林值才能顯示目前設定。未提供時，請勿顯示成「已關閉」。資格另看 `page.permissions.canSetReplyNotice`、`canRecommend`。 |
| `page.special?.debate?.myStand` | 0 表示訪客或尚未投票，1 為正方，2 為反方。`null` 表示沒有提供。`special.loaded == false` 時保留未載入狀態。不可用篩選條件或回覆立場代替投票紀錄。 |
| `post.permissions` | `canAppend`、`canPostReview`、`canSelectBestAnswer` 分別為追加、評價回覆及選答資格。`page.postAppendForm` 是本頁共用的空白表單，不代表每一樓都能追加。複製或序列化本頁時不保留表單。 |

一般看帖與只看樓主共用 `ThreadPage`。`findpost` 或其他精簡回應可能缺少互動欄位，需要操作時請重讀一般看帖頁。此版只讀取上述狀態，追加、評價回覆、選答、推薦、提醒切換及辯論投票等操作仍待接入。既有評分和文字投票分別使用 `forum.misc.rate` 與 `forum.misc.votepoll`。

## 版內搜尋與標籤查詢

`search.curforum.post` 必須指定版面。後續分頁沿用同一工作階段的 `searchId`，依 `pagination.hasMore` 決定是否續讀。遇到 404 請讓使用者重新搜尋。全站搜尋仍用 `search.forum.post(SearchPayload(hash, text))`。

```kotlin
import io.github.littlesurvival.YamiboClient
import io.github.littlesurvival.dto.page.SearchPage
import io.github.littlesurvival.dto.payload.SearchPayload
import io.github.littlesurvival.dto.query.SearchQuery
import io.github.littlesurvival.dto.query.TagContentType
import io.github.littlesurvival.dto.query.TagNameQuery
import io.github.littlesurvival.dto.value.FormHash
import io.github.littlesurvival.dto.value.ForumId

suspend fun searchBoard(client: YamiboClient, hash: FormHash, fid: ForumId, text: String) =
    client.search.curforum.post(SearchPayload(hash, text, fid))

suspend fun nextResults(client: YamiboClient, current: SearchPage) =
    if (current.pagination.hasMore == true) {
        client.search.forum.get(SearchQuery(current.searchId, current.pagination.page + 1))
    } else null

suspend fun postsByTag(client: YamiboClient, name: String, page: Int) =
    client.misc.tag.get(TagNameQuery(name, TagContentType.Threads, page))
```

用 `client.misc.tag.index()` 讀標籤清單，`client.misc.tag.count(tag.id)` 取數量。既有 `get(TagQuery(tag.id))` 會讀總覽，按類型分頁可指定 `TagContentType.Threads` 或 `Blogs`。修改主題標籤請看[進階發帖與標籤](#進階發帖與標籤)。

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

以讀帖為例，`client.forum.viewthread.get(ThreadQuery(tid))` 成功時取得 `ThreadPage`。讀取 `page.thread.title`、`post.author.name`、`post.timeCreate.text` 和 `post.permissions.canReply`。顯示正文前檢查 `post.contentVisible` 和 `post.contentState`，受限內容的 `contentHtml` 可能只有提示。SDK 在內部解碼插件原始 JSON。快取公開閱讀內容時請依站點與帳號分開，升級後檢查舊快取格式。私訊、好友備註、解鎖內容、編輯原文與含驗證值的表單只留在當前工作階段，勿寫入日誌或共用快取。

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

若自行載入 `apiDownloadUrl`、`apiSourceUrl`、`apiThumbnailUrl` 或漫畫的 `ComicImage.url`，請只對本站 REST v1 路徑的請求帶入這兩個標頭。不要轉送到一般圖片直連或第三方網站。圖片與下載的每次重新導向都要核對協定、主機和連接埠，離開已授權的站點時不可帶出 Cookie。

`client.forum.attachment.url(aid, noThumb = true, noUpdate = true)` 產生不計次的原檔網址。縮圖用 `client.forum.image.url(aid, 300, 300, type = ForumImageType.FixNone, noCache = true)`，另支援 `FixWr`。寬高同為 0 時請求原圖。上述 `url` 方法只組網址。外部載入器無法取得 SDK 記憶體中的樓層解鎖授權。

### 受保護的圖片與附件

使用 `forum.image.get` 或 `forum.attachment.get` 可沿用 SDK 的登入、App 標頭和解鎖狀態。先解鎖並重讀該樓，從同一樓層取得 `aid` 和 `pid`。`postId` 只選取該樓的 Cookie，不會加到網址。請勿匯出 Cookie 給第三方下載器。

```kotlin
import io.github.littlesurvival.YamiboClient
import io.github.littlesurvival.dto.model.Attachment
import io.github.littlesurvival.dto.model.Post
import io.github.littlesurvival.dto.query.ForumAttachmentQuery
import io.github.littlesurvival.dto.query.ForumImageQuery

suspend fun preview(client: YamiboClient, post: Post, file: Attachment) =
    client.forum.image.get(ForumImageQuery(file.aid, maxBytes = 4 * 1024 * 1024, postId = post.pid))

suspend fun firstChunk(client: YamiboClient, post: Post, file: Attachment) =
    client.forum.attachment.get(
        ForumAttachmentQuery(
            file.aid, maxBytes = 65536, postId = post.pid, noThumb = true, range = 0L..65535L,
        )
    )
```

`maxBytes` 是本次接收檔案的上限。超過上限或回應長度不符會得到 `Failure`。整檔下載省略 `range`。分段下載時，`ForumFileResponse.range` 為實際收到的起迄位元組（含兩端），`totalSize` 是整檔大小。請依回傳範圍繼續下一段，收到 403 或 416 時重讀樓層，勿自動改用原站直連。請依伺服器的私密快取政策處理 `bytes`。

## 網站原生收藏

使用 REST 插件即可。下列操作都不會呼叫 `client.appFavorites`。

| 操作 | 呼叫 | 成功結果 |
|---|---|---|
| 讀取主題收藏 | `client.home.space.favorite.get(FavoriteQuery(FavoriteType.Thread, page))` | `FavoritePage` 的每個項目都有 `favoriteId` 和 `target` |
| 新增主題 | `client.home.spacecp.favorite.post(AddFavoriteQuery(FavoriteTarget.Thread(tid)), FavoritePayload(hash))` | `FavoriteResponse` 的 `favoriteId` 可用於刪除。版面使用 `FavoriteTarget.Forum(fid)` |
| 刪除 | `client.home.spacecp.favorite.post(DeleteFavoriteQuery(favoriteId), DeleteFavoritePayload(hash))` | `FavoriteResponse`，若伺服器沒提供目標類型，`target` 可以為空 |
| 修改說明 | `client.home.spacecp.favorite.post(EditFavoriteQuery(favoriteId), EditFavoritePayload(hash, text))` | 明示 `""` 清空說明，完成後重讀清單 |
| 按目標刪除 | `client.home.spacecp.favorite.post(DeleteFavoriteTargetQuery(target), DeleteFavoritePayload(hash))` | 按類型與物件 ID 刪除本人該筆收藏 |

收藏紀錄的 `FavoriteId` 取自列表或新增結果。可寫入主題 `Thread(tid)`、版面 `Forum(fid)`、群組 `Group(fid)`、日誌 `Blog(blogId)`、具名相簿 `Album(albumId)` 及門戶文章 `Article(articleId)`。目前 PHP 只提供前五種清單，文章請保留新增結果的收藏編號。日誌及相簿新增時須傳擁有者 UID，包括本人空間。刪除不帶擁有者。

```kotlin
import io.github.littlesurvival.YamiboClient
import io.github.littlesurvival.dto.model.FavoriteTarget
import io.github.littlesurvival.dto.payload.FavoritePayload
import io.github.littlesurvival.dto.query.AddFavoriteQuery
import io.github.littlesurvival.dto.value.*

suspend fun favoriteBlog(client: YamiboClient, hash: FormHash, owner: UserId, blogId: BlogId) =
    client.home.spacecp.favorite.post(
        AddFavoriteQuery(FavoriteTarget.Blog(blogId), spaceUserId = owner),
        FavoritePayload(hash),
    )
```

舊的新增與按編號刪除用法仍可用。若以 `when` 窮舉 `FavoriteTarget`，請補 `Article`。窮舉 `FavoriteTarget.Writable` 時也要納入群組、日誌及相簿。`Other` 保留未知類型，僅供讀取。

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
2. 確認 `modes.normal.allowed`。若 `threadTypeRequired` 為真，讓使用者從 `threadTypes` 選一項，送它的 `typeId`。若 `captcha.requiresCaptcha` 或 `captcha.requiresQuestion` 為真，請依下方的驗證流程處理。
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

### 驗證碼、安全問答與點評

新主題、回覆或 `forum.misc.comment.get(PostCommentQuery(tid, pid))` 的 `captcha` 描述同一工作階段的挑戰。僅在 `requiresCaptcha` 或伺服器觸發 `onDemand` 要求時取圖，畫面直接使用 `SeccodeImage.bytes` 與 `contentType`。重新呼叫就會刷新，前一次答案隨即失效。網址有效十分鐘，過期請重取表單。若 `requiresQuestion` 為真，顯示 `question` 並保留對應 hash。兩種驗證可能同時存在。

```kotlin
import io.github.littlesurvival.YamiboClient
import io.github.littlesurvival.dto.model.PostCaptcha
import io.github.littlesurvival.dto.payload.*
import io.github.littlesurvival.dto.query.*
import io.github.littlesurvival.dto.response.PostCommentFormResponse

suspend fun refreshImage(client: YamiboClient, challenge: PostCaptcha) =
    client.misc.seccode.get(challenge)

fun answers(form: PostCaptcha, image: String?, question: String?) = PostVerification(
    captcha = image?.let { CaptchaAnswer(form.captchaHash, it) },
    question = question?.let { SecurityAnswer(form.questionHash, it) },
)

suspend fun sendComment(
    client: YamiboClient, form: PostCommentFormResponse, text: String, verification: PostVerification?,
) = if (form.canSubmit && form.formHash != null) {
    client.forum.post.reply.post(
        PostCommentQuery(form.tid, form.pid),
        PostCommentPayload(requireNotNull(form.formHash), text, verification),
    )
} else null
```

依 `commentLength` 限制文字，`client.forum.misc.commentmore.get(PostCommentListQuery(tid, pid, page))` 可讀後續點評。動態驗證被要求時保留編輯內容，讓使用者驗證後再次確認提交。SDK 不重送已送出的寫入。

### 工作階段與帖子密碼

- 同一登入工作階段使用同一個 client。SDK 只接收成功回應中與目標相符的驗證及解鎖 Cookie，存於記憶體。重匯同一份登入憑證會保留狀態。禁止把原生解鎖 Cookie、表單、驗證答案或原文寫入日誌。驗證圖片的網址會檢查來源、站點路徑和全部參數，不需交給第三方圖片載入器。
- 切帳、登出或將同一個 client 交給另一位訪客前，請呼叫 `client.clearCookies()`，丟棄畫面上的舊表單和私密快取。即使目前是訪客，這個呼叫也會讓舊回應與解鎖授權失效。請勿依賴 `setCookie("")` 來重設工作階段。預設保留 NOX，若要一起清除可傳 `clearNox = true`。
- SDK 在登入憑證變更時移除授權，忽略快照中的舊解鎖值。複製或序列化好友清單與申請頁時不會保留 `formHash`。
- 內建或自訂 NOX 驗證頁只開啟 `WafRecoveryConfig.safeProbeUrl`。`WafBrowserSession.url` 指向該探測頁，`cookieHeader` 固定為空。請勿自行注入登入 Cookie。驗證由 SDK 在同一登入狀態下完成。`clearCookies` 只清理 SDK 管理的狀態，App 自有 WebView 的登出由 App 處理。
- 切換帳號或呼叫 `client.close()` 後，SDK 會捨棄尚未回來的私人資料與解鎖授權。已送出的寫入仍可能生效，請在原帳號下核對。NOX 驗證成功只允許 GET 重送一次。POST 或 multipart 遇到 `WafChallenge` 時保留輸入，不自動重送。
- 樓層為 `ContentState.PasswordLocked` 時，使用同一工作階段的 `formHash`，呼叫 `client.forum.ajax.postpw.post(PostPasswordQuery(tid, pid), PostPasswordPayload(hash, password))`。密碼保留前後空白。成功後重讀原頁與點評，操作資格仍取自新的回應。

### 進階發帖與標籤

| 使用情境 | 資料來源與提交方式 |
|---|---|
| 編輯器 | 讀 `editor` 的 BBCode、圖片、表情、隱藏、媒體、匿名、閱讀權限與定價限制。表情目錄用 `client.misc.smiley.get()`，依 `categories[].items[].code` 插入原生代碼。 |
| 匿名或調整顯示 | 發帖與回覆用 `isAnonymous`。新帖另有 `hiddenReplies`、`reverseOrder`、`price`。無值時省略，有意關閉才傳 `false` 或 `0`。 |
| 儲存草稿 | 先確認本次 `compose.draft?.allowSave == true`，再以 `saveDraft = true` 送出。若無此能力請停止。只有明確回傳 `draft == true` 且識別碼相符才算草稿成功。失敗時先檢查伺服器狀態，不自動改為發表。 |
| 分類資訊 | `threadTypeRequired` 是主題分類。`threadSortRequired` 是分類資訊。確認 `modes.sorted?.allowed == true` 及選定 `threadSorts` 項目的 `supported == true`，依欄位 identifier 建立 `ThreadSortSelection(sortId, listOf(ThreadSortValue(identifier, value)))`。保留原始字串和 0。文字投票不混用分類資訊或售價。 |
| 管理標籤 | `client.forum.tag.get(ThreadTagsQuery(tid))` 讀取現有及最近標籤。若 `canManage == true`，取得同登入的 `formHash` 後呼叫 `client.forum.tag.post(ThreadTagsQuery(tid), SetThreadTagsPayload(hash, names))`。這是整組取代，`emptyList()` 才清空。為兼容不同 X3.5 版本，名稱至少兩個字元、UTF-8 最多 20 位元組，可用文字、數字、空格、底線與連字號，至多五個不同名稱。以回應的 `tags` 為準。 |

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

`imageBytes` 是從系統選檔器讀出的圖片原始位元組。SDK 對 `POST home.php?mod=spacecp&ac=swfupload` 送 `multipart/form-data`，檔案欄名為 `Filedata`，另帶 `formhash`。可選 `albumId`、`title`、`categoryId`。HTTP 201 時取 `value.pictureId`（相簿 `picid`）與 `value.url`。確認圖片非待審、網址可用且版塊的 `compose.editor.allowImageCode` 為真時，可將 `"[img]${value.url}[/img]"` 加進發帖或回覆的 `message`。這會建立一張相簿圖片。之後即使取消發帖，圖片仍在相簿。

**想以附件形式附加 PDF、ZIP 或原圖**。在發帖或回覆的 GET 表單讀取 `attachments.unused`，讓使用者選擇自己的未使用附件。將所選 `aid` 寫入正文，插件在發表時檢查擁有者、附件狀態與版塊權限。

```kotlin
import io.github.littlesurvival.dto.model.UnusedAttachment

fun attachmentTag(file: UnusedAttachment): String {
    val aid = file.aid.value
    return if (file.isImage) "[attachimg]$aid[/attachimg]" else "[attach]$aid[/attach]"
}
```

### 論壇檔案與圖片

以 compose 的 `attachments.uploadSupported`、`filesAllowed`、`imagesAllowed`、`extensions`、`maxSize`、`remainingCount`、`remainingBytes` 為準。缺少剩餘配額時保持未知。以下示範新主題。回覆上傳再給 `threadId`，編輯既有樓層時也要給 `postId`。每次僅上傳一個檔案。

```kotlin
import io.github.littlesurvival.YamiboClient
import io.github.littlesurvival.dto.payload.*
import io.github.littlesurvival.dto.query.*
import io.github.littlesurvival.dto.value.*

suspend fun uploadAttachment(
    client: YamiboClient, fid: ForumId, hash: FormHash, filename: String, bytes: ByteArray,
) = client.misc.swfupload.post(
    ForumAttachmentUploadQuery(fid), ForumAttachmentUploadPayload(hash, UploadFile(filename, bytes)),
)

fun bindAttachment(aid: AttachmentId, description: String) = PostAttachmentChanges(
    attachIds = listOf(aid),
    metadata = listOf(AttachmentMetadata(aid, description = description)),
)
```

- 上傳後的 `aid` 暫時未使用。圖片附有 `thumbnailUrl` 與 `previewUrl`，僅限授權來源。將上例的 `bindAttachment` 結果交給發帖、回覆或編輯 payload 的 `attachments`。內文已有附件標記時，只需送要更新的 `metadata`。省略屬性會保留舊值，空描述或價格與閱讀權限 0 表示清除。相簿的 `picid` 不可當成 `aid`。
- 用 `client.forum.ajax.attachlist.get(ForumAttachmentListQuery(fid, pid))` 讀檔案，圖片則用 `imagelist.get`。未綁定和已綁定分別在 `attachments` 和 `usedAttachments`。編輯表單的 `attachments.used` 才提供各筆 `canDelete`。
- 編輯時明示 `removeAids`，同步移除原文中的引用。單獨刪除用 `client.forum.ajax.deleteattach.post(ForumAttachmentDeleteQuery(fid, pid), ForumAttachmentDeletePayload(hash, aids))`，未用附件不給 `pid`。兩種操作都在建立 payload 時固定刪除清單。若使用者改選，請重新確認後建立新的 payload。每次明示 1 至 100 筆，以回傳的 `deleted` 為準。收到 409 `attachment_changed` 時正文可能已經更新，先刷新確認。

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

## 本人信箱、群聊與公告

`client.home.space.pm.get()` 的每筆 `Conversation` 含 `plid` 與 `pmType`。1 為單人、2 為群聊，舊站可能缺欄。清單上的舊欄位 `pmid` 可能與 `plid` 相同，**不能用於回覆或單封刪除**。單封操作只取同一段單人詳情的 `messages[].pmid`。

```kotlin
import io.github.littlesurvival.YamiboClient
import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.page.*
import io.github.littlesurvival.dto.payload.DeletePrivateMessagePayload
import io.github.littlesurvival.dto.query.GroupMessageQuery
import io.github.littlesurvival.dto.response.DeleteMailboxItemResponse
import io.github.littlesurvival.dto.value.FormHash

suspend fun readGroup(client: YamiboClient, conversation: Conversation, page: Int? = null): YamiboResult<GroupMessagePage> {
    require(conversation.pmType == 2)
    return client.home.space.pm.get(GroupMessageQuery(conversation.plid, page))
}

suspend fun removeOneMessage(
    client: YamiboClient, hash: FormHash, conversation: Conversation,
    page: PrivateMessagePage, message: PrivateMessage,
): YamiboResult<DeleteMailboxItemResponse> {
    require(conversation.pmType == 1 && page.target.uid == conversation.target.uid)
    require(message in page.messages)
    return client.home.spacecp.pm.delete(DeletePrivateMessagePayload(hash, conversation.plid, message.pmid))
}
```

單人對話用 `PrivateMessageQuery(conversation.target.uid, page)`。單人與群聊都可省略頁碼，讓 Discuz 取最新頁。讀取群聊最新非空頁會標記已讀。群聊只支援閱讀。公告清單用 `AnnouncementListQuery(page)`，系統公告的 `author` 可為空。點開才呼叫 `client.home.space.pm.get(AnnouncementQuery(item.announcementId))`，開啟會標記本人該筆已讀。

整段單人對話用 `client.home.spacecp.pm.delete(DeleteConversationPayload(hash, conversation.plid, conversation.target.uid))`，單一公告用 `client.home.spacecp.pm.delete(DeleteAnnouncementPayload(hash, item.announcementId))`。三種移除都只影響本人的信箱。群聊詳情及單人刪除依賴 UCenter MySQL 直連，刪除另需交易支援。收到 `503 pm_storage_unavailable` 時保留錯誤，不改用其他刪除方式。

## 本人資料、簽名與頭像

公開展示走 `client.home.space.profile`。本人編輯走 `client.home.spacecp.profile`，可使用 `EditProfileQuery(ProfileSection.Info)` 限定分組。先依表單的 `fields`、`choices`、`readOnly`、`pending` 及 `signature` 呈現可用控制項。編輯簽名使用 `signatureRaw` 的 BBCode。伺服器回傳的公開 HTML 不適合作為編輯原文。

```kotlin
import io.github.littlesurvival.YamiboClient
import io.github.littlesurvival.dto.model.ProfilePrivacy
import io.github.littlesurvival.dto.payload.*
import io.github.littlesurvival.dto.response.AvatarFormResponse
import io.github.littlesurvival.dto.response.ProfileFormResponse
import io.github.littlesurvival.dto.value.ProfileFieldId

suspend fun saveInterestPrivately(client: YamiboClient, form: ProfileFormResponse, value: String) =
    client.home.spacecp.profile.post(
        UpdateProfilePayload(
            form.formHash,
            fields = listOf(ProfileFieldChange.Text(ProfileFieldId.Interest, value)),
            privacy = listOf(ProfilePrivacyChange(ProfileFieldId.Interest, ProfilePrivacy.Private)),
        ),
    )

suspend fun replaceAvatar(
    client: YamiboClient, form: AvatarFormResponse, file: UploadFile, crop: AvatarCrop? = null,
) = client.home.spacecp.avatar.post(AvatarUploadPayload(form.formHash, file, crop))
```

只送有修改的欄位。省略 `signature` 或 `customStatus` 會保留原值，明示空字串才清除。多選以 `ProfileFieldChange.Multiple(id, selected)` 送出，空清單為清除。`ProfileBirthdayChange(year = year)` 僅改年份，0 代表清除該分量。待審內容不會回填進表單，依 `updated` 和 `pending` 分開呈現結果，避免把已發表的值整份送回。

`client.home.spacecp.avatar.get()` 的頭像表單提供格式、檔案大小和像素上限。傳 `AvatarCrop(x, y, width, height)` 使用原圖左上起算的像素，不傳則使用整張圖。移除用 `client.home.spacecp.avatar.delete(DeleteAvatarPayload(hash))`。使用回應的 `avatars.big`、`middle`、`small` 刷新顯示，保留網址的快取參數。外站圖片不帶登入憑證。503 可能代表遠端結果未明，先重讀表單，切勿自動重送。

## 日誌、分類與留言

日誌廣場使用 `BlogView.All`。先從清單的 `categories` 取得站方分類，再以 `categoryId` 篩選。省略或傳入 `BlogCategoryId(0)` 可取消篩選，正整數只適用於廣場，最大值為 65535。若伺服器忽略指定分類，SDK 會回傳 `Failure`。作者自訂的分類另用 `classId`。

摘要與詳情的 `categoryName` 在未分類或分類已刪除時為空字串。`isPinned` 表示作者空間的置頂狀態。摘要的 `canEdit`、`canDelete`、`canStick` 及詳情的 `permissions` 分別控制操作。已置頂的日誌也可能暫時無權更改置頂。

使用同一登入狀態下取得的 `formHash`，明確指定要置頂或取消。成功後讀取 `BlogWriteResponse.isPinned`。若無法確認結果，請重新讀取詳情，避免重送寫入。

先以 `home.spacecp.blog.get()` 取得新增表單，編輯則用 `get(EditBlogQuery(blogId))`。保留 `blog.message` 的原文和當次 `formHash`。詳情的 `messageRaw` 只會提供給可編輯的人。顯示隱私設定時看 `canChangePrivacy == true`，刪除看 `canDelete == true`，不得由作者身分推算。

```kotlin
import io.github.littlesurvival.YamiboClient
import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.model.BlogPrivacy
import io.github.littlesurvival.dto.model.BlogSummary
import io.github.littlesurvival.dto.payload.*
import io.github.littlesurvival.dto.query.*
import io.github.littlesurvival.dto.response.*
import io.github.littlesurvival.dto.value.*

suspend fun categoryBlogs(client: YamiboClient, id: BlogCategoryId) =
    client.home.space.blog.get(BlogListQuery(view = BlogView.All, categoryId = id))

suspend fun setPin(client: YamiboClient, blog: BlogSummary, hash: FormHash, pinned: Boolean) =
    if (blog.canStick == true) client.home.spacecp.blog.post(
        SetBlogPinQuery(blog.blogId), SetBlogPinPayload(hash, pinned),
    ) else null

suspend fun createForReaders(
    client: YamiboClient, form: BlogFormResponse, text: String, readers: List<String>,
) = client.home.spacecp.blog.post(
    CreateBlogPayload(form.formHash, text, BlogPrivacy.Readers(readers), subject = "閱讀筆記"),
)

suspend fun renameBlog(client: YamiboClient, form: BlogFormResponse, newTitle: String) =
    client.home.spacecp.blog.post(
        EditBlogQuery(form.blog.blogId), UpdateBlogPayload(form.formHash, subject = newTitle),
    )

suspend fun unlockBlog(
    client: YamiboClient, id: BlogId, hash: FormHash, password: String,
    rejection: YamiboResult.ApiFailure,
) = if (rejection.requiresBlogPassword) {
    client.home.misc.inputpwd.post(BlogPasswordPayload(hash, id, password))
} else null
```

- 新建要選 `BlogPrivacy.Public`、`Friends`、`Readers(names)`、`Private` 或 `Password(password)`。指定讀者用會員名稱，若找不到對應帳號，伺服器可能改為私密。局部更新省略 `privacy` 才能保留原有密碼或讀者。舊 `CreatePrivateBlogPayload` 與 `UpdatePrivateBlogPayload` 一律為 `friend=3`，適用私人同步。
- `UpdateBlogPayload` 省略的欄位維持現值。清空標籤明示 `tags = emptyList()`，重新開放留言傳 `noReply = false`，移回未分類傳 `BlogClassSelection.Existing(BlogClassId(0))`。分類選項在表單的 `classes`，站方分類見 `categories` 與 `categoryRequired`。建立成功仍可能沒有 `blogId`，請重讀本人列表核對，避免重複建立。
- 密碼解鎖只在詳情的 403 `resource_private` 含明確 `password_required=true` 時提示。成功後重讀 `client.home.space.blog.get(BlogDetailQuery(id))`。授權最長一小時，隨目前登入失效。不得因看到私人日誌拒絕就猜測需要密碼。
- 日誌和留言可以傳 `PostVerification`。若無法取得日誌或留言專用的驗證題目，請保留輸入，不能以論壇驗證碼代替。

| 操作 | Kotlin 呼叫 |
|---|---|
| 本人日誌分類 | `client.home.spacecp.blogClass.get()`。同一物件提供 `add(BlogClassPayload(hash, name))`、`edit(BlogClassQuery(classId), BlogClassPayload(hash, newName))`、`delete(BlogClassQuery(classId), DeleteBlogClassPayload(hash))`。刪除後讀 `unclassifiedCount`。 |
| 留言與回覆 | 在 `client.home.spacecp.comment` 呼叫 `post(BlogCommentQuery(id, replyTo = cid), BlogCommentPayload(hash, text))`。新增不給 `replyTo`，回應 `commentId` 才是新留言的 ID。 |
| 編輯與刪除留言 | `val q = EditBlogCommentQuery(id, cid)`，用 `get(q)` 的 `comment.message` 及 `formHash`。修改用 `post(q, EditBlogCommentPayload(hash, text))`，刪除用 `delete(q, DeleteBlogCommentPayload(hash))`。檢查 `moderated` 和各留言的 `contentVisible`、`canReply`、`canEdit`、`canDelete`。 |
| 其他空間留言 | `post(SpaceCommentQuery(SpaceCommentTarget.Photo(pictureId)), BlogCommentPayload(hash, text))`。另有 `Share(shareId)`、`Wall(userId)` 和 `Blog(blogId)`。編刪只支援日誌留言。 |

## 本人相簿及照片

`AlbumId(0)` 在 SDK 表示預設相簿。同一個 `AlbumPhotosQuery` 可交給論壇選圖或相簿管理，SDK 處理不同的預設相簿參數。單張相片 ID 用 `AlbumPictureId`。待審照片可能只有 ID、狀態和空網址，請等審核通過、URL 可用再插入文章。

```kotlin
import io.github.littlesurvival.YamiboClient
import io.github.littlesurvival.dto.model.*
import io.github.littlesurvival.dto.payload.*
import io.github.littlesurvival.dto.query.*
import io.github.littlesurvival.dto.value.*

suspend fun choosePhoto(client: YamiboClient, album: AlbumId, page: Int) =
    client.forum.post.albumphoto.get(AlbumPhotosQuery(album, page, perPage = 20))

suspend fun createPrivateAlbum(client: YamiboClient, hash: FormHash, name: String) =
    client.home.spacecp.album.post(CreateAlbumPayload(hash, name, AlbumPrivacy.Private))

suspend fun moveConfirmed(
    client: YamiboClient, source: EditAlbumPhotoQuery, hash: FormHash,
    destination: AlbumId, userApprovedVisibilityChange: Boolean,
) = client.home.spacecp.album.move(
    source, MoveAlbumPhotoPayload(hash, destination, allowVisibilityChange = userApprovedVisibilityChange),
)
```

1. `home.spacecp.upload.get()` 和 `home.spacecp.swfupload.get()` 讀取上傳設定。查看 `config.formHash`、`spaceQuota`、`categories` 與 `categoryRequired`。無上限的配額會回傳 null，剩餘 0 代表已用完。舊版沒有 `spaceQuota` 時餘額未知。
2. 上傳至已有相簿用 `UploadPayload(hash, file, albumId = albumId)`。傳 `newAlbumName` 會重用同名相簿，否則建立**公開**相簿，不可同傳 `albumId`。若需私密，請先用上例明確建簿，檢查 `created` 和回讀隱私後再上傳。
3. `home.space.album.get()` 回傳分頁列表和 `defaultAlbum`。傳 `AlbumPhotosQuery(albumId)` 讀整簿，傳 `AlbumPhotoQuery(pictureId)` 讀單張。`home.spacecp.album.get()` 讀新增表單，傳 `EditAlbumQuery(albumId)` 取編輯表單。局部修改用 `post(query, UpdateAlbumPayload(hash, description = ""))`，只清空描述。
4. 照片管理使用 `val q = EditAlbumPhotoQuery(albumId, pictureId)` 和 `home.spacecp.album.get(q)`。依照片各操作資格呼叫 `post(q, UpdateAlbumPhotoPayload(hash, title))`、`setCover(q, SetAlbumCoverPayload(hash))`、`move` 或 `delete(q, DeleteAlbumPhotoPayload(hash))`。
5. 刪簿必須指明照片去向。保留照片使用 `delete(DeleteAlbumQuery(albumId), DeleteAlbumPayload(hash, AlbumPhotoDestination.MoveTo(destination)))`，只有 `AlbumPhotoDestination.DeletePhotos` 會連照片刪除。移動或刪簿轉移收到可見性衝突時，請先展示新舊範圍，使用者明確確認後才能設定 `allowVisibilityChange = true`。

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

高風險回歸涵蓋切帳與關閉後的延遲回應、授權撤銷、前後景驗證、私人表單和信箱、提交中斷、刪除與移動的目標核對，以及寫入不自動重送。若 SDK 回傳 `YamiboResult.Failure` 表示無法核對操作或目標，請重新讀取相關資料，確認結果後再決定是否操作。

Windows 執行 `./gradlew.bat :library:jvmTest :library:testAndroidHostTest`。JVM 預設使用 JSON 樣本、模擬請求與本機 HTTP 伺服器。獨立書架整合測試需要另行提供一次性本機 Discuz 帳號。手動測試 `FetchTest` 可能對正式站寄送私訊、投票、評分及變更收藏，只有指定 `YAMIBO_RUN_LIVE_TESTS=1` 才會執行。
