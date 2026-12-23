package me.rerere.rikkahub.application

import me.rerere.rikkahub.LingxiApp

/**
 * Compatibility accessor for Operit-derived code that expects an application singleton.
 * The actual Android Application instance is owned by the current LingxiApp class.
 */
object OperitApplication {
    val instance: LingxiApp
        get() = checkNotNull(LingxiApp.INSTANCE) {
            "LingxiApp has not been created yet"
        }
}
