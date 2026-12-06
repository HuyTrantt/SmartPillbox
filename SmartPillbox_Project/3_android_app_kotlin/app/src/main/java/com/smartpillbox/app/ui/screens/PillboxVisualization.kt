package com.smartpillbox.app.ui.screens

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import org.json.JSONObject

@SuppressLint("SetJavaScriptEnabled")
private class PillboxWebView(context: Context) : WebView(context) {

    private var pageReady = false

    private var latestJson = "{}"

    init {
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true

        isVerticalScrollBarEnabled = false
        isHorizontalScrollBarEnabled = false

        setBackgroundColor(Color.WHITE)

        webViewClient = object : WebViewClient() {

            override fun onPageFinished(
                view: WebView,
                url: String
            ) {
                pageReady = true
                renderLatestData()
            }
        }
    }

    fun updateData(
        data: PillboxVisualizationData
    ) {
        latestJson = JSONObject().apply {
            put("state", data.state)
            put("lidOpen", data.lidOpen)
            put("touch", data.touch)
            put("refill", data.refill)
            put("led", data.led)
            put("buzzer", data.buzzer)
            put("theme", data.theme)

            if (data.subtitle != null) {
                put("subtitle", data.subtitle)
            }
        }.toString()

        if (pageReady) {
            renderLatestData()
        }
    }

    private fun renderLatestData() {
        evaluateJavascript(
            "window.updatePillbox($latestJson);",
            null
        )
    }

    fun loadVisualization() {
        loadUrl(
            "file:///android_asset/pillbox_visualization/index.html"
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PillboxVisualization(
    data: PillboxVisualizationData,
    modifier: Modifier = Modifier
) {
    AndroidView(
        modifier = modifier,

        factory = { context ->
            PillboxWebView(context).apply {
                updateData(data)
                loadVisualization()
            }
        },

        update = { webView ->
            webView.updateData(data)
        }
    )
}


data class PillboxVisualizationData(
    val state: String = "NORMAL",
    val lidOpen: Boolean = false,
    val touch: Boolean = false,
    val refill: Boolean = false,
    val led: Boolean = false,
    val buzzer: Boolean = false,
    val subtitle: String? = null,
    val theme: String = "light"
)