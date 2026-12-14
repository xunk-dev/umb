package com.umbra.browser.web

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VpnGuardTest {
    @Test
    fun onlyTunnelInterfacesCount() {
        listOf("tun0", "ppp0", "wg0").forEach { assertTrue(VpnGuard.isVpn(it)) }
        listOf("wlan0", "rmnet_data0", "lo", "dummy0", "tunl0", "ipsec1").forEach { assertFalse(VpnGuard.isVpn(it)) }
    }
}
