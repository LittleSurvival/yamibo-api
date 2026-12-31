# yamibo-api

[![Maven Central](https://img.shields.io/maven-central/v/io.github.littlesurvival/yamibo-api?label=Maven%20Central)](https://central.sonatype.com/artifact/io.github.littlesurvival/yamibo-api)
[![Kotlin Multiplatform](https://img.shields.io/badge/Kotlin-Multiplatform-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/multiplatform/)
[![Platforms](https://img.shields.io/badge/platforms-Android%20%7C%20iOS%20%7C%20JVM-355B82)](#installation)

An unofficial Kotlin Multiplatform client for the [Yamibo forum](https://bbs.yamibo.com/). Use the same Kotlin code to browse threads, publish posts and manage a member's account on Android, iOS and the JVM.

[繁體中文](#繁體中文) · [Installation](#installation) · [Quick start](#quick-start) · [API guide](docs/rest-app-guide.md) · [Changelog](CHANGELOG.md)

## Features

- **Browse and search** the forum, load threads by page and view poll results. Read a single author's posts or browse a comic by chapter.
- **Create threads**, reply, upload attachments and edit your own posts. Read the original source and check permissions before opening an editor.
- **Organize favorites, blogs and albums** and update your profile. Handle friend requests and private messages.
- **Share code across platforms** with suspending functions in `commonMain`. Ktor handles transport and the SDK decodes responses into Kotlin types. Post bodies retain their HTML for your renderer.

## Installation

Add `mavenCentral()` to your repositories. In a multiplatform project, put the dependency in `commonMain.dependencies`. For an Android or JVM project, use the module's `dependencies` block.

```kotlin
dependencies {
    implementation("io.github.littlesurvival:yamibo-api:2.0.6")
}
```

| Platform | Published targets |
| --- | --- |
| Android | API 24 and above |
| iOS | `iosArm64` and `iosSimulatorArm64` |
| JVM | Java 21 or later. Set the Kotlin JVM target to 21 to use inline helpers such as `mapSuccess`. |

## Quick start

Create a client with `val client = YamiboClient()` and reuse it for the session. For signed-in requests, pass the Cookie header value to `client.setCookie(cookie)`. Android and iOS select their platform automatically. JVM tests can set `appPlatform` in the constructor.

### List forums

`mapSuccess` lets you transform the returned page while keeping failures available to the caller.

```kotlin
import io.github.littlesurvival.YamiboClient
import io.github.littlesurvival.core.mapSuccess

suspend fun forumNames(client: YamiboClient) =
    client.forum.index.get().mapSuccess { page ->
        page.categories.flatMap { category -> category.forums.map { it.name } }
    }
```

### Read a thread

Use `YamiboResult` when the caller needs to handle each outcome separately.

```kotlin
import io.github.littlesurvival.YamiboClient
import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.query.ThreadQuery
import io.github.littlesurvival.dto.value.ThreadId

suspend fun threadSummary(client: YamiboClient, tid: Int): String {
    val query = ThreadQuery(ThreadId(tid))
    return when (val result = client.forum.viewthread.get(query)) {
        is YamiboResult.Success -> result.value.run {
            "${thread.title} · ${posts.size} posts on this page"
        }
        is YamiboResult.ApiFailure -> "Request rejected (${result.statusCode}, ${result.code})"
        is YamiboResult.WafChallenge -> "Browser verification required"
        is YamiboResult.Failure -> "Unable to load the thread"
    }
}
```

Call `client.clearCookies()` to sign out and `client.close()` when the client is no longer needed. A write that times out may already have succeeded. Refresh the affected data before offering to retry.

## API guide

| Task | Entry point | Examples |
| --- | --- | --- |
| Read a thread or open its editor | `client.forum.viewthread`, `client.forum.post.edit` | [Post permissions and editing](docs/rest-app-guide.md#作者編輯與刪帖) |
| Upload an attachment | `client.misc.swfupload` | [Files and images](docs/rest-app-guide.md#論壇檔案與圖片) |
| Search within a board | `client.search.curforum` | [Search and tags](docs/rest-app-guide.md#版內搜尋與標籤查詢) |
| Manage favorites | `client.home.spacecp.favorite` | [Favorites](docs/rest-app-guide.md#網站原生收藏) |
| Read conversations | `client.home.space.pm` | [Messages and announcements](docs/rest-app-guide.md#本人信箱群聊與公告) |

For sign-in state and browser verification, see [session handling](docs/rest-app-guide.md#工作階段與帖子密碼). The [integration guide](docs/rest-app-guide.md) is written in Traditional Chinese and includes Kotlin examples. See the [migration guide](docs/rest-app-guide.md#從-1x-與-200-遷移) for older clients.

## 繁體中文

`yamibo-api` 是[百合會論壇](https://bbs.yamibo.com/)的非官方 Kotlin Multiplatform 用戶端。Android、iOS 和 JVM 專案可以把論壇功能寫在共用模組，讓各平台自行處理畫面與 HTML 排版。

- **瀏覽與搜尋**　讀取版塊、主題、投票與搜尋結果，也支援只看樓主和依章節閱讀漫畫。
- **發文與編輯**　建立主題、回覆、上傳附件，或依照每一樓的權限取得原文並編輯。
- **個人空間**　管理收藏、日誌、相簿和個人資料，處理好友申請與私訊。

Android 最低支援 API 24，iOS 提供 ARM64 實機與模擬器版本。純 JVM 專案請使用 JDK 21 以上，並將 Kotlin 的 JVM 目標設為 21。

從 Maven Central [加入依賴](#installation)後，可以直接參考[列出版塊](#list-forums)和[讀取主題](#read-a-thread)兩個範例。同一個登入工作階段共用一個 `YamiboClient`，登入後呼叫 `setCookie(cookie)`，登出時呼叫 `clearCookies()`，不再使用時呼叫 `close()`。

`mapSuccess` 只轉換成功結果。若畫面需要分別處理伺服器拒絕、網站驗證或連線與解碼錯誤，可用 `when` 判斷 `YamiboResult`。寫入逾時後請先重新讀取資料，確認是否已送出，避免重複發文。

[整合指南](docs/rest-app-guide.md) · [常用 API](#api-guide) · [舊版遷移](docs/rest-app-guide.md#從-1x-與-200-遷移) · [更新紀錄](CHANGELOG.md)

## Contributing

[Open an issue](https://github.com/LittleSurvival/yamibo-api/issues) with the SDK version, platform and a minimal example. Remove cookies, tokens and private content from reports. For pull requests, run `./gradlew :library:jvmTest :library:testAndroidHostTest` and include a regression test for behavior changes.

## License

See [LICENSE](LICENSE) for the terms of use, including restrictions on commercial use.
