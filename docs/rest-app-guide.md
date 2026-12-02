# Yamibo App 的 REST SDK 用法

本頁適用於 `yamibo-api` 的 `1.1.27-restful-api` 分支，對應插件的 [yamibo-app-only-v0.1.0](https://github.com/Yamibo300/yamibo-dicuz-plugins/tree/yamibo-app-only-v0.1.0)。以下 URL 都相對於站點的 `/source/plugin/yami_restful_api/v1/`。範例在協程內呼叫，使用同一個已設定登入 Cookie 的 `YamiboClient`。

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

## 只看樓主、漫畫排序與日期

| 想取得的內容 | Kotlin 呼叫及結果 |
|---|---|
| 登入帳號與未讀提示 | `client.home.spacecp.appsession.get()` 回傳 `user`、`formHash`、`unread.pm` 與 `unread.notice`。查詢保留原未讀狀態。 |
| 小說只看樓主 | `client.forum.viewthread.read(tid, page = 1)`。插件從主題判斷樓主，回傳有權閱讀的樓主樓層。每一樓的 `message` 是 HTML。樓主自己回應讀者的樓層也會出現。 |
| 漫畫章節目錄 | `client.forum.viewthread.comiccatalog.get(tid, page = 1, order = ComicOrder.Desc)`。從同作品任一話的 `tid` 取得候選章節。 |
| 漫畫單話圖片 | `client.forum.viewthread.comicpages.get(tid, page = 1, order = ComicOrder.Asc)`。每張圖片有 `pid`、`url`、`occurrence`、`number`。 |

漫畫預設為 `ComicOrder.Asc`。切換為 `Desc` 會先反轉整份結果，再切頁；同一章或同一張圖片的 `number` 始終是正序編號。完整日期時間字串使用 Discuz 時區的 `YYYY-MM-DD HH:mm:ss`，只有日期時使用 `YYYY-MM-DD`；有對應 Unix 時間戳時 SDK 保留數值。帖子與日誌正文則保留原有 HTML。
