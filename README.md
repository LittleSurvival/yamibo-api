# yamibo-api

[![Kotlin](https://img.shields.io/badge/Kotlin-Multiplatform-blue.svg)](https://kotlinlang.org/docs/multiplatform.html)
[![Version](https://img.shields.io/badge/version-1.2.0-green.svg)](https://github.com/LittleSurvival/yamibo-api/releases/tag/v1.2.0)

[English](#english-version) | [中文](#traditional-chinese-version) | [REST App Integration Guide · App 整合指南](docs/rest-app-guide.md)
---
<h2 id="english-version"> </h2>
A purely functional, highly asynchronous Kotlin Multiplatform (KMP) client library for the Yamibo forum. `yamibo-api` handles network requests, Cookie sessions, and REST JSON decoding, exposing forum data as strongly typed Kotlin data transfer objects (DTOs) for Android, iOS, and JVM.

### ✨ Features
* **Kotlin Multiplatform (KMP):** Supports Android, iOS, and JVM out of the box using Ktor.
* **Coroutines First:** Network calls use suspending functions.
* **Strongly Typed DTOs:** Get structured `ProfileResponse`, `ViewThreadResponse`, and `ForumDisplayResponse` data. Post bodies remain HTML strings.
* **Safe Error Handling:** `ApiFailure` extends `YamiboResult.Failure` with the HTTP status, plugin code and details. Match it before `Failure` when you need those fields.
* **Migration:** Existing HTML methods remain available. The new REST methods are opt-in and share the same client session.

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

Use one `YamiboClient` for the app. Public routes can be called as a guest. Set the Cookie header from your signed-in session for routes that require authentication.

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
            YamiboResult.NotLoggedIn -> println("Sign in to continue.")
            YamiboResult.Maintenance -> println("The forum is under maintenance.")
            is YamiboResult.NoPermission -> println(result.message())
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
import io.github.littlesurvival.rest.forum.forumdisplay.ForumDisplayQuery
import io.github.littlesurvival.rest.forum.viewthread.ViewThreadQuery
import io.github.littlesurvival.rest.search.forum.SearchRequest

suspend fun loadBoard(client: YamiboClient, id: ForumId) =
    client.forum.forumdisplay.get(ForumDisplayQuery(id))

suspend fun loadThread(client: YamiboClient, id: ThreadId) =
    client.forum.viewthread.get(ViewThreadQuery(id))

suspend fun loadOwnProfile(client: YamiboClient) = client.home.space.profile.get()

suspend fun searchForum(client: YamiboClient, formHash: FormHash, query: String) =
    client.search.forum.post(SearchRequest(formHash, query))
```

Search uses the formhash for the current session. Use `client.forum.misc.rate` for ratings and `client.home.spacecp.favorite` for favorites.

The App guide covers session state, formhash, posting, and reader endpoints. [REST App Integration Guide](docs/rest-app-guide.md)

#### Silent Compose WAF recovery (Android/iOS)

Use one shared `YamiboClient` for API calls and mount one host behind the app content. The host creates a platform WebView only while recovering an observed Baidu NOX challenge; it never presents WAF-specific UI.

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
fun YamiboApp(isForeground: Boolean) {
    val client = remember { YamiboClient(timeoutMillis = 60_000L) }
    DisposableEffect(client) { onDispose { client.close() } }

    Box(Modifier.fillMaxSize()) {
        // Keep the normal-size recovery WebView behind the visible application.
        YamiboWafChallengeHost(client, isForeground, Modifier.fillMaxSize())

        // Repositories and screens must use this exact client instance.
        AppContent(client)
    }
}
```

Successful recovery only makes the current load take longer: the host polls the platform cookie store without waiting for the destination page to finish, verifies `nox_jst_v1`, and replays an eligible request at most once. The client keeps one composed Cookie header and replaces only its `nox_jst_v1` entry; WAF-host guest cookies are never imported. Routine `setCookie()` calls preserve the current NOX entry. When an app-owned trusted login or sign-in WebView produces a complete cookie snapshot, call `client.setCookie(cookie, importNox = true)` so a valid newer NOX entry can replace it explicitly. If silent recovery fails, the API returns `YamiboResult.WafChallenge`; keep the existing failure UI and let the user refresh to fetch again. Headless/background clients never create a WebView. Call `client.clearCookies()` during logout to clear authentication state while preserving NOX. Use `client.clearCookies(clearNox = true)` only for a full network-cookie reset. `WafRecoveryConfig(enabled = false)` disables automatic recovery.

---

<h2 id="traditional-chinese-version"> </h2>
<br>
這是一個為 Yamibo 百合會論壇設計的 Kotlin Multiplatform (KMP) 客戶端函式庫。`yamibo-api` 處理網路請求、Cookie 工作階段及 REST JSON 解碼，為 Android、iOS 和 JVM 提供強型別的 Kotlin 資料傳輸物件 (DTO)。

### ✨ 核心特性
* **跨平台支援 (KMP)：** 透過 Ktor 網路框架，開箱即支援 Android、iOS 以及 JVM 等不同受眾。
* **協程優先 (Coroutines First)：** 網路呼叫採用暫停函式 (suspend)。
* **強型別模型 (Strongly Typed DTOs)：** 提供 `ProfileResponse`、`ViewThreadResponse`、`ForumDisplayResponse` 等結構化資料。貼文正文以 HTML 字串提供。
* **錯誤處理**　`ApiFailure` 繼承 `YamiboResult.Failure`。若需要 HTTP 狀態、插件錯誤碼或詳細資料，請在 `Failure` 之前比對 `ApiFailure`。
* **逐步升級**　原有 HTML 方法繼續可用，與新 REST 方法共用同一個客戶端的登入狀態。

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

App 請共用同一個 `YamiboClient`。公開路由可以訪客身分呼叫。需要登入的路由使用登入後取得的 Cookie。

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
            YamiboResult.NotLoggedIn -> println("請登入後繼續。")
            YamiboResult.Maintenance -> println("論壇維護中。")
            is YamiboResult.NoPermission -> println(result.message())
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
import io.github.littlesurvival.rest.forum.forumdisplay.ForumDisplayQuery
import io.github.littlesurvival.rest.forum.viewthread.ViewThreadQuery
import io.github.littlesurvival.rest.search.forum.SearchRequest

suspend fun loadBoard(client: YamiboClient, id: ForumId) =
    client.forum.forumdisplay.get(ForumDisplayQuery(id))

suspend fun loadThread(client: YamiboClient, id: ThreadId) =
    client.forum.viewthread.get(ViewThreadQuery(id))

suspend fun loadOwnProfile(client: YamiboClient) = client.home.space.profile.get()

suspend fun searchForum(client: YamiboClient, formHash: FormHash, query: String) =
    client.search.forum.post(SearchRequest(formHash, query))
```

搜尋需要當前工作階段的 formhash。評分使用 `client.forum.misc.rate`，收藏使用 `client.home.spacecp.favorite`。

指南說明工作階段、formhash、發文與閱讀器路由。[REST App 整合指南](docs/rest-app-guide.md)

#### Silent Compose WAF 自動處理（Android/iOS）

API 呼叫與 Host 必須共用同一個 `YamiboClient`，並把 Host 排在 App 內容後方。Host 只在處理已觀察到的百度 NOX challenge 時建立系統 WebView，全程不顯示 WAF 專用 UI。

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
fun YamiboApp(isForeground: Boolean) {
    val client = remember { YamiboClient(timeoutMillis = 60_000L) }
    DisposableEffect(client) { onDispose { client.close() } }

    Box(Modifier.fillMaxSize()) {
        // 正常尺寸的 recovery WebView 位於可見 App 內容後方。
        YamiboWafChallengeHost(client, isForeground, Modifier.fillMaxSize())

        // Repository 與畫面必須使用這個完全相同的 client。
        AppContent(client)
    }
}
```

恢復成功時，使用者只會感覺本次載入比較久：Host 不等待目的頁面載入完成，會持續讀取平台 Cookie store，驗證 `nox_jst_v1` 後最多重送一次符合政策的請求。Client 內只維護一份合成 Cookie header，恢復時只替換其中的 `nox_jst_v1`，不會匯入 WAF Host 產生的 guest cookies。一般 `setCookie()` 會保留 Client 現有 NOX；若 App 自己的可信登入／簽到 WebView 剛產生完整 cookie snapshot，則呼叫 `client.setCookie(cookie, importNox = true)`，讓其中有效的新 NOX 明確覆蓋。若 silent recovery 失敗，API 回傳 `YamiboResult.WafChallenge`；前端維持原本的失敗畫面，讓使用者 refresh 後重新 fetch 即可。背景或無 UI client 不會建立 WebView。登出時呼叫 `client.clearCookies()`，只清除登入狀態並保留 NOX；只有完整重設網路 Cookie 時才使用 `client.clearCookies(clearNox = true)`。`WafRecoveryConfig(enabled = false)` 可停用自動恢復。
