package me.rerere.rikkahub.ui.pages.token.model

import kotlinx.serialization.Serializable

@Serializable
data class TabConfig(
    val title: String,
    val url: String
)

@Serializable
data class UrlConfig(
    val name: String = "DeepSeek",
    val signInUrl: String = "https://platform.deepseek.com/sign_in",
    val tabs: List<TabConfig> = listOf(
        TabConfig("API Key", "https://platform.deepseek.com/api_keys"),
        TabConfig("Usage", "https://platform.deepseek.com/usage"),
        TabConfig("Top Up", "https://platform.deepseek.com/top_up"),
        TabConfig("Profile", "https://platform.deepseek.com/profile")
    )
)

data class NavDestination(
    val title: String,
    val url: String,
    val icon: String
)

fun getIconForIndex(index: Int): String = when (index) {
    0 -> "🔑"
    1 -> "📊"
    2 -> "💳"
    3 -> "👤"
    else -> "🔑"
}
