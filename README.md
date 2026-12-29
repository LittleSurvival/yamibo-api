# yamibo-api

A Kotlin Multiplatform client for the [Yamibo forum](https://bbs.yamibo.com/). Share forum browsing, posting, search and messaging across Android, iOS and JVM with one Kotlin API.

[繁體中文](#繁體中文) · [Examples](#examples) · [Integration guide](docs/rest-app-guide.md) · [Maven Central](https://central.sonatype.com/artifact/io.github.littlesurvival/yamibo-api) · [Changelog](CHANGELOG.md)

## English

Use `YamiboClient` from your shared code. Its suspending functions return typed pages, including posts, attachments, pagination and the actions available to the current reader. Post bodies retain their HTML so your app can render them.

Keep one client per session. Pass the signed-in user's Cookie header to `setCookie()` and call `close()` when you retire the client. Android and iOS identify the platform automatically. For JVM tests, set `appPlatform` explicitly.

## 繁體中文

`yamibo-api` 是[百合會論壇](https://bbs.yamibo.com/)的 Kotlin Multiplatform 用戶端。Android、iOS 和 JVM 可以共用同一份 Kotlin 程式碼來看帖、發文、搜尋與收發私訊。

`YamiboClient` 透過協程回傳具體的 Kotlin 型別。讀取主題時，可以直接取得每一樓的正文、附件、分頁資訊和目前使用者能做的操作。正文保留 HTML，方便 App 自行排版。

同一個工作階段共用一個 Client。登入後以 `setCookie()` 傳入 Cookie，結束使用時呼叫 `close()`。Android 和 iOS 會自動帶入平台資訊，JVM 測試請自行指定 `appPlatform`。

## Examples

**Gradle Kotlin DSL** · Add to `commonMain` or your app module. 加入 `commonMain` 或 App 模組的相依套件。

```kotlin
dependencies {
    implementation("io.github.littlesurvival:yamibo-api:2.0.4")
}
```

**Read a thread** · 讀取主題

```kotlin
import io.github.littlesurvival.YamiboClient
import io.github.littlesurvival.core.mapSuccess
import io.github.littlesurvival.dto.query.ThreadQuery
import io.github.littlesurvival.dto.value.ThreadId

suspend fun threadTitle(client: YamiboClient, tid: Int) =
    client.forum.viewthread.get(ThreadQuery(ThreadId(tid)))
        .mapSuccess { it.thread.title }
```

**List forums** · 列出版塊

```kotlin
import io.github.littlesurvival.YamiboClient
import io.github.littlesurvival.core.mapSuccess

suspend fun forums(client: YamiboClient) =
    client.forum.index.get()
        .mapSuccess { page -> page.categories.flatMap { it.forums } }
```

`mapSuccess` transforms a successful response and passes through `ApiFailure`, `Failure` and `WafChallenge`.

`mapSuccess` 只轉換成功的結果，呼叫端仍可分別處理伺服器拒絕、連線或解碼錯誤，以及網站驗證。

## Documentation · 文件

[Editing posts · 編輯與刪帖](docs/rest-app-guide.md#作者編輯與刪帖) · [Attachments · 附件](docs/rest-app-guide.md#論壇檔案與圖片) · [Search · 搜尋](docs/rest-app-guide.md#版內搜尋與標籤查詢) · [Messaging · 信箱](docs/rest-app-guide.md#本人信箱群聊與公告) · [License · 授權](LICENSE)
