package com.cinema.absolutecinema

import android.annotation.SuppressLint
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import java.io.ByteArrayInputStream

class WebViewActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var cursorView: ImageView
    private var cursorX = 0f
    private var cursorY = 0f
    private val cursorSpeed = 25f
    private val hideCursorHandler = Handler(Looper.getMainLooper())
    private lateinit var hideCursorRunnable: Runnable
    private val HIDE_DELAY = 3000L
    private var backPressedTime: Long = 0

    private val adHosts = hashSetOf(
        "doubleclick.net", "adservice.google.com", "googleads.g.doubleclick.net",
        "ad-delivery.net", "admob.com", "adsafeprotected.com", "advertising.com",
        "criteo.com", "pubmatic.com", "yieldmo.com", "googlesyndication.com",
        "amazon-adsystem.com", "facebook.com/tr", "google-analytics.com",
        "googletagmanager.com", "scorecardresearch.com", "outbrain.com",
        "taboola.com", "adsrvr.org", "adnxs.com", "adsymptotic.com"
    )

    private val blockedResponse = WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))

    // Variable to store our "home base" or trusted domain
    private var trustedHost: String? = null

    @SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.addFlags(WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        or View.SYSTEM_UI_FLAG_FULLSCREEN
                        or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                )

        setContentView(R.layout.activity_web_view)

        webView = findViewById(R.id.webView)
        cursorView = findViewById(R.id.cursorImageView)
        val url = intent.getStringExtra("EXTRA_URL")

        // Store the trusted host from the initial URL
        if (url != null) {
            try {
                trustedHost = Uri.parse(url).host
            } catch (e: Exception) {
                // Ignore if the URL is malformed, trustedHost will be null
            }
        }

        setupWebView()

        if (url != null) {
            webView.loadUrl(url)
        }

        initializeCursor()
        setupBackPressedLogic()
        setupCursorHiding()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        webView.setLayerType(View.LAYER_TYPE_HARDWARE, null)

        val settings = webView.settings

        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.databaseEnabled = true
        settings.loadWithOverviewMode = true
        settings.useWideViewPort = true
        settings.setSupportZoom(true)
        settings.builtInZoomControls = true
        settings.displayZoomControls = false
        settings.cacheMode = WebSettings.LOAD_DEFAULT
        settings.mediaPlaybackRequiresUserGesture = false
        settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
        settings.setRenderPriority(WebSettings.RenderPriority.HIGH)
        settings.setEnableSmoothTransition(true)
        settings.layoutAlgorithm = WebSettings.LayoutAlgorithm.TEXT_AUTOSIZING

        val tvUserAgent = "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36 Smart-TV"
        settings.userAgentString = tvUserAgent

        webView.webChromeClient = object : WebChromeClient() {
            override fun onCreateWindow(view: WebView?, isDialog: Boolean, isUserGesture: Boolean, resultMsg: Message?): Boolean {
                return false // Block pop-ups
            }

            override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                super.onShowCustomView(view, callback)
                cursorView.visibility = View.GONE
            }

            override fun onHideCustomView() {
                super.onHideCustomView()
                cursorView.visibility = View.VISIBLE
            }
        }

        webView.webViewClient = object : WebViewClient() {
            // Block ad network domains
            override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
                request?.url?.let { url ->
                    if (isAdUrl(url)) {
                        return blockedResponse
                    }
                }
                return super.shouldInterceptRequest(view, request)
            }

            // Proactively block redirects to different domains
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val newUrl = request?.url
                if (newUrl != null && trustedHost != null) {
                    val newHost = newUrl.host
                    if (newHost != null && !newHost.contains(trustedHost!!, ignoreCase = true)) {
                        runOnUiThread {
                            Toast.makeText(this@WebViewActivity, "Redirect blocked", Toast.LENGTH_SHORT).show()
                        }
                        return true // This stops the navigation
                    }
                }
                return false // Allow navigation within the trusted host
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                val js = """
                    (function() {
                        var meta = document.querySelector('meta[name="viewport"]');
                        if (!meta) {
                            meta = document.createElement('meta');
                            meta.setAttribute('name', 'viewport');
                            document.getElementsByTagName('head')[0].appendChild(meta);
                        }
                        meta.setAttribute('content', 'width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no');
                    })();
                """.trimIndent()
                view?.evaluateJavascript(js, null)
            }
        }
    }

    private fun initializeCursor() {
        val displayMetrics = resources.displayMetrics
        cursorX = (displayMetrics.widthPixels / 2).toFloat()
        cursorY = (displayMetrics.heightPixels / 2).toFloat()
        updateCursorPosition()
    }

    private fun isAdUrl(url: Uri): Boolean {
        val host = url.host ?: return false
        return adHosts.any { adHost -> host.contains(adHost, ignoreCase = true) }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            resetHideCursorTimer()
            when (event.keyCode) {
                KeyEvent.KEYCODE_DPAD_UP -> { cursorY -= cursorSpeed; handleCursorMovement(); return true }
                KeyEvent.KEYCODE_DPAD_DOWN -> { cursorY += cursorSpeed; handleCursorMovement(); return true }
                KeyEvent.KEYCODE_DPAD_LEFT -> { cursorX -= cursorSpeed; handleCursorMovement(); return true }
                KeyEvent.KEYCODE_DPAD_RIGHT -> { cursorX += cursorSpeed; handleCursorMovement(); return true }
                KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> { performClick(); return true }
                KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> { webView.evaluateJavascript("document.querySelector('video')?.paused ? document.querySelector('video')?.play() : document.querySelector('video')?.pause()", null); return true }
                KeyEvent.KEYCODE_MEDIA_PLAY -> { webView.evaluateJavascript("document.querySelector('video')?.play()", null); return true }
                KeyEvent.KEYCODE_MEDIA_PAUSE -> { webView.evaluateJavascript("document.querySelector('video')?.pause()", null); return true }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    private fun handleCursorMovement() {
        val displayMetrics = resources.displayMetrics
        cursorX = cursorX.coerceIn(0f, (displayMetrics.widthPixels - cursorView.width).toFloat())
        cursorY = cursorY.coerceIn(0f, (displayMetrics.heightPixels - cursorView.height).toFloat())
        updateCursorPosition()
        checkForEdgeScroll()
    }

    private fun performClick() {
        val clickX = cursorX + (cursorView.width / 2)
        val clickY = cursorY + (cursorView.height / 2)
        simulateClick(clickX, clickY)
    }

    private fun setupCursorHiding() {
        hideCursorRunnable = Runnable {
            cursorView.animate().alpha(0f).setDuration(300).withEndAction { cursorView.visibility = View.GONE }.start()
        }
        resetHideCursorTimer()
    }

    private fun resetHideCursorTimer() {
        cursorView.visibility = View.VISIBLE
        cursorView.alpha = 1f
        hideCursorHandler.removeCallbacks(hideCursorRunnable)
        hideCursorHandler.postDelayed(hideCursorRunnable, HIDE_DELAY)
    }

    private fun checkForEdgeScroll() {
        val screenHeight = resources.displayMetrics.heightPixels
        val scrollThreshold = 0.15f
        val scrollAmount = 75

        when {
            cursorY > screenHeight * (1 - scrollThreshold) -> webView.scrollBy(0, scrollAmount)
            cursorY < screenHeight * scrollThreshold -> webView.scrollBy(0, -scrollAmount)
        }
    }

    private fun updateCursorPosition() {
        cursorView.animate().x(cursorX).y(cursorY).setDuration(50).start()
    }

    private fun simulateClick(x: Float, y: Float) {
        val downTime = System.currentTimeMillis()
        val eventTime = System.currentTimeMillis()

        val downEvent = MotionEvent.obtain(downTime, eventTime, MotionEvent.ACTION_DOWN, x, y, 0)
        val upEvent = MotionEvent.obtain(downTime, eventTime + 10, MotionEvent.ACTION_UP, x, y, 0)

        webView.dispatchTouchEvent(downEvent)
        webView.dispatchTouchEvent(upEvent)

        downEvent.recycle()
        upEvent.recycle()
    }

    private fun setupBackPressedLogic() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    webView.canGoBack() -> webView.goBack()
                    backPressedTime + 2000 > System.currentTimeMillis() -> finish()
                    else -> {
                        Toast.makeText(this@WebViewActivity, "Press back again to exit", Toast.LENGTH_SHORT).show()
                        backPressedTime = System.currentTimeMillis()
                    }
                }
            }
        })
    }

    override fun onPause() {
        super.onPause()
        webView.onPause()
        webView.pauseTimers()
    }

    override fun onResume() {
        super.onResume()
        webView.onResume()
        webView.resumeTimers()
    }

    override fun onDestroy() {
        hideCursorHandler.removeCallbacksAndMessages(null)
        webView.clearHistory()
        webView.clearCache(true)
        webView.loadUrl("about:blank")
        webView.onPause()
        webView.removeAllViews()
        webView.destroyDrawingCache()
        webView.destroy()
        super.onDestroy()
    }

    override fun onLowMemory() {
        super.onLowMemory()
        webView.clearCache(true)
        webView.freeMemory()
    }
}