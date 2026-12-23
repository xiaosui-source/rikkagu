package me.rerere.rikkahub.ui.pages.token

import android.util.Log
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.launch
import me.rerere.rikkahub.R
import me.rerere.rikkahub.ui.pages.token.components.UrlConfigDialog
import me.rerere.rikkahub.ui.pages.token.model.NavDestination
import me.rerere.rikkahub.ui.pages.token.model.UrlConfig
import me.rerere.rikkahub.ui.pages.token.model.getIconForIndex
import me.rerere.rikkahub.ui.pages.token.preferences.UrlConfigManager
import me.rerere.rikkahub.ui.pages.token.webview.WebViewConfig

/** Token configuration screen with provider navigation and editable URL presets. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TokenConfigWebViewScreen(onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val urlConfigManager = remember(context) { UrlConfigManager(context) }
    val urlConfig by urlConfigManager.urlConfigFlow.collectAsState(initial = UrlConfig())

    var isLoading by remember { mutableStateOf(true) }
    var selectedTabIndex by remember { mutableStateOf(0) }
    var showConfigDialog by remember { mutableStateOf(false) }
    val webView = remember { WebViewConfig.createWebView(context) }

    val navDestinations = remember(urlConfig) {
        urlConfig.tabs.take(4).mapIndexed { index, tab ->
            NavDestination(tab.title, tab.url, getIconForIndex(index))
        }
    }

    fun navigateTo(url: String, index: Int) {
        isLoading = true
        webView.loadUrl(url)
        selectedTabIndex = index
    }

    val webViewClient = remember {
        object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val uri = request?.url ?: return false
                val url = uri.toString()
                if (url.startsWith("alipays:") || url.startsWith("alipay:") ||
                    url.startsWith("weixin:") || url.startsWith("weixins:")) {
                    return try {
                        val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, uri).apply {
                            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                        true
                    } catch (e: Exception) {
                        Log.e("TokenConfigWebView", "Unable to open external payment app", e)
                        false
                    }
                }
                return false
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                isLoading = false
                url?.let { finishedUrl ->
                    navDestinations.forEachIndexed { index, destination ->
                        if (finishedUrl.contains(destination.url) || destination.url.contains(finishedUrl)) {
                            selectedTabIndex = index
                        }
                    }
                }
            }
        }
    }

    DisposableEffect(webView, webViewClient, urlConfig.signInUrl) {
        webView.webViewClient = webViewClient
        if (urlConfig.signInUrl.isNotBlank()) webView.loadUrl(urlConfig.signInUrl)
        onDispose {
            webView.stopLoading()
            webView.destroy()
        }
    }

    if (showConfigDialog) {
        UrlConfigDialog(
            currentConfig = urlConfig,
            onSave = { updated ->
                scope.launch {
                    runCatching { urlConfigManager.saveUrlConfig(updated) }
                        .onSuccess { showConfigDialog = false }
                        .onFailure {
                            snackbarHostState.showSnackbar(it.message ?: context.getString(R.string.save_failed))
                        }
                }
            },
            onDismiss = { showConfigDialog = false }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(urlConfig.name) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) { Text("‹", fontSize = 26.sp) }
                },
                actions = {
                    IconButton(onClick = { showConfigDialog = true }) { Text("⚙") }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp
            ) {
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth().height(60.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        navDestinations.forEachIndexed { index, destination ->
                            val selected = selectedTabIndex == index
                            Column(
                                modifier = Modifier.weight(1f).fillMaxSize().clickable {
                                    navigateTo(destination.url, index)
                                }.padding(4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(destination.icon, fontSize = 20.sp)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    destination.title,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                                    color = if (selected) MaterialTheme.colorScheme.primary else Color.Gray
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            AndroidView(factory = { webView }, modifier = Modifier.fillMaxSize())
            if (isLoading) {
                LinearProgressIndicator(
                    modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = Color.Transparent
                )
            }
        }
    }
}
