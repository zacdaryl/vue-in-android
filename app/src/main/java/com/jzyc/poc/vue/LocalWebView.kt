package com.jzyc.poc.vue

import android.content.Context
import android.graphics.Color
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.webkit.WebViewAssetLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * A composable that displays a WebView loading local assets from the assets folder. Supports back
 * navigation and external URL loading.
 *
 * @param url The URL to load in the WebView
 * @param modifier Modifier to be applied to the WebView
 */
@Suppress("COMPOSE_APPLIER_CALL_MISMATCH")
@Composable
fun LocalWebView(
    url: String = "https://appassets.androidplatform.net/assets/index.html",
    modifier: Modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
) {
    // Hold a reference to the WebView
    var webView by remember { mutableStateOf<WebView?>(null) }

    // Track whether WebView can go back
    var canGoBack by remember { mutableStateOf(false) }

    // Track loading state
    var isLoading by remember { mutableStateOf(true) }

    // Track unzip state
    var isUnzipComplete by remember { mutableStateOf(false) }
    val context = LocalContext.current

    // Handle back button press
    BackHandler(enabled = canGoBack) { webView?.goBack() }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            val targetDir = File(context.filesDir, "www")
            // Unzip app.zip to internal storage
            ZipUtils.unzipFromAssets(context, "app.zip", targetDir)
            isUnzipComplete = true
        }
    }

    if (isUnzipComplete) {
        Box(modifier = modifier) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    createWebView(
                        ctx,
                        url,
                        onCanGoBackChanged = { canGoBack = it },
                        onLoadingChanged = { isLoading = it }
                    )
                        .also { webView = it }
                }
            )

            // Show progress bar at the top when loading
            if (isLoading) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                )
            }
        }
    } else {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            androidx.compose.material3.CircularProgressIndicator()
        }
    }
}

/**
 * Creates and configures a WebView instance.
 *
 * @param context Android context
 * @param url Initial URL to load
 * @param onCanGoBackChanged Callback invoked when the back navigation state changes
 * @param onLoadingChanged Callback invoked when the loading state changes
 * @return Configured WebView instance
 */
private fun createWebView(
    context: Context,
    url: String,
    onCanGoBackChanged: (Boolean) -> Unit,
    onLoadingChanged: (Boolean) -> Unit
): WebView {
    val targetDir = File(context.filesDir, "www")
    val assetLoader =
        WebViewAssetLoader.Builder()
            .addPathHandler(
                "/assets/",
                WebViewAssetLoader.InternalStoragePathHandler(context, targetDir)
            )
            .build()
    WebView.setWebContentsDebuggingEnabled(true)
    return WebView(context).apply {
        settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
        }
        setBackgroundColor(Color.TRANSPARENT)
        webViewClient = createWebViewClient(assetLoader, onCanGoBackChanged, onLoadingChanged)
        loadUrl(url)
    }
}

/**
 * Creates a custom WebViewClient that handles local asset loading and external URLs.
 *
 * @param assetLoader WebViewAssetLoader for handling local assets
 * @param onCanGoBackChanged Callback invoked when the back navigation state changes
 * @param onLoadingChanged Callback invoked when the loading state changes
 * @return Configured WebViewClient
 */
private fun createWebViewClient(
    assetLoader: WebViewAssetLoader,
    onCanGoBackChanged: (Boolean) -> Unit,
    onLoadingChanged: (Boolean) -> Unit
): WebViewClient {
    return object : WebViewClient() {
        override fun shouldInterceptRequest(
            view: WebView,
            request: WebResourceRequest
        ): WebResourceResponse? {
            // Only intercept requests for our virtual domain
            return if (request.url.host == "appassets.androidplatform.net") {
                assetLoader.shouldInterceptRequest(request.url)
            } else {
                // Let WebView handle external URLs normally
                null
            }
        }

        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
            // Load all URLs in the same WebView
            return false
        }

        override fun onPageStarted(
            view: WebView?,
            url: String?,
            favicon: android.graphics.Bitmap?
        ) {
            super.onPageStarted(view, url, favicon)
            // Show progress bar when page starts loading
            onLoadingChanged(true)
        }

        override fun onPageFinished(view: WebView?, url: String?) {
            super.onPageFinished(view, url)
            // Update canGoBack state whenever a page finishes loading
            onCanGoBackChanged(view?.canGoBack() ?: false)
            // Hide progress bar when page finishes loading
            onLoadingChanged(false)
        }
    }
}
