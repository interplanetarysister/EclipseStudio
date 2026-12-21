package com.example.data.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetAddress

class UrlSafetyTest {

    @Test
    fun publicHttpsUrlIsAcceptedAndFragmentStripped() {
        val url = UrlSafety.validateFetchUrl("https://www.gofundme.com/f/example#section")
        assertNotNull(url)
        assertEquals("https", url!!.scheme)
        assertEquals("www.gofundme.com", url.host)
        assertNull(url.fragment)
    }

    @Test
    fun httpIsUpgradedToHttps() {
        val url = UrlSafety.validateFetchUrl("http://example.org/campaign")
        assertNotNull(url)
        assertEquals("https", url!!.scheme)
    }

    @Test
    fun nonHttpSchemesAreRejected() {
        assertNull(UrlSafety.validateFetchUrl("javascript:alert(1)"))
        assertNull(UrlSafety.validateFetchUrl("data:text/html;base64,SGVsbG8="))
        assertNull(UrlSafety.validateFetchUrl("file:///etc/passwd"))
        assertNull(UrlSafety.validateFetchUrl("//example.org/protocol-relative"))
        assertNull(UrlSafety.validateFetchUrl("example.org/no-scheme"))
    }

    @Test
    fun credentialsAndNonStandardPortsAreRejected() {
        assertNull(UrlSafety.validateFetchUrl("https://user:pass@example.org/"))
        assertNull(UrlSafety.validateFetchUrl("https://example.org:8443/"))
        assertNull(UrlSafety.validateFetchUrl("https://example.org:22/"))
        assertNotNull(UrlSafety.validateFetchUrl("https://example.org:443/"))
    }

    @Test
    fun localAndIntranetHostsAreRejected() {
        assertNull(UrlSafety.validateFetchUrl("https://localhost/admin"))
        assertNull(UrlSafety.validateFetchUrl("https://foo.localhost/"))
        assertNull(UrlSafety.validateFetchUrl("https://printer.local/"))
        assertNull(UrlSafety.validateFetchUrl("https://wiki.internal/"))
        assertNull(UrlSafety.validateFetchUrl("https://router.home.arpa/"))
        assertNull(UrlSafety.validateFetchUrl("https://intranet/"))
    }

    @Test
    fun privateAndReservedIpLiteralsAreRejected() {
        for (host in listOf(
            "127.0.0.1", "10.0.0.5", "172.16.0.1", "172.31.255.255", "192.168.1.1",
            "169.254.169.254", "100.64.0.1", "0.0.0.0", "192.0.2.1", "198.51.100.1",
            "203.0.113.1", "198.18.0.1", "224.0.0.1", "255.255.255.255",
        )) {
            assertNull(host, UrlSafety.validateFetchUrl("https://$host/"))
        }
        for (host in listOf("[::1]", "[::]", "[fe80::1]", "[fc00::1]", "[fd12::1]", "[ff02::1]", "[::ffff:127.0.0.1]", "[64:ff9b::a9fe:a9fe]", "[2001:db8::1]")) {
            assertNull(host, UrlSafety.validateFetchUrl("https://$host/"))
        }
    }

    @Test
    fun encodedIpHostsAreRejected() {
        assertNull(UrlSafety.validateFetchUrl("https://2130706433/")) // 127.0.0.1 as decimal
        assertNull(UrlSafety.validateFetchUrl("https://0x7f000001/"))
        assertNull(UrlSafety.validateFetchUrl("https://0177.0.0.1/")) // octal ambiguity
        assertNull(UrlSafety.validateFetchUrl("https://127.1/"))
    }

    @Test
    fun publicIpLiteralIsAccepted() {
        assertNotNull(UrlSafety.validateFetchUrl("https://8.8.8.8/"))
        assertNotNull(UrlSafety.validateFetchUrl("https://[2606:4700:4700::1111]/"))
    }

    @Test
    fun whitespaceAndControlCharactersAreRejected() {
        assertNull(UrlSafety.validateFetchUrl("https://exa mple.org/"))
        assertNull(UrlSafety.validateFetchUrl("https://example.org/\nSet-Cookie: x"))
    }

    @Test
    fun dnsAnswerValidationBlocksPrivateAddresses() {
        assertTrue(UrlSafety.isPublicAddress(InetAddress.getByName("8.8.8.8")))
        assertTrue(UrlSafety.isPublicAddress(InetAddress.getByName("2606:4700:4700::1111")))
        assertFalse(UrlSafety.isPublicAddress(InetAddress.getByName("192.168.0.1")))
        assertFalse(UrlSafety.isPublicAddress(InetAddress.getByName("::ffff:10.0.0.1")))
        assertFalse(UrlSafety.isPublicAddress(InetAddress.getByName("169.254.169.254")))
    }

    @Test
    fun validatingDnsRejectsBlockedHostNamesWithoutLookup() {
        val dns = UrlSafety.ValidatingDns()
        try {
            dns.lookup("localhost")
            throw AssertionError("expected UnknownHostException")
        } catch (expected: java.net.UnknownHostException) {
            // expected
        }
    }
}
