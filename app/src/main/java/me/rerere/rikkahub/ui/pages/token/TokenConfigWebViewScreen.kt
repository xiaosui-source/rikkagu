package me.rerere.rikkahub.ui.pages.token

import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import me.rerere.rikkahub.ui.pages.token.webview.WebViewConfig
import me.rerere.rikkahub.ui.pages.token.components.UrlConfigDialog
import me.rerere.rikkahub.ui.pages.token.model.UrlConfig
import me.rerere.rikkahub.ui.pages.token.preferences.UrlConfigManager

/** DeepSeek and provider token management WebView. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TokenConfigWebViewScreen(onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    val manager = remember(context) { UrlConfigManager(context) }
    val scope = rememberCoroutineScope()
    val config by manager.urlConfigFlow.collectAsState(initial = UrlConfig())
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by remember { mutableIntStateOf(0) }
    var showConfigDialog by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    val webView = remember { WebViewConfig.createWebView(context) }

    webView.webViewClient = remember {
        object : WebViewClient() {
            override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                isLoading = true
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                isLoading = false
            }
        }
    }

    LaunchedEffect(config.signInUrl) {
        if (webView.url.isNullOrBlank()) webView.loadUrl(config.signInUrl)
    }

    DisposableEffect(webView) {
        onDispose {
            webView.stopLoading()
            webView.destroy()
        }
    }

    if (showConfigDialog) {
        UrlConfigDialog(
            currentConfig = config,
            onSave = { updated ->
                showConfigDialog = false
                scope.launch {
                    runCatching { manager.saveUrlConfig(updated) }
                        .onFailure { snackbarHostState.showSnackbar(it.message ?: "Unable to save URL configuration") }
                }
            },
            onDismiss = { showConfigDialog = false }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Provider tokens") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) { Text("‹") }
                },
                actions = {
                    IconButton(onClick = { showConfigDialog = true }) { Text("⚙") }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            val tabs = config.tabs.take(4)
            if (tabs.isNotEmpty()) {
                TabRow(selectedTabIndex = selectedTab.coerceIn(tabs.indices)) {
                    tabs.forEachIndexed { index, tab ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = {
                                selectedTab = index
                                webView.loadUrl(tab.url)
                            },
                            text = { Text(tab.title) }
                        )
                    }
                }
            }
            if (isLoading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            AndroidView(
                factory = { webView },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
