package com.example.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class SanitizeDonationUrlTest {

    @Test
    fun httpsUrlsPassThrough() {
        assertEquals(
            "https://www.gofundme.com/f/example",
            sanitizeDonationUrl("  https://www.gofundme.com/f/example  "),
        )
        assertEquals("https://heliostrust.example/solar-valley", sanitizeDonationUrl("https://heliostrust.example/solar-valley"))
    }

    @Test
    fun httpIsUpgraded() {
        assertEquals("https://example.org/give", sanitizeDonationUrl("http://example.org/give"))
    }

    @Test
    fun dangerousOrMalformedUrlsAreDropped() {
        assertEquals("", sanitizeDonationUrl(""))
        assertEquals("", sanitizeDonationUrl("javascript:alert(1)"))
        assertEquals("", sanitizeDonationUrl("data:text/html,hi"))
        assertEquals("", sanitizeDonationUrl("//example.org/give"))
        assertEquals("", sanitizeDonationUrl("https://user:pass@example.org/give"))
        assertEquals("", sanitizeDonationUrl("https://exa mple.org/give"))
        assertEquals("", sanitizeDonationUrl("https://localhost/give"))
        assertEquals("", sanitizeDonationUrl("not a url"))
    }
}
