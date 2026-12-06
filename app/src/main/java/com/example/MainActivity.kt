package com.example

import android.net.Uri
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.BrowserSettings
import com.example.data.model.BrowserTab
import com.example.ui.BrowserDestination
import com.example.ui.BrowserViewModel
import com.example.ui.components.AboutScreen
import com.example.ui.components.BookmarkEditDialog
import com.example.ui.components.BookmarksScreen
import com.example.ui.components.BrowserBottomBar
import com.example.ui.components.BrowserTopBar
import com.example.ui.components.DownloadsScreen
import com.example.ui.components.HomePage
import com.example.ui.components.PrivacyDashboardScreen
import com.example.ui.components.SettingsScreen
import com.example.ui.components.TabSwitcherOverlay
import com.example.ui.theme.LocalNovaAccents
import com.example.ui.theme.TxNovaTheme

class MainActivity : ComponentActivity() {
    private val viewModel: BrowserViewModel by viewModels()

    private val singleFileLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        viewModel.deliverFilePickerResult(uri?.let { arrayOf(it) })
    }

    private val multipleFileLauncher = registerForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris: List<Uri> ->
        viewModel.deliverFilePickerResult(if (uris.isEmpty()) null else uris.toTypedArray())
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        handleIncomingIntent(intent?.data)

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
            val folders by viewModel.bookmarkFolders.collectAsStateWithLifecycle()
            val downloads by viewModel.downloads.collectAsStateWithLifecycle()

            var customVideoView by remember { mutableStateOf<View?>(null) }
            var customViewCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

            DisposableEffect(Unit) {
                viewModel.onLaunchFilePicker = { acceptTypes, allowMultiple ->
                    val mimeFilter = acceptTypes
                        .filter { it.isNotBlank() && it.contains("/") }
                        .ifEmpty { listOf("*/*") }
                        .toTypedArray()
                    if (allowMultiple) {
                        multipleFileLauncher.launch(mimeFilter)
                    } else {
                        singleFileLauncher.launch(mimeFilter)
                    }
                }
                viewModel.onCustomViewRequested = { view, callback ->
                    customVideoView = view
                    customViewCallback = callback
                }
                viewModel.onCustomViewHidden = {
                    customViewCallback = null
                    customVideoView = null
                }
                onDispose {
                    viewModel.onLaunchFilePicker = null
                    viewModel.onCustomViewRequested = null
                    viewModel.onCustomViewHidden = null
                }
            }

            // Immersive system bars for full-screen video or full-screen browsing
            val isImmersive = customVideoView != null || uiState.isFullScreenUi
            LaunchedEffect(isImmersive) {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                if (isImmersive) {
                    controller.hide(WindowInsetsCompat.Type.systemBars())
                } else {
                    controller.show(WindowInsetsCompat.Type.systemBars())
                }
            }

            BackHandler(
                enabled = customVideoView != null ||
                    uiState.showTabSwitcher ||
                    uiState.destination != BrowserDestination.BROWSER ||
                    uiState.isFullScreenUi ||
                    !uiState.activeTab.isHomePage,
            ) {
                if (customVideoView != null) {
                    customViewCallback?.onCustomViewHidden()
                    customViewCallback = null
                    customVideoView = null
                } else {
                    viewModel.goBack()
                }
            }

            TxNovaTheme(themeMode = settings.themeMode) {
                val snackbarHostState = remember { SnackbarHostState() }

                LaunchedEffect(uiState.snackbarMessage) {
                    val msg = uiState.snackbarMessage
                    if (!msg.isNullOrBlank()) {
                        snackbarHostState.showSnackbar(msg)
                        viewModel.consumeSnackbar()
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    when (uiState.destination) {
                        BrowserDestination.BROWSER -> {
                            BrowserShell(
                                activeTab = uiState.activeTab,
                                tabsCount = uiState.tabs.size,
                                addressInput = uiState.addressInput,
                                isAddressFocused = uiState.isAddressFocused,
                                suggestions = uiState.suggestions,
                                settings = settings,
                                isBookmarked = bookmarks.any { it.url == uiState.activeTab.url },
                                isFullScreenUi = uiState.isFullScreenUi,
                                bookmarks = bookmarks,
                                shortcuts = uiState.sessionShortcuts,
                                snackbarHostState = snackbarHostState,
                                viewModel = viewModel,
                            )
                        }

                        BrowserDestination.BOOKMARKS -> {
                            BookmarksScreen(
                                bookmarks = bookmarks,
                                folders = folders,
                                onBack = { viewModel.navigateTo(BrowserDestination.BROWSER) },
                                onOpenBookmark = { url, inNewTab ->
                                    viewModel.openUrlInCurrentOrNewTab(url, inNewTab)
                                },
                                onAddBookmark = { viewModel.openAddBookmarkForCurrentPage() },
                                onEditBookmark = { viewModel.openEditBookmarkDialog(it) },
                                onDeleteBookmark = { viewModel.deleteBookmark(it) },
                            )
                        }

                        BrowserDestination.DOWNLOADS -> {
                            DownloadsScreen(
                                downloads = downloads,
                                onBack = { viewModel.navigateTo(BrowserDestination.BROWSER) },
                                onRefresh = { viewModel.refreshDownloadsNow() },
                                onOpenFile = { viewModel.openDownloadedFile(it) },
                                onRemoveRecord = { viewModel.removeDownload(it) },
                                onClearCompleted = { viewModel.clearCompletedDownloads() },
                            )
                        }

                        BrowserDestination.PRIVACY -> {
                            PrivacyDashboardScreen(
                                metrics = uiState.privacyMetrics,
                                settings = settings,
                                onBack = { viewModel.navigateTo(BrowserDestination.BROWSER) },
                                onToggleBlockThirdPartyCookies = { viewModel.setBlockThirdPartyCookies(it) },
                                onToggleClearOnExit = { viewModel.setClearDataOnExit(it) },
                                onClearAllBrowsingData = { closeTabs ->
                                    viewModel.clearAllBrowsingData(closeTabs)
                                },
                            )
                        }

                        BrowserDestination.SETTINGS -> {
                            SettingsScreen(
                                settings = settings,
                                onBack = { viewModel.navigateTo(BrowserDestination.BROWSER) },
                                onThemeModeChanged = { viewModel.updateThemeMode(it) },
                                onSearchEngineChanged = { viewModel.updateSearchEngine(it) },
                                onJavaScriptChanged = { viewModel.setJavaScriptEnabled(it) },
                                onDesktopDefaultChanged = { viewModel.setDesktopSiteDefault(it) },
                                onBlockThirdPartyCookiesChanged = { viewModel.setBlockThirdPartyCookies(it) },
                                onClearOnExitChanged = { viewModel.setClearDataOnExit(it) },
                                onSearchSuggestionsChanged = { viewModel.setSearchSuggestionsEnabled(it) },
                                onShowQuickShortcutsChanged = { viewModel.setShowQuickShortcuts(it) },
                                onShowGreetingChanged = { viewModel.setShowGreeting(it) },
                                onClearAllBrowsingData = { viewModel.clearAllBrowsingData(false) },
                                onClearFinishedDownloads = { viewModel.clearCompletedDownloads() },
                                onOpenAbout = { viewModel.navigateTo(BrowserDestination.ABOUT) },
                            )
                        }

                        BrowserDestination.ABOUT -> {
                            AboutScreen(
                                onBack = { viewModel.navigateTo(BrowserDestination.BROWSER) },
                            )
                        }
                    }

                    // Tab Switcher Modal Overlay
                    AnimatedVisibility(
                        visible = uiState.showTabSwitcher,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        TabSwitcherOverlay(
                            tabs = uiState.tabs,
                            activeTabId = uiState.activeTabId,
                            onSelectTab = { viewModel.switchTab(it) },
                            onCloseTab = { viewModel.closeTab(it) },
                            onNewTab = { viewModel.openNewTab() },
                            onCloseAllTabs = { viewModel.closeAllTabs() },
                            onDismiss = { viewModel.toggleTabSwitcher(false) },
                        )
                    }

                    // Bookmark Add/Edit Dialog
                    val pendingBookmark = uiState.pendingBookmarkDialog
                    if (uiState.showAddBookmarkDialog && pendingBookmark != null) {
                        BookmarkEditDialog(
                            initialBookmark = pendingBookmark,
                            existingFolders = folders,
                            onDismiss = { viewModel.dismissBookmarkDialog() },
                            onSave = { id, title, url, folder ->
                                viewModel.saveBookmark(id, title, url, folder)
                            },
                        )
                    }

                    // Fullscreen HTML5 Video Container
                    val videoView = customVideoView
                    if (videoView != null) {
                        AndroidView(
                            factory = { ctx ->
                                FrameLayout(ctx).apply {
                                    setBackgroundColor(android.graphics.Color.BLACK)
                                    (videoView.parent as? ViewGroup)?.removeView(videoView)
                                    addView(videoView)
                                }
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent.data)
    }

    private fun handleIncomingIntent(uri: Uri?) {
        val url = uri?.toString() ?: return
        if (url.startsWith("http://") || url.startsWith("https://")) {
            viewModel.openNewTab(url)
        }
    }

    override fun onStop() {
        super.onStop()
        if (isFinishing) {
            viewModel.onAppExitPrivacyCleanup()
        }
    }
}

@Composable
private fun BrowserShell(
    activeTab: BrowserTab,
    tabsCount: Int,
    addressInput: String,
    isAddressFocused: Boolean,
    suggestions: List<String>,
    settings: BrowserSettings,
    isBookmarked: Boolean,
    isFullScreenUi: Boolean,
    bookmarks: List<com.example.data.local.BookmarkEntity>,
    shortcuts: List<com.example.data.model.QuickShortcut>,
    snackbarHostState: SnackbarHostState,
    viewModel: BrowserViewModel,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isCompactLayout = maxWidth < 640.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                if (!isFullScreenUi) {
                    BrowserTopBar(
                        activeTab = activeTab,
                        tabCount = tabsCount,
                        addressInput = addressInput,
                        isAddressFocused = isAddressFocused,
                        suggestions = suggestions,
                        searchEngine = settings.searchEngine,
                        isBookmarked = isBookmarked,
                        isCompactLayout = isCompactLayout,
                        onAddressChanged = { viewModel.onAddressInputChanged(it) },
                        onAddressFocusChanged = { viewModel.onAddressFocusChanged(it) },
                        onSubmitUrl = { viewModel.submitSearchOrUrl(it) },
                        onBack = { viewModel.goBack() },
                        onForward = { viewModel.goForward() },
                        onReloadOrStop = { viewModel.reloadOrStop() },
                        onHome = { viewModel.goHome() },
                        onNewTab = { viewModel.openNewTab() },
                        onOpenTabSwitcher = { viewModel.toggleTabSwitcher(true) },
                        onBookmarkClick = { viewModel.openAddBookmarkForCurrentPage() },
                        onToggleDesktopSite = { viewModel.toggleDesktopSiteForActiveTab() },
                        onToggleFullScreen = { viewModel.setFullScreenUi(true) },
                        onNavigateDestination = { viewModel.navigateTo(it) },
                    )
                }
            },
            bottomBar = {
                if (!isFullScreenUi && isCompactLayout) {
                    BrowserBottomBar(
                        activeTab = activeTab,
                        tabCount = tabsCount,
                        onBack = { viewModel.goBack() },
                        onForward = { viewModel.goForward() },
                        onHome = { viewModel.goHome() },
                        onNewTab = { viewModel.openNewTab() },
                        onOpenTabSwitcher = { viewModel.toggleTabSwitcher(true) },
                    )
                }
            },
            contentWindowInsets = WindowInsets.ime,
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .let { base ->
                        if (isFullScreenUi) base.windowInsetsPadding(WindowInsets.statusBars) else base
                    },
            ) {
                if (activeTab.isHomePage) {
                    HomePage(
                        settings = settings,
                        bookmarks = bookmarks,
                        shortcuts = shortcuts,
                        onSearchSubmit = { query -> viewModel.submitSearchOrUrl(query) },
                        onNavigateDestination = { viewModel.navigateTo(it) },
                        onToggleQuickShortcuts = { enabled ->
                            viewModel.setShowQuickShortcuts(enabled)
                        },
                    )
                } else {
                    ActiveWebViewHost(
                        tab = activeTab,
                        settings = settings,
                        viewModel = viewModel,
                    )
                }

                // Exit Full-Screen Floating Pill
                if (isFullScreenUi) {
                    val accents = LocalNovaAccents.current
                    Surface(
                        shape = CircleShape,
                        color = accents.glassSurface,
                        border = BorderStroke(1.dp, accents.glassBorder),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(14.dp),
                    ) {
                        IconButton(
                            onClick = { viewModel.setFullScreenUi(false) },
                            modifier = Modifier.testTag("exit_fullscreen_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.FullscreenExit,
                                contentDescription = "Exit full screen",
                                tint = accents.glowPrimary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveWebViewHost(
    tab: BrowserTab,
    settings: BrowserSettings,
    viewModel: BrowserViewModel,
) {
    val context = LocalContext.current

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { ctx ->
                FrameLayout(ctx).apply {
                    val wv = viewModel.webViewRegistry.getOrCreateWebView(
                        context = ctx,
                        tabId = tab.id,
                        isDesktopMode = tab.isDesktopMode,
                        settings = settings,
                        callbacks = viewModel.webViewCallbacks,
                    )
                    (wv.parent as? ViewGroup)?.removeView(wv)
                    addView(wv)
                    if (tab.url.isNotBlank() && wv.url != tab.url) {
                        wv.loadUrl(tab.url)
                    }
                }
            },
            update = { container ->
                val wv = viewModel.webViewRegistry.getOrCreateWebView(
                    context = context,
                    tabId = tab.id,
                    isDesktopMode = tab.isDesktopMode,
                    settings = settings,
                    callbacks = viewModel.webViewCallbacks,
                )
                if (wv.parent !== container) {
                    (wv.parent as? ViewGroup)?.removeView(wv)
                    container.removeAllViews()
                    container.addView(wv)
                }
                if (tab.url.isNotBlank() && wv.url.isNullOrBlank()) {
                    wv.loadUrl(tab.url)
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .testTag("active_webview"),
        )

        // Clean inline error card if page load failed
        if (!tab.lastError.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
                    .fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Page failed to load",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = tab.lastError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(onClick = { viewModel.reloadOrStop() }) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Retry")
                    }
                }
            }
        }
    }
}
