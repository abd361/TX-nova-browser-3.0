package com.example.data.model

import android.graphics.Bitmap
import java.util.UUID

enum class ThemeMode(val label: String) {
    DARK("Dark Navy"),
    LIGHT("Clean Light"),
    SYSTEM("System Default"),
}

enum class SearchEngine(
    val displayName: String,
    val baseSearchUrl: String,
    val homeUrl: String,
    val description: String,
) {
    DUCKDUCKGO(
        displayName = "DuckDuckGo",
        baseSearchUrl = "https://duckduckgo.com/?q=",
        homeUrl = "https://duckduckgo.com",
        description = "Privacy-first default search engine",
    ),
    STARTPAGE(
        displayName = "Startpage",
        baseSearchUrl = "https://www.startpage.com/sp/search?query=",
        homeUrl = "https://www.startpage.com",
        description = "Private search results without profiling",
    ),
    BRAVE(
        displayName = "Brave Search",
        baseSearchUrl = "https://search.brave.com/search?q=",
        homeUrl = "https://search.brave.com",
        description = "Independent privacy-focused search index",
    ),
    QWANT(
        displayName = "Qwant",
        baseSearchUrl = "https://www.qwant.com/?q=",
        homeUrl = "https://www.qwant.com",
        description = "European search engine that respects privacy",
    ),
    ECOSIA(
        displayName = "Ecosia",
        baseSearchUrl = "https://www.ecosia.org/search?q=",
        homeUrl = "https://www.ecosia.org",
        description = "Privacy-friendly search supporting reforestation",
    ),
    GOOGLE(
        displayName = "Google",
        baseSearchUrl = "https://www.google.com/search?q=",
        homeUrl = "https://www.google.com",
        description = "Standard web search",
    ),
}

data class BrowserSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val searchEngine: SearchEngine = SearchEngine.DUCKDUCKGO,
    val javaScriptEnabled: Boolean = true,
    val desktopSiteDefault: Boolean = false,
    val blockThirdPartyCookies: Boolean = true,
    val clearDataOnExit: Boolean = true,
    val searchSuggestionsEnabled: Boolean = true,
    val showQuickShortcuts: Boolean = false,
    val showGreeting: Boolean = true,
    val openDownloadsOnStart: Boolean = true,
)

data class BrowserTab(
    val id: String = UUID.randomUUID().toString(),
    val url: String = "",
    val title: String = "New Private Tab",
    val isHomePage: Boolean = true,
    val isLoading: Boolean = false,
    val progress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isDesktopMode: Boolean = false,
    val isPrivate: Boolean = true,
    val isSslSecure: Boolean = false,
    val lastError: String? = null,
    val favicon: Bitmap? = null,
    val preview: Bitmap? = null,
)

enum class DownloadStatus(val label: String) {
    QUEUED("Queued"),
    RUNNING("Downloading"),
    PAUSED("Paused"),
    COMPLETED("Completed"),
    FAILED("Failed"),
}

data class QuickShortcut(
    val title: String,
    val url: String,
    val subtitle: String,
)

data class PrivacyMetrics(
    val sessionTabsOpened: Int = 1,
    val pagesVisitedSessionOnly: Int = 0,
    val thirdPartyCookiesBlockedEnabled: Boolean = true,
    val savedHistoryCount: Int = 0,
    val savedSearchHistoryCount: Int = 0,
    val dataClearedCount: Int = 0,
)
