package com.jzyc.poc.vue

import android.graphics.Color
import android.os.Bundle
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.webkit.WebViewAssetLoader
import com.jzyc.poc.vue.ui.theme.VueInAndroidTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VueInAndroidTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding -> LocalVueScreen() }
            }
        }
    }
}

@Composable
fun LocalVueScreen() {
    val context = LocalContext.current
    // Use the virtual domain URL
    val assetUrl = "https://appassets.androidplatform.net/assets/index.html"

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = {
            val assetLoader =
                WebViewAssetLoader.Builder()
                    .addPathHandler(
                        "/assets/",
                        WebViewAssetLoader.AssetsPathHandler(context)
                    )
                    .build()

            WebView(context).apply {
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                }
                setBackgroundColor(Color.TRANSPARENT)
                webViewClient =
                    object : WebViewClient() {
                        override fun shouldInterceptRequest(
                            view: WebView,
                            request: WebResourceRequest
                        ): WebResourceResponse? {
                            return assetLoader.shouldInterceptRequest(request.url)
                        }
                    }
                loadUrl(assetUrl)
            }
        }
    )
}
