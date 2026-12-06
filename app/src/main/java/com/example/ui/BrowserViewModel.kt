package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.view.View
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.browser.TxNovaDownloadManager
import com.example.browser.UrlUtils
import com.example.browser.WebViewEventCallbacks
import com.example.browser.WebViewRegistry
import com.example.data.local.BookmarkEntity
import com.example.data.local.BrowserRepository
import com.example.data.local.DownloadEntity
import com.example.data.local.SettingsDataStore
import com.example.data.local.TxNovaDatabase
import com.example.data.model.BrowserSettings
import com.example.data.model.BrowserTab
import com.example.data.model.PrivacyMetrics
import com.example.data.model.QuickShortcut
import com.example.data.model.SearchEngine
import com.example.data.model.ThemeMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class BrowserDestination {
    BROWSER,
    BOOKMARKS,
    DOWNLOADS,
    PRIVACY,
    SETTINGS,
    ABOUT,
}

data class BrowserUiState(
    val tabs: List<BrowserTab>,
    val activeTabId: String,
    val addressInput: String = "",
    val isAddressFocused: Boolean = false,
    val suggestions: List<String> = emptyList(),
    val isFullScreenUi: Boolean = false,
    val showTabSwitcher: Boolean = false,
    val destination: BrowserDestination = BrowserDestination.BROWSER,
    val sessionShortcuts: List<QuickShortcut> = defaultShortcuts(),
    val privacyMetrics: PrivacyMetrics = PrivacyMetrics(),
    val snackbarMessage: String? = null,
    val pendingBookmarkDialog: BookmarkEntity? = null,
    val showAddBookmarkDialog: Boolean = false,
) {
    val activeTab: BrowserTab
        get() = tabs.firstOrNull { it.id == activeTabId } ?: tabs.first()
}

private fun defaultShortcuts(): List<QuickShortcut> = listOf(
    QuickShortcut("DuckDuckGo", "https://duckduckgo.com", "Private Search"),
    QuickShortcut("Wikipedia", "https://en.wikipedia.org", "Encyclopedia"),
    QuickShortcut("MDN Web Docs", "https://developer.mozilla.org", "Web Reference"),
    QuickShortcut("GitHub", "https://github.com", "Open Source"),
)

class BrowserViewModel(application: Application) : AndroidViewModel(application) {
    private val database = TxNovaDatabase.getInstance(application)
    private val settingsStore = SettingsDataStore(application)
    private val repository = BrowserRepository(
        bookmarkDao = database.bookmarkDao(),
        downloadDao = database.downloadDao(),
        settingsDataStore = settingsStore,
    )
    private val downloadManager = TxNovaDownloadManager(application, repository)
    val webViewRegistry = WebViewRegistry()

    val settings: StateFlow<BrowserSettings> = repository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = BrowserSettings(),
    )

    val bookmarks: StateFlow<List<BookmarkEntity>> = repository.bookmarksFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val bookmarkFolders: StateFlow<List<String>> = repository.foldersFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val downloads: StateFlow<List<DownloadEntity>> = repository.downloadsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    private val initialTab = BrowserTab()
    private val _uiState = MutableStateFlow(
        BrowserUiState(
            tabs = listOf(initialTab),
            activeTabId = initialTab.id,
        ),
    )
    val uiState: StateFlow<BrowserUiState> = _uiState.asStateFlow()

    private var suggestionJob: Job? = null
    private var downloadSyncJob: Job? = null

    var pendingFileChooserCallback: ValueCallback<Array<Uri>>? = null
    var onLaunchFilePicker: ((acceptTypes: Array<String>, allowMultiple: Boolean) -> Unit)? = null
    var onCustomViewRequested: ((View, WebChromeClient.CustomViewCallback) -> Unit)? = null
    var onCustomViewHidden: (() -> Unit)? = null

    val webViewCallbacks = object : WebViewEventCallbacks {
        override fun onPageStarted(tabId: String, url: String) {
            updateTab(tabId) { tab ->
                tab.copy(
                    url = url,
                    isHomePage = false,
                    isLoading = true,
                    progress = 12,
                    isSslSecure = url.startsWith("https://", ignoreCase = true),
                    lastError = null,
                )
            }
            if (_uiState.value.activeTabId == tabId && !_uiState.value.isAddressFocused) {
                _uiState.update { it.copy(addressInput = url) }
            }
        }

        override fun onPageFinished(tabId: String, url: String, title: String?, preview: Bitmap?) {
            updateTab(tabId) { tab ->
                tab.copy(
                    url = url,
                    title = title?.takeIf { it.isNotBlank() } ?: UrlUtils.extractDisplayHost(url),
                    isHomePage = false,
                    isLoading = false,
                    progress = 100,
                    isSslSecure = url.startsWith("https://", ignoreCase = true),
                    preview = preview ?: tab.preview,
                )
            }
            if (_uiState.value.activeTabId == tabId && !_uiState.value.isAddressFocused) {
                _uiState.update { it.copy(addressInput = url) }
            }
            _uiState.update { state ->
                state.copy(
                    privacyMetrics = state.privacyMetrics.copy(
                        pagesVisitedSessionOnly = state.privacyMetrics.pagesVisitedSessionOnly + 1,
                    ),
                )
            }
        }

        override fun onProgressChanged(tabId: String, progress: Int) {
            updateTab(tabId) { it.copy(progress = progress, isLoading = progress < 100) }
        }

        override fun onTitleReceived(tabId: String, title: String) {
            updateTab(tabId) { it.copy(title = title) }
        }

        override fun onFaviconReceived(tabId: String, icon: Bitmap?) {
            if (icon != null) {
                updateTab(tabId) { it.copy(favicon = icon) }
            }
        }

        override fun onNavigationStateChanged(tabId: String, canGoBack: Boolean, canGoForward: Boolean) {
            updateTab(tabId) { it.copy(canGoBack = canGoBack, canGoForward = canGoForward) }
        }

        override fun onPageError(tabId: String, description: String) {
            updateTab(tabId) { it.copy(isLoading = false, lastError = description) }
        }

        override fun onDownloadRequested(
            url: String,
            userAgent: String?,
            contentDisposition: String?,
            mimeType: String?,
        ) {
            viewModelScope.launch {
                val result = downloadManager.enqueueDownload(url, userAgent, contentDisposition, mimeType)
                result.onSuccess { fileName ->
                    showMessage("Downloading $fileName")
                    startDownloadPolling()
                }.onFailure {
                    showMessage("Could not start download.")
                }
            }
        }

        override fun onFileChooserRequested(
            filePathCallback: ValueCallback<Array<Uri>>,
            acceptTypes: Array<String>,
            allowMultiple: Boolean,
        ) {
            pendingFileChooserCallback?.onReceiveValue(null)
            pendingFileChooserCallback = filePathCallback
            onLaunchFilePicker?.invoke(acceptTypes, allowMultiple)
        }

        override fun onEnterFullScreenCustomView(view: View, callback: WebChromeClient.CustomViewCallback) {
            onCustomViewRequested?.invoke(view, callback)
        }

        override fun onExitFullScreenCustomView() {
            onCustomViewHidden?.invoke()
        }

        override fun onOpenNewTabRequested(url: String) {
            openNewTab(url)
        }
    }

    init {
        viewModelScope.launch {
            settings.collect { currentSettings ->
                val desktopOverrides = _uiState.value.tabs.associate { it.id to it.isDesktopMode }
                webViewRegistry.applySettingsToAll(currentSettings, desktopOverrides)
                _uiState.update { state ->
                    state.copy(
                        privacyMetrics = state.privacyMetrics.copy(
                            thirdPartyCookiesBlockedEnabled = currentSettings.blockThirdPartyCookies,
                        ),
                    )
                }
            }
        }
        startDownloadPolling()
    }

    fun navigateTo(destination: BrowserDestination) {
        _uiState.update {
            it.copy(
                destination = destination,
                showTabSwitcher = false,
                isFullScreenUi = if (destination != BrowserDestination.BROWSER) false else it.isFullScreenUi,
            )
        }
    }

    fun onAddressInputChanged(input: String) {
        _uiState.update { it.copy(addressInput = input) }
        suggestionJob?.cancel()
        if (!settings.value.searchSuggestionsEnabled || input.trim().length < 2) {
            _uiState.update { it.copy(suggestions = emptyList()) }
            return
        }
        suggestionJob = viewModelScope.launch {
            delay(180)
            val results = UrlUtils.fetchDuckDuckGoSuggestions(input)
            _uiState.update { it.copy(suggestions = results) }
        }
    }

    fun onAddressFocusChanged(focused: Boolean) {
        _uiState.update { state ->
            val updatedInput = if (focused && state.activeTab.isHomePage) {
                ""
            } else if (!focused && !state.activeTab.isHomePage) {
                state.activeTab.url
            } else {
                state.addressInput
            }
            state.copy(
                isAddressFocused = focused,
                addressInput = updatedInput,
                suggestions = if (focused) state.suggestions else emptyList(),
            )
        }
    }

    fun submitSearchOrUrl(rawInput: String, targetTabId: String = _uiState.value.activeTabId) {
        val resolved = UrlUtils.resolveInputToUrl(rawInput, settings.value.searchEngine)
        if (resolved.isBlank()) return

        updateTab(targetTabId) { tab ->
            tab.copy(
                url = resolved,
                title = UrlUtils.extractDisplayHost(resolved),
                isHomePage = false,
                isLoading = true,
                progress = 10,
                isSslSecure = resolved.startsWith("https://", ignoreCase = true),
                lastError = null,
            )
        }

        _uiState.update {
            it.copy(
                addressInput = resolved,
                isAddressFocused = false,
                suggestions = emptyList(),
                destination = BrowserDestination.BROWSER,
                showTabSwitcher = false,
            )
        }

        webViewRegistry.getWebView(targetTabId)?.loadUrl(resolved)
    }

    fun openUrlInCurrentOrNewTab(url: String, inNewTab: Boolean = false) {
        if (inNewTab) {
            openNewTab(url)
        } else {
            submitSearchOrUrl(url)
        }
    }

    fun openNewTab(initialUrl: String? = null) {
        val currentSettings = settings.value
        val newTab = if (initialUrl.isNullOrBlank()) {
            BrowserTab(isDesktopMode = currentSettings.desktopSiteDefault)
        } else {
            val resolved = UrlUtils.resolveInputToUrl(initialUrl, currentSettings.searchEngine)
            BrowserTab(
                url = resolved,
                title = UrlUtils.extractDisplayHost(resolved),
                isHomePage = false,
                isLoading = true,
                progress = 10,
                isDesktopMode = currentSettings.desktopSiteDefault,
                isSslSecure = resolved.startsWith("https://", ignoreCase = true),
            )
        }

        _uiState.update { state ->
            state.copy(
                tabs = state.tabs + newTab,
                activeTabId = newTab.id,
                addressInput = if (newTab.isHomePage) "" else newTab.url,
                isAddressFocused = false,
                suggestions = emptyList(),
                showTabSwitcher = false,
                destination = BrowserDestination.BROWSER,
                privacyMetrics = state.privacyMetrics.copy(
                    sessionTabsOpened = state.privacyMetrics.sessionTabsOpened + 1,
                ),
            )
        }
    }

    fun switchTab(tabId: String) {
        val target = _uiState.value.tabs.firstOrNull { it.id == tabId } ?: return
        _uiState.update {
            it.copy(
                activeTabId = tabId,
                addressInput = if (target.isHomePage) "" else target.url,
                isAddressFocused = false,
                suggestions = emptyList(),
                showTabSwitcher = false,
                destination = BrowserDestination.BROWSER,
            )
        }
    }

    fun closeTab(tabId: String) {
        val currentTabs = _uiState.value.tabs
        webViewRegistry.destroyTab(tabId)
        if (currentTabs.size <= 1) {
            val freshHome = BrowserTab(isDesktopMode = settings.value.desktopSiteDefault)
            _uiState.update {
                it.copy(
                    tabs = listOf(freshHome),
                    activeTabId = freshHome.id,
                    addressInput = "",
                    isAddressFocused = false,
                    suggestions = emptyList(),
                    showTabSwitcher = false,
                )
            }
            return
        }

        val index = currentTabs.indexOfFirst { it.id == tabId }
        val remaining = currentTabs.filterNot { it.id == tabId }
        val nextActive = if (_uiState.value.activeTabId == tabId) {
            remaining[index.coerceAtMost(remaining.lastIndex)]
        } else {
            remaining.firstOrNull { it.id == _uiState.value.activeTabId } ?: remaining.first()
        }

        _uiState.update {
            it.copy(
                tabs = remaining,
                activeTabId = nextActive.id,
                addressInput = if (nextActive.isHomePage) "" else nextActive.url,
            )
        }
    }

    fun closeAllTabs() {
        webViewRegistry.destroyAll()
        val freshHome = BrowserTab(isDesktopMode = settings.value.desktopSiteDefault)
        _uiState.update {
            it.copy(
                tabs = listOf(freshHome),
                activeTabId = freshHome.id,
                addressInput = "",
                isAddressFocused = false,
                suggestions = emptyList(),
                showTabSwitcher = false,
                destination = BrowserDestination.BROWSER,
            )
        }
    }

    fun toggleTabSwitcher(show: Boolean? = null) {
        _uiState.update { state ->
            state.copy(showTabSwitcher = show ?: !state.showTabSwitcher)
        }
    }

    fun goBack(): Boolean {
        val state = _uiState.value
        if (state.showTabSwitcher) {
            toggleTabSwitcher(false)
            return true
        }
        if (state.destination != BrowserDestination.BROWSER) {
            navigateTo(BrowserDestination.BROWSER)
            return true
        }
        if (state.isFullScreenUi) {
            setFullScreenUi(false)
            return true
        }
        val active = state.activeTab
        if (active.isHomePage) return false
        val webView = webViewRegistry.getWebView(active.id)
        if (webView != null && webView.canGoBack()) {
            webView.goBack()
            return true
        }
        goHome()
        return true
    }

    fun goForward() {
        val active = _uiState.value.activeTab
        if (active.isHomePage) return
        webViewRegistry.getWebView(active.id)?.let { wv ->
            if (wv.canGoForward()) wv.goForward()
        }
    }

    fun reloadOrStop() {
        val active = _uiState.value.activeTab
        if (active.isHomePage) return
        val wv = webViewRegistry.getWebView(active.id) ?: return
        if (active.isLoading) {
            wv.stopLoading()
            updateTab(active.id) { it.copy(isLoading = false) }
        } else {
            updateTab(active.id) { it.copy(lastError = null, isLoading = true) }
            wv.reload()
        }
    }

    fun goHome() {
        val activeId = _uiState.value.activeTabId
        webViewRegistry.getWebView(activeId)?.stopLoading()
        updateTab(activeId) {
            it.copy(
                url = "",
                title = "New Private Tab",
                isHomePage = true,
                isLoading = false,
                progress = 0,
                canGoBack = false,
                canGoForward = false,
                lastError = null,
            )
        }
        _uiState.update {
            it.copy(
                addressInput = "",
                isAddressFocused = false,
                suggestions = emptyList(),
                destination = BrowserDestination.BROWSER,
            )
        }
    }

    fun toggleDesktopSiteForActiveTab() {
        val active = _uiState.value.activeTab
        val nextDesktop = !active.isDesktopMode
        updateTab(active.id) { it.copy(isDesktopMode = nextDesktop) }
        val desktopMap = _uiState.value.tabs.associate { it.id to it.isDesktopMode }
        webViewRegistry.applySettingsToAll(settings.value, desktopMap)
        if (!active.isHomePage) {
            webViewRegistry.getWebView(active.id)?.reload()
        }
        showMessage(if (nextDesktop) "Desktop site enabled for this tab" else "Mobile site enabled for this tab")
    }

    fun setFullScreenUi(enabled: Boolean) {
        _uiState.update { it.copy(isFullScreenUi = enabled) }
    }

    fun openAddBookmarkForCurrentPage() {
        val active = _uiState.value.activeTab
        if (active.isHomePage || active.url.isBlank()) {
            _uiState.update {
                it.copy(
                    pendingBookmarkDialog = BookmarkEntity(title = "", url = "", folder = "General"),
                    showAddBookmarkDialog = true,
                )
            }
            return
        }
        val existing = bookmarks.value.firstOrNull { it.url == active.url }
        _uiState.update {
            it.copy(
                pendingBookmarkDialog = existing ?: BookmarkEntity(
                    title = active.title,
                    url = active.url,
                    folder = "General",
                ),
                showAddBookmarkDialog = true,
            )
        }
    }

    fun openEditBookmarkDialog(bookmark: BookmarkEntity) {
        _uiState.update {
            it.copy(pendingBookmarkDialog = bookmark, showAddBookmarkDialog = true)
        }
    }

    fun dismissBookmarkDialog() {
        _uiState.update { it.copy(pendingBookmarkDialog = null, showAddBookmarkDialog = false) }
    }

    fun saveBookmark(id: Long, title: String, url: String, folder: String) {
        val normalizedUrl = UrlUtils.resolveInputToUrl(url, settings.value.searchEngine)
        if (normalizedUrl.isBlank()) return
        viewModelScope.launch {
            if (id > 0L) {
                repository.updateBookmark(
                    BookmarkEntity(
                        id = id,
                        title = title.ifBlank { normalizedUrl },
                        url = normalizedUrl,
                        folder = folder.ifBlank { "General" },
                    ),
                )
                showMessage("Bookmark updated")
            } else {
                repository.addBookmark(title, normalizedUrl, folder)
                showMessage("Bookmark saved locally")
            }
            dismissBookmarkDialog()
        }
    }

    fun deleteBookmark(id: Long) {
        viewModelScope.launch {
            repository.deleteBookmarkById(id)
            showMessage("Bookmark removed")
        }
    }

    fun openDownloadedFile(download: DownloadEntity) {
        val opened = downloadManager.openDownloadedFile(download)
        if (!opened) {
            showMessage("No compatible app found to open ${download.fileName}")
        }
    }

    fun removeDownload(download: DownloadEntity) {
        viewModelScope.launch {
            downloadManager.removeDownload(download)
            showMessage("Download record removed")
        }
    }

    fun clearCompletedDownloads() {
        viewModelScope.launch {
            repository.clearCompletedDownloads()
            showMessage("Cleared finished download records")
        }
    }

    fun refreshDownloadsNow() {
        startDownloadPolling()
    }

    fun clearAllBrowsingData(closeTabs: Boolean = false) {
        webViewRegistry.clearAllBrowsingData(getApplication())
        if (closeTabs) {
            closeAllTabs()
        }
        _uiState.update { state ->
            state.copy(
                privacyMetrics = state.privacyMetrics.copy(
                    pagesVisitedSessionOnly = 0,
                    dataClearedCount = state.privacyMetrics.dataClearedCount + 1,
                ),
            )
        }
        showMessage("Cookies, cache, form data, and session storage cleared")
    }

    fun onAppExitPrivacyCleanup() {
        if (settings.value.clearDataOnExit) {
            webViewRegistry.clearAllBrowsingData(getApplication())
        }
    }

    fun updateThemeMode(mode: ThemeMode) = viewModelScope.launch { repository.updateThemeMode(mode) }
    fun updateSearchEngine(engine: SearchEngine) = viewModelScope.launch { repository.updateSearchEngine(engine) }
    fun setJavaScriptEnabled(enabled: Boolean) = viewModelScope.launch { repository.setJavaScriptEnabled(enabled) }
    fun setDesktopSiteDefault(enabled: Boolean) = viewModelScope.launch {
        repository.setDesktopSiteDefault(enabled)
        _uiState.update { state ->
            state.copy(tabs = state.tabs.map { it.copy(isDesktopMode = enabled) })
        }
    }
    fun setBlockThirdPartyCookies(enabled: Boolean) = viewModelScope.launch { repository.setBlockThirdPartyCookies(enabled) }
    fun setClearDataOnExit(enabled: Boolean) = viewModelScope.launch { repository.setClearDataOnExit(enabled) }
    fun setSearchSuggestionsEnabled(enabled: Boolean) = viewModelScope.launch { repository.setSearchSuggestionsEnabled(enabled) }
    fun setShowQuickShortcuts(enabled: Boolean) = viewModelScope.launch { repository.setShowQuickShortcuts(enabled) }
    fun setShowGreeting(enabled: Boolean) = viewModelScope.launch { repository.setShowGreeting(enabled) }
    fun setOpenDownloadsOnStart(enabled: Boolean) = viewModelScope.launch { repository.setOpenDownloadsOnStart(enabled) }

    fun deliverFilePickerResult(uris: Array<Uri>?) {
        pendingFileChooserCallback?.onReceiveValue(uris)
        pendingFileChooserCallback = null
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun showMessage(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    private fun startDownloadPolling() {
        if (downloadSyncJob?.isActive == true) return
        downloadSyncJob = viewModelScope.launch {
            while (isActive) {
                val hasActive = downloadManager.syncActiveDownloads()
                if (!hasActive) break
                delay(700L)
            }
        }
    }

    private fun updateTab(tabId: String, transform: (BrowserTab) -> BrowserTab) {
        _uiState.update { state ->
            state.copy(
                tabs = state.tabs.map { if (it.id == tabId) transform(it) else it },
            )
        }
    }

    override fun onCleared() {
        onAppExitPrivacyCleanup()
        webViewRegistry.destroyAll()
        super.onCleared()
    }
}
