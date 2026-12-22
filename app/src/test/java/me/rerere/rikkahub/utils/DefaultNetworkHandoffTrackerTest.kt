/*
 * 灵犀 Lingxi
 * 衍生自 Lingxi (https://github.com/xiaosui-source/rikkagu)，原作者 xiaosui-source
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package me.rerere.rikkahub.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultNetworkHandoffTrackerTest {
    @Test
    fun initialNetworkAndRealHandoffAreReported() {
        val tracker = DefaultNetworkHandoffTracker()
        val first = tracker.onAvailable(10L)
        assertNotNull(first)
        assertEquals(null, first?.previousHandle)
        assertEquals(10L, first?.newHandle)

        val handoff = tracker.onAvailable(20L)
        assertNotNull(handoff)
        assertEquals(10L, handoff?.previousHandle)
        assertEquals(20L, handoff?.newHandle)
    }

    @Test
    fun repeatedAnnouncementOfSameNetworkDoesNotEvictAgain() {
        val tracker = DefaultNetworkHandoffTracker()
        tracker.onAvailable(10L)
        assertNull(tracker.onAvailable(10L))
        assertNull(tracker.onAvailable(10L))
    }

    @Test
    fun losingCurrentNetworkAllowsSameHandleToReturn() {
        val tracker = DefaultNetworkHandoffTracker()
        tracker.onAvailable(10L)
        assertTrue(tracker.onLost(10L))
        val returned = tracker.onAvailable(10L)
        assertNotNull(returned)
        assertEquals(null, returned?.previousHandle)
        assertEquals(10L, returned?.newHandle)
    }

    @Test
    fun losingAnOldOrNonDefaultNetworkDoesNotClearCurrentNetwork() {
        val tracker = DefaultNetworkHandoffTracker()
        tracker.onAvailable(20L)
        assertFalse(tracker.onLost(10L))
        assertNull(tracker.onAvailable(20L))
        assertTrue(tracker.onLost(20L))
    }
}
