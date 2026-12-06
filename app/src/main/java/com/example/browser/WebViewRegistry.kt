package com.example.browser

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Build
import android.os.Message
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebViewDatabase
import android.widget.FrameLayout
import com.example.data.model.BrowserSettings

interface WebViewEventCallbacks {
    fun onPageStarted(tabId: String, url: String)
    fun onPageFinished(tabId: String, url: String, title: String?, preview: Bitmap?)
    fun onProgressChanged(tabId: String, progress: Int)
    fun onTitleReceived(tabId: String, title: String)
    fun onFaviconReceived(tabId: String, icon: Bitmap?)
    fun onNavigationStateChanged(tabId: String, canGoBack: Boolean, canGoForward: Boolean)
    fun onPageError(tabId: String, description: String)
    fun onDownloadRequested(
        url: String,
        userAgent: String?,
        contentDisposition: String?,
        mimeType: String?,
    )
    fun onFileChooserRequested(
        filePathCallback: ValueCallback<Array<Uri>>,
        acceptTypes: Array<String>,
        allowMultiple: Boolean,
    )
    fun onEnterFullScreenCustomView(view: View, callback: WebChromeClient.CustomViewCallback)
    fun onExitFullScreenCustomView()
    fun onOpenNewTabRequested(url: String)
}

class WebViewRegistry {
    private val webViews = mutableMapOf<String, WebView>()
    private var defaultUserAgent: String? = null

    companion object {
        private const val DESKTOP_USER_AGENT =
            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    }

    @SuppressLint("SetJavaScriptEnabled")
    fun getOrCreateWebView(
        context: Context,
        tabId: String,
        isDesktopMode: Boolean,
        settings: BrowserSettings,
        callbacks: WebViewEventCallbacks,
    ): WebView {
        webViews[tabId]?.let { existing ->
            applySettingsToWebView(existing, settings, isDesktopMode)
            return existing
        }

        val webView = WebView(context).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            if (defaultUserAgent == null) {
                defaultUserAgent = this.settings.userAgentString
            }
            configureWebViewSettings(this, settings, isDesktopMode)

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?,
                ): Boolean {
                    val uri = request?.url ?: return false
                    val scheme = uri.scheme?.lowercase() ?: return false
                    if (scheme == "http" || scheme == "https" || scheme == "about") {
                        return false
                    }
                    return handleExternalScheme(context, uri)
                }

                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    super.onPageStarted(view, url, favicon)
                    val safeUrl = url.orEmpty()
                    callbacks.onPageStarted(tabId, safeUrl)
                    callbacks.onNavigationStateChanged(
                        tabId,
                        view?.canGoBack() == true,
                        view?.canGoForward() == true,
                    )
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    val preview = view?.let { captureScaledPreview(it) }
                    callbacks.onPageFinished(
                        tabId = tabId,
                        url = url.orEmpty(),
                        title = view?.title,
                        preview = preview,
                    )
                    callbacks.onNavigationStateChanged(
                        tabId,
                        view?.canGoBack() == true,
                        view?.canGoForward() == true,
                    )
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?,
                ) {
                    super.onReceivedError(view, request, error)
                    if (request?.isForMainFrame == true) {
                        val desc = error?.description?.toString()?.takeIf { it.isNotBlank() }
                            ?: "Unable to load this page."
                        callbacks.onPageError(tabId, desc)
                    }
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    super.onProgressChanged(view, newProgress)
                    callbacks.onProgressChanged(tabId, newProgress)
                }

                override fun onReceivedTitle(view: WebView?, title: String?) {
                    super.onReceivedTitle(view, title)
                    if (!title.isNullOrBlank()) {
                        callbacks.onTitleReceived(tabId, title)
                    }
                }

                override fun onReceivedIcon(view: WebView?, icon: Bitmap?) {
                    super.onReceivedIcon(view, icon)
                    callbacks.onFaviconReceived(tabId, icon)
                }

                override fun onShowFileChooser(
                    webView: WebView?,
                    filePathCallback: ValueCallback<Array<Uri>>?,
                    fileChooserParams: FileChooserParams?,
                ): Boolean {
                    if (filePathCallback == null) return false
                    val acceptTypes = fileChooserParams?.acceptTypes ?: emptyArray()
                    val allowMultiple =
                        fileChooserParams?.mode == FileChooserParams.MODE_OPEN_MULTIPLE
                    callbacks.onFileChooserRequested(filePathCallback, acceptTypes, allowMultiple)
                    return true
                }

                override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                    if (view != null && callback != null) {
                        callbacks.onEnterFullScreenCustomView(view, callback)
                    }
                }

                override fun onHideCustomView() {
                    callbacks.onExitFullScreenCustomView()
                }

                override fun onCreateWindow(
                    view: WebView?,
                    isDialog: Boolean,
                    isUserGesture: Boolean,
                    resultMsg: Message?,
                ): Boolean {
                    val hitResult = view?.hitTestResult
                    val targetUrl = hitResult?.extra
                    if (!targetUrl.isNullOrBlank() &&
                        (targetUrl.startsWith("http://") || targetUrl.startsWith("https://"))
                    ) {
                        callbacks.onOpenNewTabRequested(targetUrl)
                        return false
                    }
                    val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                    val tempWebView = WebView(context)
                    tempWebView.webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            w: WebView?,
                            request: WebResourceRequest?,
                        ): Boolean {
                            val newUrl = request?.url?.toString()
                            if (!newUrl.isNullOrBlank()) {
                                callbacks.onOpenNewTabRequested(newUrl)
                            }
                            tempWebView.destroy()
                            return true
                        }
                    }
                    transport.webView = tempWebView
                    resultMsg.sendToTarget()
                    return true
                }
            }

            setDownloadListener { url, userAgent, contentDisposition, mimetype, _ ->
                if (!url.isNullOrBlank()) {
                    callbacks.onDownloadRequested(url, userAgent, contentDisposition, mimetype)
                }
            }
        }

        webViews[tabId] = webView
        return webView
    }

    fun getWebView(tabId: String): WebView? = webViews[tabId]

    fun applySettingsToAll(settings: BrowserSettings, desktopOverrides: Map<String, Boolean>) {
        webViews.forEach { (tabId, webView) ->
            val desktop = desktopOverrides[tabId] ?: settings.desktopSiteDefault
            applySettingsToWebView(webView, settings, desktop)
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configureWebViewSettings(
        webView: WebView,
        settings: BrowserSettings,
        isDesktopMode: Boolean,
    ) {
        webView.settings.apply {
            javaScriptEnabled = settings.javaScriptEnabled
            domStorageEnabled = true
            databaseEnabled = false
            @Suppress("DEPRECATION")
            saveFormData = false
            useWideViewPort = true
            loadWithOverviewMode = true
            builtInZoomControls = true
            displayZoomControls = false
            setSupportMultipleWindows(true)
            javaScriptCanOpenWindowsAutomatically = false
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                safeBrowsingEnabled = true
            }
            userAgentString = if (isDesktopMode) DESKTOP_USER_AGENT else defaultUserAgent
        }

        val cookieManager = CookieManager.getInstance()
        cookieManager.setAcceptCookie(true)
        cookieManager.setAcceptThirdPartyCookies(webView, !settings.blockThirdPartyCookies)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun applySettingsToWebView(
        webView: WebView,
        settings: BrowserSettings,
        isDesktopMode: Boolean,
    ) {
        val currentUa = webView.settings.userAgentString
        val desiredUa = if (isDesktopMode) DESKTOP_USER_AGENT else defaultUserAgent
        webView.settings.javaScriptEnabled = settings.javaScriptEnabled
        if (desiredUa != null && currentUa != desiredUa) {
            webView.settings.userAgentString = desiredUa
        }
        CookieManager.getInstance()
            .setAcceptThirdPartyCookies(webView, !settings.blockThirdPartyCookies)
    }

    private fun handleExternalScheme(context: Context, uri: Uri): Boolean {
        val scheme = uri.scheme?.lowercase() ?: return true
        return try {
            val intent = if (scheme == "intent") {
                Intent.parseUri(uri.toString(), Intent.URI_INTENT_SCHEME).apply {
                    addCategory(Intent.CATEGORY_BROWSABLE)
                    component = null
                    selector = null
                }
            } else {
                Intent(Intent.ACTION_VIEW, uri)
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
            } else if (scheme == "intent") {
                val fallbackUrl = intent.getStringExtra("browser_fallback_url")
                if (!fallbackUrl.isNullOrBlank()) {
                    val fallbackIntent = Intent(Intent.ACTION_VIEW, Uri.parse(fallbackUrl))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(fallbackIntent)
                }
            }
            true
        } catch (_: Exception) {
            true
        }
    }

    private fun captureScaledPreview(webView: WebView): Bitmap? {
        if (webView.width <= 0 || webView.height <= 0) return null
        return runCatching {
            val targetWidth = 300
            val aspect = webView.height.toFloat() / webView.width.toFloat()
            val targetHeight = (targetWidth * aspect).toInt().coerceIn(180, 520)
            val bitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.RGB_565)
            val canvas = Canvas(bitmap)
            val scale = targetWidth.toFloat() / webView.width.toFloat()
            canvas.scale(scale, scale)
            webView.draw(canvas)
            bitmap
        }.getOrNull()
    }

    fun clearAllBrowsingData(context: Context) {
        val cookieManager = CookieManager.getInstance()
        cookieManager.removeAllCookies(null)
        cookieManager.flush()
        WebStorage.getInstance().deleteAllData()
        @Suppress("DEPRECATION")
        WebViewDatabase.getInstance(context).clearHttpAuthUsernamePassword()
        webViews.values.forEach { webView ->
            webView.clearCache(true)
            webView.clearFormData()
            webView.clearHistory()
        }
    }

    fun destroyTab(tabId: String) {
        webViews.remove(tabId)?.let { wv ->
            (wv.parent as? ViewGroup)?.removeView(wv)
            wv.stopLoading()
            wv.clearHistory()
            wv.clearCache(true)
            wv.destroy()
        }
    }

    fun destroyAll() {
        webViews.keys.toList().forEach { destroyTab(it) }
    }
}
