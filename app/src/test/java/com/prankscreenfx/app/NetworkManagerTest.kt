package com.prankscreenfx.app

import com.prankscreenfx.app.core.network.NetworkManager
import org.junit.Assert.assertEquals
import org.junit.Test

class NetworkManagerTest {

    @Test
    fun calculateBackoffMs_doublesAndCapsAtMax() {
        assertEquals(500L, NetworkManager.calculateBackoffMs(0, 500L, 4000L))
        assertEquals(1000L, NetworkManager.calculateBackoffMs(1, 500L, 4000L))
        assertEquals(2000L, NetworkManager.calculateBackoffMs(2, 500L, 4000L))
        assertEquals(4000L, NetworkManager.calculateBackoffMs(3, 500L, 4000L))
        assertEquals(4000L, NetworkManager.calculateBackoffMs(5, 500L, 4000L))
    }
}
