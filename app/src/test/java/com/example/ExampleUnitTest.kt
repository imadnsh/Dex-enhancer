package com.example

import com.example.model.DefaultOptimizationTips
import com.example.model.DefaultProfiles
import com.example.model.DiscoveredPeer
import com.example.model.NetworkMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun networkMode_roundTripFromId() {
        NetworkMode.entries.forEach { mode ->
            assertEquals(mode, NetworkMode.fromId(mode.id))
        }
        assertEquals(NetworkMode.AUTO_SMART, NetworkMode.fromId("unknown_id"))
        assertEquals(NetworkMode.AUTO_SMART, NetworkMode.fromId(null))
        assertEquals(null, NetworkMode.concreteFromId(NetworkMode.AUTO_SMART.id))
        assertEquals(NetworkMode.P2P_5GHZ, NetworkMode.concreteFromId(NetworkMode.P2P_5GHZ.id))
    }

    @Test
    fun defaultProfiles_andOptimizationTips_areValid() {
        assertTrue(DefaultProfiles.size >= 3)
        assertTrue(DefaultProfiles.all { it.id.isNotBlank() && it.name.isNotBlank() })
        assertTrue(DefaultProfiles.any { it.mode == NetworkMode.P2P_5GHZ })
        assertTrue(DefaultProfiles.any { it.mode == NetworkMode.P2P_24GHZ })
        assertTrue(DefaultProfiles.any { it.mode == NetworkMode.LOCAL_HOTSPOT })
        assertTrue(DefaultOptimizationTips.size >= 5)
        assertTrue(DefaultOptimizationTips.all { it.id.isNotBlank() && it.title.isNotBlank() })
    }

    @Test
    fun discoveredPeer_statusLabels_areArabic() {
        val connected = DiscoveredPeer("Screen", "AA:BB:CC:DD:EE:FF", "", statusCode = 0, isGroupOwner = false)
        val invited = DiscoveredPeer("Screen", "AA:BB:CC:DD:EE:FF", "", statusCode = 1, isGroupOwner = false)
        val available = DiscoveredPeer("Screen", "AA:BB:CC:DD:EE:FF", "", statusCode = 3, isGroupOwner = false)
        assertEquals("متصل", connected.statusLabelAr)
        assertEquals("مدعو", invited.statusLabelAr)
        assertEquals("متاح", available.statusLabelAr)
    }
}
