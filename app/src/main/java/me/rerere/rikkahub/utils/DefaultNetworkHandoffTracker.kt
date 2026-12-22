/*
 * 灵犀 Lingxi
 * 衍生自 Lingxi (https://github.com/xiaosui-source/rikkagu)，原作者 xiaosui-source
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package me.rerere.rikkahub.utils

/**
 * Pure state tracker for Android's default-network callbacks.
 *
 * Returns a change only when the active network handle actually changes. A matching
 * onLost clears the active handle so a later re-announcement of the same handle is
 * treated as a fresh network and invalidates network-bound caches again.
 */
internal class DefaultNetworkHandoffTracker {
    data class Handoff(val previousHandle: Long?, val newHandle: Long)

    private var activeHandle: Long? = null

    @Synchronized
    fun onAvailable(handle: Long): Handoff? {
        val previous = activeHandle
        if (previous == handle) return null
        activeHandle = handle
        return Handoff(previous, handle)
    }

    @Synchronized
    fun onLost(handle: Long): Boolean {
        if (activeHandle != handle) return false
        activeHandle = null
        return true
    }
}
