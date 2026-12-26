# Yamibo App 的 REST SDK 用法

本頁適用於 `io.github.littlesurvival:yamibo-api:2.0.0`，搭配 [App 專用 REST 插件 0.0.6](https://github.com/Yamibo300/yamibo-dicuz-plugins/releases/tag/yami_restful_api-app-only-v0.0.6)。除獨立書架外，以下 URL 都相對於站點的 `/source/plugin/yami_restful_api/v1/`。範例在協程內呼叫，使用同一個已設定登入 Cookie 的 `YamiboClient`。

## 從 1.x 遷移到 2.0

2.0 只提供插件的 JSON API。請把所有 `fetch*` 與舊 `votePoll` 呼叫改成下表的 REST 方法，並改用各方法的回應模型。站點缺少插件或誤回網頁時，SDK 不會改抓 HTML。表格中的 `fid`、`tid`、`pid`、`uid` 等均為 `dto.value` 的識別碼型別。

| 1.x 方法 | 2.0 用法 |
|---|---|
| `fetchHomePage` | `client.forum.index.get()` |
| `fetchForumById`、`fetchConstantForum` | `client.forum.forumdisplay.get(ForumDisplayQuery(fid))`。版面常數可取 `YamiboForum.SEA.forumId`。 |
| `fetchThreadById`、`fetchExtractTagsInThreadById` | `client.forum.viewthread.get(ViewThreadQuery(tid))`。標籤在 `thread.tags`。 |
| `fetchFindPost` | `client.forum.redirect.findpost.get(FindPostQuery(pid, tid))` |
| `fetchTagPageById` | `client.misc.tag.get(TagQuery(tagId))` |
| `fetchSearch`、`fetchSearchById` | `client.search.forum.post(SearchRequest(hash, query))`、`client.search.forum.get(searchId, page)` |
| `fetchProfileInfo` | `client.home.space.profile.get(uid)`。省略 UID 查自己。 |
| `fetchUserSpaceThreads`、`fetchUserSpaceThreadReplies` | `client.home.space.thread.get(uid)`、`client.home.space.thread.get(uid, SpaceThreadType.Reply)` |
| `fetchUserSpaceMyBlogs`、`fetchUserSpaceFriendBlogs`、`fetchUserSpaceViewAllBlogs` | `client.home.space.blog.get(BlogListQuery(view = BlogView.Mine))`，也可用 `Friends` 或 `All`。 |
| `fetchBlogPage` | `client.home.space.blog.get(BlogDetailQuery(blogId))` |
| `fetchAddPrivtaeBlog`、`fetchUpdateBlog`、`fetchDeleteBlog` | `client.home.spacecp.blog.post(...)`，依操作分別使用建立、編輯、刪除的請求型別。 |
| `fetchBlogComment`、`fetchCommentPost` | 日誌留言用 `client.home.spacecp.comment.post(...)`，樓層點評用 `client.forum.post.reply.post(PostCommentQuery(tid, pid), request)`。 |
| `fetchUserSpaceFriends`、`fetchAddFriendPopoutScreen`、`fetchAddFriend` | `client.home.space.friend.get()`、`client.home.spacecp.friend.get(uid)`、`client.home.spacecp.friend.post(uid, request)` |
| `fetchUserSpaceNotices` | `client.home.space.notice.get(page)` |
| `fetchUserSpacePrivateMessages`、`fetchPrivateMessagePage`、`fetchSendPrivateMessage` | `client.home.space.pm.get()`、`client.home.space.pm.get(uid)`、`client.home.spacecp.pm.post(...)` |
| `fetchFavoritePage`、`fetchAddFavorite`、`fetchRemoveFavorite` | 原站收藏用 `client.home.space.favorite.get(FavoriteType.Thread)` 和 `client.home.spacecp.favorite.post(...)`。獨立書架另需部署 `yami_app_favorites`。 |
| `fetchRatePopoutPage`、`fetchRatePost`、`fetchRateResultPopoutPage` | `client.forum.misc.rate.get(RateQuery(tid, pid))`、`client.forum.misc.rate.post(...)`、`client.forum.misc.viewratings.get(RateQuery(tid, pid))` |
| `fetchViewVoters`、`votePoll` | `client.forum.misc.viewvote.get(tid)`、`client.forum.misc.votepoll.post(...)` |
| `fetchSignPage`、`fetchSignAction` | 暫不提供。每日簽到與補簽需待站方提供插件接口。 |

`YamiboResult` 的四種結果為 `Success`、`ApiFailure`、`Failure` 和 `WafChallenge`。請從 `ApiFailure.statusCode`、`code`、`reason` 和 `details` 辨識插件錯誤，移除舊的 `NotLoggedIn`、`Maintenance` 和 `NoPermission` 分支。網路或解碼問題由 `Failure` 表示。

## App 請求標頭

Android 與 iOS 的 REST 請求會自動帶上 `Yamibo-Client: app` 和對應的 `Yamibo-Platform: android` 或 `Yamibo-Platform: ios`，不傳版本號。標頭只用來識別客戶端，會員權限仍由 Discuz 判定。獨立書架與 WAF 探測請求不附加這兩個標頭。

JVM 預設不宣告行動平台。驗收時可用 `YamiboClient(apiBaseUrl = localUrl, appPlatform = YamiboClient.AppPlatform.ANDROID)` 或改用 `YamiboClient.AppPlatform.IOS`。要求標頭的插件會對缺少或不符合要求的請求回傳 HTTP 403，SDK 對應為 `YamiboResult.ApiFailure`，錯誤碼為 `app_client_required`。

若自行載入 `apiDownloadUrl`、`apiSourceUrl`、`apiThumbnailUrl` 或漫畫的 `ComicImage.url`，請只對本站 REST v1 路徑的請求帶入這兩個標頭。不要轉送到一般圖片直連或第三方網站。

## 同步 App 書架

`client.appFavorites` 使用同一站點、同一份 Cookie，直接呼叫獨立插件 `/source/plugin/yami_app_favorites/api.php`。若 Discuz 裝在子目錄，請把子目錄一併放入 `YamiboClient(apiBaseUrl = "https://forum.example/bbs/source/plugin/yami_restful_api/v1/")`。

1. 以 `client.appFavorites.site` 和登入 UID 區分本機書架。首次呼叫 `snapshot()`，之後呼叫 `changes(epoch, since)`。有 `next_page_token` 時傳入同一方法的 `pageToken`，SDK 在續頁只送操作名和 token。每頁都核對帳號、epoch 和版本，末頁才替換快取。插件 1.2.0 會在首頁比對 Discuz 原生帖子收藏。若讀取結果缺少 `reset_rev`，先升級插件再啟用自動寫入。
2. 用 `FavoriteIds.rss(query, scopeFid)` 算出訂閱 ID。批次中的 `query` 保留原文，局部編輯以 `JsonNull` 表示清除封面，省略欄位則保留原值。
3. 寫入前用 `session()` 核對 UID 並取得 formhash。將 `FavoriteBatch.encode()` 的字串存入待送佇列，再呼叫 `mutate(formhash, batch)`。回執遺失時沿用原字串，避免重新序列化改變雜湊。收到回執後從原本的讀取版本繼續取得增量。新增帖子和移除同帖最後一個版本會一併更新網站收藏，無須再呼叫原站增刪接口。僅上傳使用者可編輯的資料，`native_linked` 與 `serial_status` 由插件管理。
4. 刷新全部收藏時呼叫 `refresh(formhash, expectedUid, epoch, baseRev, afterTid)`。第一批省略 `afterTid`，後續使用回應的 `committed_rev` 和 `next_tid`，直到 `next_tid` 為 null。每批最多 100 個不同 tid。累加 `checked`、`updated` 和 `skipped`，從原讀取版本取得卡片更新。手選的可攜封面應同時提交 `cover_manual=true`，改回自動封面時提交 false。
5. 初始化前先取最新書櫃，確認本機已無待送操作，顯示影響範圍和 `next_reset_at_ms`。使用者確認後以該版號呼叫 `reset(formhash, expectedUid, epoch, baseRev)`。成功後重新抓快照。逾時先讀回狀態，切勿自動重送初始化。版本衝突時重新取得預覽並再確認。插件拒絕時，從 `YamiboResult.ApiFailure` 取得錯誤碼和詳細資料。

## 發一個普通主題

1. 打開編輯器時呼叫 `client.forum.post.newthread.get(ForumId(2))`。成功時的 `value` 包含這個帳號在該版塊的 `formHash`、可選分類、字數限制、驗證要求，以及本人未使用的附件。
2. 確認 `modes.normal.allowed`。若 `threadTypeRequired` 為真，讓使用者從 `threadTypes` 選一項，送它的 `typeId`。若 `captcha.seccode` 或 `captcha.secqaa` 為真，請依下方的驗證流程處理。
3. 使用者按下「發表」時，將標題、正文和表單資料送到同一版塊。以下函數接收編輯器已收集好的輸入。

```kotlin
import io.github.littlesurvival.YamiboClient
import io.github.littlesurvival.dto.value.ForumFilterTypeId
import io.github.littlesurvival.rest.forum.post.PostVerification
import io.github.littlesurvival.rest.forum.post.newthread.NewThreadComposeResponse
import io.github.littlesurvival.rest.forum.post.newthread.NewThreadRequest

suspend fun publishThread(
    client: YamiboClient,
    compose: NewThreadComposeResponse,
    subject: String,
    message: String,
    typeId: ForumFilterTypeId? = null,
    verification: PostVerification = PostVerification(),
) = client.forum.post.newthread.post(
    compose.forum.fid,
    NewThreadRequest(
        formHash = compose.formHash,
        subject = subject,
        message = message,
        typeId = typeId,
        verification = verification,
    ),
)
```

普通帖送到 `POST forum.php?mod=post&action=newthread&fid=2&special=0`。Ktor 以 `application/x-www-form-urlencoded` 編碼表單，中文、換行、`&` 和 `+` 可以直接放入字串。成功的 `YamiboResult.Success.value` 有 `tid`（新主題）、`pid`（首帖）、`url` 和 `moderated`；`moderated == true` 代表已收件待審。插件拒絕時可從 `YamiboResult.ApiFailure` 讀取 `statusCode`、`code`、`reason`。POST 逾時或斷線時，先確認帖子是否已建立，再讓使用者決定是否重送。

| 場景 | 需要填的資料 |
|---|---|
| 普通主題 | URL 帶 `fid`。表單帶 `formhash`、`subject`、`message`。可選 `typeid`、`readperm`、`usesig`。 |
| 驗證圖片／安全問答 | `PostVerification(captcha = CaptchaAnswer(hash, answer), question = SecurityAnswer(hash, answer))`。兩項分別取編輯器的 `seccodehash`、`secqaahash`，按實際要求填寫。 |
| 文字投票 | 開啟編輯器時用 `get(forumId, poll = true)`，確認 `modes.poll.allowed`；送出時設定 `NewThreadRequest.poll = TextPoll(options = listOf("選項一", "選項二"))`。SDK 自動選 `special=1` 並送多個 `polloption[]`。期限欄位以天為單位。 |

**需要驗證時**，Discuz 還會核對簽發這次題目時的 Cookie。SDK 負責編碼 `PostVerification`，目前的 `YamiboClient` 使用呼叫端設定的 Cookie，沒有自動接收驗證頁的新 Cookie。App 可以在已登入的 WebView 開原站編輯器，讓使用者完成驗證並發表。若 App 自行整合驗證畫面，取得題目、顯示 `seccodeUrl` 或 `question` 時要共用該站的 Cookie 工作階段；將同一題目的 hash、答案及更新後的完整 Cookie（`client.setCookie(...)`）用於送出。

## 上傳圖片與使用論壇附件

**手機剛選了一張照片，想插在內文**。用相簿上傳取得圖片 URL。先以 `client.home.spacecp.swfupload.get()` 讀取 `value.data`，其中有 `enabled`、允許的副檔名、`maxImageSize`（bytes）及可選相簿。上傳使用相同登入工作階段的 `formHash`，可取自發帖表單，或取自 `client.home.spacecp.appsession.get()` 的會員回應。訪客的 `formHash` 是 `null`。

```kotlin
import io.github.littlesurvival.YamiboClient
import io.github.littlesurvival.dto.value.FormHash
import io.github.littlesurvival.rest.home.spacecp.swfupload.AlbumUploadFile
import io.github.littlesurvival.rest.home.spacecp.swfupload.AlbumUploadRequest

suspend fun uploadCover(client: YamiboClient, hash: FormHash, imageBytes: ByteArray) =
    client.home.spacecp.swfupload.post(
        AlbumUploadRequest(
            formHash = hash,
            file = AlbumUploadFile("cover.jpg", imageBytes),
            title = "封面",
        )
    )
```

`imageBytes` 是從系統選檔器讀出的圖片原始位元組。SDK 對 `POST home.php?mod=spacecp&ac=swfupload` 送 `multipart/form-data`，檔案欄名為 `Filedata`，另帶 `formhash`。可選 `albumId`、`title`、`categoryId`。HTTP 201 時取 `value.pictureId`（相簿 `picid`）與 `value.url`。版塊的 `compose.editor.allowimgcode` 為真時，可將 `"[img]${value.url}[/img]"` 加進發帖或回覆的 `message`。這會建立一張相簿圖片；之後即使取消發帖，圖片仍在相簿。

**想以附件形式附加 PDF、ZIP 或原圖**。在發帖或回覆的 GET 表單讀取 `attachments.unused`，讓使用者選擇自己的未使用附件。將所選 `aid` 寫入正文，插件在發表時檢查擁有者、附件狀態與版塊權限。

```kotlin
import io.github.littlesurvival.rest.forum.post.UnusedAttachment

fun attachmentTag(file: UnusedAttachment): String {
    val aid = file.aid.value
    return if (file.isImage) "[attachimg]$aid[/attachimg]" else "[attach]$aid[/attach]"
}
```

此版本的發帖表單回傳 `attachments.upload_supported=false`。新選的 PDF、ZIP 等論壇附件，現階段要透過 Discuz 原生編輯器上傳；若附件保留為未使用狀態，可重新取得 compose 清單後選取。相簿上傳只產生 `picid`，而 `[attach]`、`[attachimg]` 必須填論壇附件的 `aid`。發帖 POST 本身只接收文字表單。

## 回覆、樓層點評、日誌與私訊

下表的 `hash` 來自當前登入工作階段。回覆前呼叫 `client.forum.post.reply.get(query)` 可取得該次表單與驗證要求；`reply.post` 也接受 `PostVerification`。

| 想做的事 | Kotlin 呼叫 |
|---|---|
| 新增回帖樓層 | `client.forum.post.reply.post(ReplyQuery(fid, tid), ReplyRequest(hash, "正文"))` |
| 引用某一樓回覆 | `client.forum.post.reply.post(ReplyQuery(fid, tid, quotePostId = pid), ReplyRequest(hash, "正文"))`。插件用 `pid` 找原文。 |
| 在某樓下方點評 | `client.forum.post.reply.post(PostCommentQuery(tid, pid), PostCommentRequest(hash, "點評"))` |
| 建立私人日誌 | `client.home.spacecp.blog.post(CreatePrivateBlogRequest(hash, "標題", "正文", BlogClassSelection.Existing(BlogClassId(0))))`。現有 SDK 送 `friend=3`（僅自己可見）。 |
| 留言到日誌 | `client.home.spacecp.comment.post(blogId, BlogCommentRequest(hash, "留言"))` |
| 發私訊 | `client.home.spacecp.pm.post(SendPrivateMessageQuery(userId), SendPrivateMessageRequest(hash, "訊息"))` |

日誌留言的 `id` 和 `idtype=blogid` 由 SDK 同時寫入網址與表單，呼叫方式不變。App-only REST 0.0.5 也接受舊版 SDK 只在網址指定目標的請求。兩處目標不一致時回 400，日誌已關閉留言時回 403。

## 只看樓主、漫畫排序與日期

| 想取得的內容 | Kotlin 呼叫及結果 |
|---|---|
| 登入帳號與未讀提示 | `client.home.spacecp.appsession.get()` 回傳 `user`、`formHash`、`unread.pm` 與 `unread.notice`。查詢保留原未讀狀態。 |
| 小說只看樓主 | `client.forum.viewthread.read(tid, page = 1, reverse = true)`。插件辨識樓主，保留首樓在第一頁開頭，接著由新到舊列出可見的樓主回覆。每樓的 `message` 是 HTML。 |
| 漫畫章節目錄 | `client.forum.viewthread.comiccatalog.get(tid, page = 1, reverse = true)`。從同作品任一話的 `tid` 取得倒序候選章節。 |
| 漫畫單話圖片 | `client.forum.viewthread.comicpages.get(tid, page = 1)`。每張圖片有 `pid`、`url`、`occurrence`、`number`。 |

這三個閱讀接口預設 `reverse = false`，送出 `ordertype=0` 取得正序。指定 `reverse = true` 會送出 `ordertype=1`。只看樓主的排序值在 `pagination.orderType`（JSON 的 `pagination.order_type`），漫畫則在 `orderType`（JSON 的 `ordertype`）。漫畫倒序會先反轉整份結果再切頁，同一章或圖片的 `number` 始終是正序編號。

只看樓主倒序時，第一頁會額外帶上首樓，最多可收到 `pagination.pageSize + 1` 筆。`totalPosts` 包含首樓，`totalPages` 依樓主回覆數計算，至少一頁。翻頁請以回應的 `pagination.totalPages` 為準。

升級時請同步更新插件與 SDK。漫畫請求中原有的 `order = ComicOrder.Desc` 改用 `reverse = true`，原有的 `ComicOrder.Asc` 可直接省略。

完整日期時間字串使用 Discuz 時區的 `YYYY-MM-DD HH:mm:ss`，只有日期時使用 `YYYY-MM-DD`。有對應 Unix 時間戳時 SDK 保留數值。帖子與日誌正文則保留原有 HTML。

置頂回覆依插件回傳的順序保留。請用 `pid` 識別回覆，`isPinned` 對應 JSON 的 `is_stick`。原樓層編號 `number` 為 0 時，保留回覆並隱藏樓層標籤。

## 測試範圍

`./gradlew :library:jvmTest` 預設使用 JSON 樣本、模擬請求與本機 HTTP 伺服器。獨立書架整合測試需要另行提供一次性本機 Discuz 帳號。手動測試 `FetchTest` 可能對正式站寄送私訊、投票、評分及變更收藏，只有指定 `YAMIBO_RUN_LIVE_TESTS=1` 才會執行。
