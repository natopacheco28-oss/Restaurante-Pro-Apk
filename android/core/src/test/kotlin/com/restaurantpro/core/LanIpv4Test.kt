package com.restaurantpro.core

import org.junit.Assert.*
import org.junit.Test

class LanIpv4Test {
    private fun link(ip: String, prefix: Int = 24) = listOf(LanIpv4.Link(ip, prefix))
    @Test fun rfc1918Networks() {
        listOf("192.168.1.20" to "192.168.1.3", "10.1.2.20" to "10.1.2.3", "172.20.1.20" to "172.20.1.3").forEach { (host, local) ->
            assertEquals(0, LanIpv4.select(host, link(local)))
        }
    }
    @Test fun cgnatIsLanEvenThoughJavaSiteLocalSaysNo() {
        assertFalse(java.net.InetAddress.getByName("100.64.2.10").isSiteLocalAddress)
        assertEquals(0, LanIpv4.select("100.64.2.10", link("100.64.2.11")))
        assertEquals(0, LanIpv4.select("100.127.2.10", link("192.168.1.11")))
    }
    @Test fun publicAddressOnActualWifiSubnetIsAccepted() {
        assertEquals(0, LanIpv4.select("198.18.4.10", link("198.18.4.11")))
    }
    @Test fun internetOffLinkIsRejected() {
        listOf("8.8.8.8", "1.1.1.1", "100.128.1.5", "172.32.0.1").forEach { host ->
            assertTrue(host, runCatching { LanIpv4.select(host, link("192.168.1.20")) }.isFailure)
        }
    }
    @Test fun mostSpecificMatchingInterfaceWins() {
        val links = listOf(LanIpv4.Link("10.1.1.5", 8), LanIpv4.Link("10.2.1.5", 24))
        assertEquals(1, LanIpv4.select("10.2.1.20", links))
    }
    @Test fun loopbackMulticastAndSpecialsAreNotPrincipalIps() {
        listOf("0.0.0.0", "0.1.2.3", "127.0.0.1", "224.0.0.251", "255.255.255.255").forEach { host ->
            assertTrue(host, runCatching { LanIpv4.select(host, link("192.168.1.3")) }.isFailure)
        }
    }
    @Test fun networkAndBroadcastAreRejected() {
        listOf("192.168.1.0", "192.168.1.255").forEach { host ->
            assertTrue(runCatching { LanIpv4.select(host, link("192.168.1.3")) }.isFailure)
        }
    }
    @Test fun invalidOrNonLiteralAddressesAreRejected() {
        listOf("256.1.1.1", "1.2.3", "1234.2.3.4", "1.2.3.-1", "localhost", "http://192.168.1.3", "192.168.1.3:5510", "::1").forEach { host ->
            assertTrue(host, runCatching { LanIpv4.parse(host) }.isFailure)
        }
    }
    @Test fun noWifiDoesNotFallBackToMobileData() {
        assertTrue(runCatching { LanIpv4.select("192.168.1.3", emptyList()) }.isFailure)
    }
    @Test fun inputWhitespaceAndOctetsAreNormalizedWithoutDns() {
        assertEquals("192.168.1.3", LanIpv4.normalized(" 192.168.001.003 "))
    }
    @Test fun defaultRouteIsNotEvidenceOfOnLinkInternetAccess() {
        assertTrue(runCatching { LanIpv4.select("8.8.8.8", link("10.0.0.2", 0)) }.isFailure)
    }
}
