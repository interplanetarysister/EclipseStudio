package com.example.data.ai

import okhttp3.Dns
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.net.InetAddress
import java.net.UnknownHostException

/**
 * SSRF hardening for the best-effort campaign-URL metadata fetch
 * (see docs/SECURITY_AND_RELEASE.md).
 *
 * Policy (explicit decisions, 2026-12-21):
 * - HTTPS only on the wire. A pasted http:// link is upgraded to https://
 *   before fetching; redirects may never downgrade to http.
 * - No embedded credentials, no non-standard ports (443 only), fragments
 *   are stripped (never sent).
 * - Host must be a public FQDN or a public IP literal. localhost, *.local,
 *   *.internal, *.home.arpa, single-label names and numeric-only hosts
 *   (decimal/hex IP encodings) are rejected.
 * - Every DNS answer must be a public address (see [isPublicAddress]);
 *   [ValidatingDns] enforces this at connect time so the addresses that
 *   were validated are the addresses OkHttp connects to (rebinding-safe
 *   for each connection; TLS hostname verification still uses the host).
 */
internal object UrlSafety {

    private val BLOCKED_SUFFIXES = listOf(".localhost", ".local", ".internal", ".home.arpa", ".lan", ".corp", ".intranet")

    /**
     * Returns a normalized, fetchable HTTPS URL, or null if [raw] must not
     * be fetched. http:// input is upgraded to https://.
     */
    fun validateFetchUrl(raw: String): HttpUrl? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed.length > 2048) return null
        if (trimmed.any { it.isWhitespace() || it.isISOControl() }) return null
        val upgraded = when {
            trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            trimmed.startsWith("http://", ignoreCase = true) -> "https://" + trimmed.substring(7)
            else -> return null
        }
        val url = upgraded.toHttpUrlOrNull() ?: return null
        return validateParsed(url)
    }

    /** Validates an already-parsed URL (used for every redirect hop). */
    fun validateParsed(url: HttpUrl): HttpUrl? {
        if (url.scheme != "https") return null
        if (url.username.isNotEmpty() || url.password.isNotEmpty()) return null
        if (url.port != 443) return null
        val host = url.host.lowercase().trimEnd('.')
        if (host.isEmpty() || host != url.host.lowercase().trimEnd('.')) return null
        if (!isPublicHostName(host)) return null
        // Strip any fragment; it is never sent to the server.
        return url.newBuilder().fragment(null).build()
    }

    /** Host-name / IP-literal policy, before DNS resolution. */
    fun isPublicHostName(hostRaw: String): Boolean {
        val host = hostRaw.lowercase().trimEnd('.')
        if (host.isEmpty() || host.length > 253) return false
        if (host == "localhost" || BLOCKED_SUFFIXES.any { host.endsWith(it) }) return false
        // IPv6 literal (OkHttp strips the brackets in HttpUrl.host).
        if (host.contains(':')) {
            val addr = parseIpLiteral(host) ?: return false
            return isPublicAddress(addr)
        }
        // IPv4 dotted-quad literal.
        if (host.all { it.isDigit() || it == '.' }) {
            val addr = parseIpv4Literal(host) ?: return false
            return isPublicAddress(addr)
        }
        // Numeric-only / hex encodings of an IPv4 address (e.g. 2130706433,
        // 0x7f000001) are not DNS names we are willing to resolve.
        if (host.all { it.isDigit() } || host.startsWith("0x")) return false
        // Require a dotted FQDN with sane labels; single-label names are
        // intranet-style and never a public campaign page.
        if (!host.contains('.')) return false
        val labels = host.split('.')
        if (labels.any { it.isEmpty() || it.length > 63 || it.startsWith('-') || it.endsWith('-') }) return false
        if (labels.any { label -> label.any { !(it.isLetterOrDigit() || it == '-') } }) return false
        // Final label must not be all-numeric (that is an IP encoding).
        if (labels.last().all { it.isDigit() }) return false
        return true
    }

    private fun parseIpv4Literal(host: String): InetAddress? {
        val parts = host.split('.')
        if (parts.size != 4) return null
        val bytes = ByteArray(4)
        for ((i, part) in parts.withIndex()) {
            if (part.isEmpty() || part.length > 3) return null
            if (part.length > 1 && part.startsWith("0")) return null // octal ambiguity
            val value = part.toIntOrNull() ?: return null
            if (value !in 0..255) return null
            bytes[i] = value.toByte()
        }
        return InetAddress.getByAddress(bytes)
    }

    private fun parseIpLiteral(host: String): InetAddress? {
        // Only called for ':'-containing hosts, i.e. IPv6 literals, so
        // getByName parses the literal and performs no DNS lookup.
        if (!host.all { it.isDigit() || it in 'a'..'f' || it == ':' || it == '.' || it == '%' }) return null
        if (host.contains('%')) return null // zone ids are link-local by definition
        return try {
            InetAddress.getByName(host)
        } catch (_: UnknownHostException) {
            null
        }
    }

    /**
     * True only for globally routable unicast addresses. Blocks loopback,
     * private, link-local, CGNAT, documentation, benchmarking, multicast,
     * reserved and unspecified ranges, including IPv4-mapped/compatible
     * IPv6 forms whose embedded IPv4 address is non-public.
     */
    fun isPublicAddress(address: InetAddress): Boolean {
        if (address.isAnyLocalAddress || address.isLoopbackAddress ||
            address.isLinkLocalAddress || address.isSiteLocalAddress ||
            address.isMulticastAddress
        ) {
            return false
        }
        val bytes = address.address
        return when (bytes.size) {
            4 -> isPublicIpv4(bytes)
            16 -> isPublicIpv6(bytes)
            else -> false
        }
    }

    private fun isPublicIpv4(b: ByteArray): Boolean {
        val a = b[0].toInt() and 0xFF
        val c = b[1].toInt() and 0xFF
        val d = b[2].toInt() and 0xFF
        return when {
            a == 0 -> false // 0.0.0.0/8 "this host"
            a == 10 -> false // private
            a == 100 && c in 64..127 -> false // 100.64.0.0/10 CGNAT
            a == 127 -> false // loopback
            a == 169 && c == 254 -> false // link-local (cloud metadata)
            a == 172 && c in 16..31 -> false // private
            a == 192 && c == 0 && d == 0 -> false // 192.0.0.0/24 protocol assignments
            a == 192 && c == 0 && d == 2 -> false // TEST-NET-1
            a == 192 && c == 88 && d == 99 -> false // 6to4 relay (deprecated)
            a == 192 && c == 168 -> false // private
            a == 198 && (c == 18 || c == 19) -> false // benchmarking
            a == 198 && c == 51 && d == 100 -> false // TEST-NET-2
            a == 203 && c == 0 && d == 113 -> false // TEST-NET-3
            a >= 224 -> false // multicast + reserved + broadcast
            else -> true
        }
    }

    private fun isPublicIpv6(b: ByteArray): Boolean {
        val first = b[0].toInt() and 0xFF
        val second = b[1].toInt() and 0xFF
        // ::/128 unspecified and ::1/128 loopback (also caught above).
        if (b.all { it.toInt() == 0 }) return false
        // IPv4-mapped ::ffff:a.b.c.d and IPv4-compatible ::a.b.c.d:
        // judge by the embedded IPv4 address.
        val headZero = (0 until 10).all { b[it].toInt() == 0 }
        if (headZero && ((b[10].toInt() and 0xFF) == 0xFF && (b[11].toInt() and 0xFF) == 0xFF ||
                (b[10].toInt() == 0 && b[11].toInt() == 0))
        ) {
            return isPublicIpv4(b.copyOfRange(12, 16))
        }
        // NAT64 well-known prefix 64:ff9b::/96 embeds an IPv4 address.
        if (first == 0x00 && second == 0x64 && (b[2].toInt() and 0xFF) == 0xFF && (b[3].toInt() and 0xFF) == 0x9B) {
            return isPublicIpv4(b.copyOfRange(12, 16))
        }
        return when {
            first == 0xFF -> false // multicast ff00::/8
            first == 0xFE && (second and 0xC0) == 0x80 -> false // link-local fe80::/10
            first == 0xFE && (second and 0xC0) == 0xC0 -> false // site-local fec0::/10 (deprecated)
            (first and 0xFE) == 0xFC -> false // unique-local fc00::/7
            first == 0x01 && second == 0x00 -> false // discard-only 100::/64 (first bytes 01 00)
            first == 0x20 && second == 0x01 && (b[2].toInt() and 0xFF) == 0x0D && (b[3].toInt() and 0xFF) == 0xB8 ->
                false // documentation 2001:db8::/32
            first == 0x20 && second == 0x01 && b[2].toInt() == 0 && b[3].toInt() == 0 ->
                false // Teredo 2001::/32 (embeds IPv4)
            first == 0x20 && second == 0x02 -> false // 6to4 2002::/16 (embeds IPv4)
            else -> true
        }
    }

    /**
     * OkHttp DNS that refuses any answer set containing a non-public
     * address. OkHttp connects to exactly the addresses returned here,
     * so a name cannot validate as public and then rebind to a private
     * address for the actual connection.
     */
    internal class ValidatingDns(private val delegate: Dns = Dns.SYSTEM) : Dns {
        override fun lookup(hostname: String): List<InetAddress> {
            if (!isPublicHostName(hostname)) {
                throw UnknownHostException("Blocked non-public host: $hostname")
            }
            val addresses = delegate.lookup(hostname)
            if (addresses.isEmpty() || addresses.any { !isPublicAddress(it) }) {
                throw UnknownHostException("Blocked non-public DNS answer for: $hostname")
            }
            return addresses
        }
    }
}
