# yamibo-api

[![Kotlin](https://img.shields.io/badge/Kotlin-Multiplatform-blue.svg)](https://kotlinlang.org/docs/multiplatform.html)
![SDK 2.0.3](https://img.shields.io/badge/SDK-2.0.3-blue.svg)

[English](#english-version) | [中文](#traditional-chinese-version) | [REST App Integration Guide · App 整合指南](docs/rest-app-guide.md)
---
<h2 id="english-version"> </h2>
`yamibo-api` is a Kotlin Multiplatform client for the Yamibo REST plugins. Android, iOS and JVM callers share typed JSON responses and session management.

> **Unreleased changes on this branch** cover author edit forms and deletion, forum attachments, post verification, blogs, albums, profiles, avatars, friends, messaging, native favorites and scoped search. The published 2.0.3 artifact predates these changes. See the [integration guide](docs/rest-app-guide.md) before rebuilding callers.

### ✨ Features
* **Kotlin Multiplatform (KMP):** Supports Android, iOS, and JVM out of the box using Ktor.
* **Coroutines First:** Network calls use suspending functions.
* **Strongly Typed DTOs:** Get structured `ProfilePage`, `ThreadPage`, and `ForumPage` data. Post bodies remain HTML strings.
* **Errors**  `ApiFailure` carries the HTTP status, plugin code and details. `Failure` covers transport and response decoding errors.
* **Migration**  Replace all `fetch*` calls with typed REST methods. Website scraping, daily check-in and missed-day check-in have been removed. See the [migration table](docs/rest-app-guide.md#從-1x-與-200-遷移).

### 🧰 Compatibility
| Dependency | Supported Version |
|---|---|
| **Kotlin** | 2.4.10+ |
| **Gradle** | 8.14.3+ |
| **Java JVM Target** | 11+ |

### 📦 Installation

#### Gradle (Kotlin DSL)
Add the dependency to your `build.gradle.kts`:

```kotlin notebook
dependencies {
    implementation("io.github.littlesurvival:yamibo-api:$version")
}
```

#### Maven
Include the following in your `pom.xml`:

```xml
<dependency>
    <groupId>io.github.littlesurvival</groupId>
    <artifactId>yamibo-api</artifactId>
    <version>$version</version>
</dependency>
```

### 🚀 Quick Start

Android and iOS set the required app headers automatically. JVM tests must explicitly select `YamiboClient.AppPlatform.ANDROID` or `IOS` with the `appPlatform` parameter. Use one client for the session and set its Cookie header for authenticated requests.

```kotlin
import io.github.littlesurvival.YamiboClient
import io.github.littlesurvival.core.YamiboResult

suspend fun showForums(cookie: String? = null) {
    val client = YamiboClient()
    try {
        cookie?.let { client.setCookie(it) }
        when (val result = client.forum.index.get()) {
            is YamiboResult.Success -> {
                val forumCount = result.value.categories.sumOf { it.forums.size }
                println("Found $forumCount forums.")
            }
            is YamiboResult.ApiFailure -> println("${result.statusCode} ${result.code}")
            is YamiboResult.WafChallenge -> println(result.message())
            is YamiboResult.Failure -> println(result.message())
        }
    } finally {
        client.close()
    }
}
```

Common reads use the same client and Cookie session.

```kotlin
import io.github.littlesurvival.YamiboClient
import io.github.littlesurvival.dto.value.FormHash
import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.ThreadId
import io.github.littlesurvival.dto.query.ForumQuery
import io.github.littlesurvival.dto.query.ThreadQuery
import io.github.littlesurvival.dto.payload.SearchPayload

suspend fun loadBoard(client: YamiboClient, id: ForumId) =
    client.forum.forumdisplay.get(ForumQuery(id))

suspend fun loadThread(client: YamiboClient, id: ThreadId) =
    client.forum.viewthread.get(ThreadQuery(id))

suspend fun loadOwnProfile(client: YamiboClient) = client.home.space.profile.get()

suspend fun searchForum(client: YamiboClient, formHash: FormHash, query: String) =
    client.search.forum.post(SearchPayload(formHash, query))
```

Search uses the formhash for the current session. Use `client.forum.misc.rate` for ratings and `client.home.spacecp.favorite` for favorites.

For [editing and deleting posts](docs/rest-app-guide.md#作者編輯與刪帖), check `post.permissions.canGetEditForm == true` before loading `client.forum.post.edit.get(query)`. Submit the original source with the changes and refresh the thread on success. Check `canDelete` separately. Missing permissions stay unknown. Keep credentials and private form contents out of logs and shared caches.

#### Silent Compose WAF recovery (Android/iOS)

Use one shared `YamiboClient` for API calls and mount one host behind the app content. The host creates a platform WebView only while recovering an observed Baidu NOX challenge. It opens only `safeProbeUrl`. The browser session receives no SDK login cookies.

```kotlin
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import io.github.littlesurvival.YamiboClient
import io.github.littlesurvival.waf.YamiboWafChallengeHost

@Composable
fun YamiboApp(isForeground: Boolean, content: @Composable (YamiboClient) -> Unit) {
    val client = remember { YamiboClient(timeoutMillis = 60_000L) }
    DisposableEffect(client) { onDispose { client.close() } }

    Box(Modifier.fillMaxSize()) {
        // Keep the normal-size recovery WebView behind the visible application.
        YamiboWafChallengeHost(client, isForeground, Modifier.fillMaxSize())

        // Repositories and screens must use this exact client instance.
        content(client)
    }
}
```

A successful browser check permits one GET retry. A POST is never replayed. Handle `YamiboResult.WafChallenge` before asking the user to retry a write. `setCookie()` preserves the current NOX cookie. Changing accounts or signing out discards in-memory CAPTCHA and password grants. Use `setCookie(cookie, importNox = true)` only with a complete, trusted browser snapshot. `clearCookies()` signs out the SDK. Use `clearCookies(clearNox = true)` to also discard its clearance. App-owned browser sessions stay separate. `WafRecoveryConfig(enabled = false)` disables recovery.

---

<h2 id="traditional-chinese-version"> </h2>
<br>
這是一個為 Yamibo 百合會論壇設計的 Kotlin Multiplatform (KMP) 客戶端函式庫。`yamibo-api` 處理網路請求、Cookie 工作階段及 REST JSON 解碼，為 Android、iOS 和 JVM 提供強型別的 Kotlin 資料傳輸物件 (DTO)。

> **本分支尚未發版。** 在 2.0.3 基礎上補齊作者編輯表單與刪帖、論壇附件、發文驗證、日誌、相簿、個人資料、頭像、好友、信箱、原生收藏及版內搜尋。請先閱讀[整合指南](docs/rest-app-guide.md)，再重新編譯呼叫端。

### ✨ 核心特性
* **跨平台支援 (KMP)：** 透過 Ktor 網路框架，開箱即支援 Android、iOS 以及 JVM 等不同受眾。
* **協程優先 (Coroutines First)：** 網路呼叫採用暫停函式 (suspend)。
* **強型別模型 (Strongly Typed DTOs)：** 提供 `ProfilePage`、`ThreadPage`、`ForumPage` 等結構化資料。貼文正文以 HTML 字串提供。
* **錯誤處理**　插件拒絕請求時，`ApiFailure` 提供 HTTP 狀態、錯誤碼及詳細資料。連線或 JSON 解碼失敗時回傳 `Failure`。
* **遷移方式**　原本的 `fetch*` 已移除，請依[遷移對照表](docs/rest-app-guide.md#從-1x-與-200-遷移)改用 REST 方法。SDK 不再抓取網頁，暫不提供每日簽到與補簽。

### 🧰 系統兼容性
| 依賴項目 | 支援版本 |
|---|---|
| **Kotlin** | 2.4.10+ |
| **Gradle** | 8.14.3+ |
| **Java JVM 目標** | 11+ |

### 📦 安裝方式

#### Gradle (Kotlin DSL)
請在模組內的 `build.gradle.kts` 新增依賴：

```kotlin notebook
dependencies {
    implementation("io.github.littlesurvival:yamibo-api:$version")
}
```

#### Maven
如果你的專案使用 Maven 建置環境，請在 `pom.xml` 加入配置：

```xml
<dependency>
    <groupId>io.github.littlesurvival</groupId>
    <artifactId>yamibo-api</artifactId>
    <version>$version</version>
</dependency>
```

### 🚀 快速開始

Android 和 iOS 會自動傳送 App 標頭。JVM 測試需以 `appPlatform` 指定 `YamiboClient.AppPlatform.ANDROID` 或 `IOS`。同一工作階段請共用一個 `YamiboClient`，需要登入時設定 Cookie。

```kotlin
import io.github.littlesurvival.YamiboClient
import io.github.littlesurvival.core.YamiboResult

suspend fun showForums(cookie: String? = null) {
    val client = YamiboClient()
    try {
        cookie?.let { client.setCookie(it) }
        when (val result = client.forum.index.get()) {
            is YamiboResult.Success -> {
                val forumCount = result.value.categories.sumOf { it.forums.size }
                println("目前共有 $forumCount 個版塊。")
            }
            is YamiboResult.ApiFailure -> println("${result.statusCode} ${result.code}")
            is YamiboResult.WafChallenge -> println(result.message())
            is YamiboResult.Failure -> println(result.message())
        }
    } finally {
        client.close()
    }
}
```

讀取版塊、主題與自己的個人資料時，沿用同一個 Client 與 Cookie 工作階段。

```kotlin
import io.github.littlesurvival.YamiboClient
import io.github.littlesurvival.dto.value.FormHash
import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.ThreadId
import io.github.littlesurvival.dto.query.ForumQuery
import io.github.littlesurvival.dto.query.ThreadQuery
import io.github.littlesurvival.dto.payload.SearchPayload

suspend fun loadBoard(client: YamiboClient, id: ForumId) =
    client.forum.forumdisplay.get(ForumQuery(id))

suspend fun loadThread(client: YamiboClient, id: ThreadId) =
    client.forum.viewthread.get(ThreadQuery(id))

suspend fun loadOwnProfile(client: YamiboClient) = client.home.space.profile.get()

suspend fun searchForum(client: YamiboClient, formHash: FormHash, query: String) =
    client.search.forum.post(SearchPayload(formHash, query))
```

搜尋需要當前工作階段的 formhash。評分使用 `client.forum.misc.rate`，收藏使用 `client.home.spacecp.favorite`。

請參考[作者編輯與刪帖範例](docs/rest-app-guide.md#作者編輯與刪帖)。僅在 `post.permissions.canGetEditForm == true` 時呼叫 `client.forum.post.edit.get(query)`。依原文編輯並提交，成功再刷新看帖。刪除請獨立檢查 `canDelete`。舊站缺少權限時維持未知，避免把憑證與私密表單內容寫入日誌或共用快取。

#### Silent Compose WAF 自動處理（Android/iOS）

API 呼叫與 Host 必須共用同一個 `YamiboClient`，並把 Host 排在 App 內容後方。Host 只在處理已觀察到的百度 NOX challenge 時建立系統 WebView，只開啟 `safeProbeUrl`，不注入 SDK 登入 Cookie。

```kotlin
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import io.github.littlesurvival.YamiboClient
import io.github.littlesurvival.waf.YamiboWafChallengeHost

@Composable
fun YamiboApp(isForeground: Boolean, content: @Composable (YamiboClient) -> Unit) {
    val client = remember { YamiboClient(timeoutMillis = 60_000L) }
    DisposableEffect(client) { onDispose { client.close() } }

    Box(Modifier.fillMaxSize()) {
        // 正常尺寸的 recovery WebView 位於可見 App 內容後方。
        YamiboWafChallengeHost(client, isForeground, Modifier.fillMaxSize())

        // Repository 與畫面必須使用這個完全相同的 client。
        content(client)
    }
}
```

瀏覽器驗證成功後，GET 最多重送一次。POST 不會自動重送，收到 `YamiboResult.WafChallenge` 時請讓使用者確認後再操作。`setCookie()` 保留既有的 NOX。切換帳號或登出時會清除記憶體中的驗證碼、帖子密碼及日誌解鎖授權。只有完整且可信的瀏覽器快照才適用 `setCookie(cookie, importNox = true)`。SDK 登出使用 `clearCookies()`，一併清除 NOX 時使用 `clearCookies(clearNox = true)`。App 自有 WebView 的登入狀態另行管理。可用 `WafRecoveryConfig(enabled = false)` 停用自動驗證。
