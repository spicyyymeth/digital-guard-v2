package com.example.digitalguard.data.remote

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import java.net.IDN
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

sealed interface AdGuardDnsLookupResult {
    data object Disabled : AdGuardDnsLookupResult
    data object Offline : AdGuardDnsLookupResult
    data class Allowed(val resolvedIps: List<String>) : AdGuardDnsLookupResult
    data class Blocked(val reason: String) : AdGuardDnsLookupResult
    data class Error(val message: String) : AdGuardDnsLookupResult
}

/**
 * Built-in AdGuard Family Protection DNS-over-HTTPS (DoH) client.
 * Queries https://family.adguard-dns.com/dns-query using RFC 8484 DNS wireformat
 * to detect ad, tracker, phishing, malware, and adult domains.
 */
class AdGuardDnsClient(
    private val dohUrl: String = ADGUARD_FAMILY_DOH_URL,
    private val okHttpClient: OkHttpClient = createDefaultClient(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val isNetworkAvailable: () -> Boolean,
    private val cacheTtlMillis: Long = DEFAULT_CACHE_TTL_MS
) {

    private data class CachedVerdict(
        val result: AdGuardDnsLookupResult,
        val expiresAtMillis: Long
    )

    private val cache = ConcurrentHashMap<String, CachedVerdict>()

    fun clearCache() {
        cache.clear()
    }

    suspend fun checkHost(
        host: String,
        enabled: Boolean = true
    ): AdGuardDnsLookupResult {
        if (!enabled) return AdGuardDnsLookupResult.Disabled
        val normalizedHost = normalizeHost(host) ?: return AdGuardDnsLookupResult.Error("Invalid or IP host")
        if (!isNetworkAvailable()) return AdGuardDnsLookupResult.Offline

        getCached(normalizedHost)?.let { return it }

        return withContext(ioDispatcher) {
            val result = queryDoHSync(normalizedHost)
            if (result is AdGuardDnsLookupResult.Allowed || result is AdGuardDnsLookupResult.Blocked) {
                cache[normalizedHost] = CachedVerdict(
                    result = result,
                    expiresAtMillis = System.currentTimeMillis() + cacheTtlMillis
                )
            }
            result
        }
    }

    /**
     * Synchronous lookup intended strictly for WebView's background shouldInterceptRequest thread.
     * Returns true only when AdGuard Family DNS explicitly blocks the host (e.g. 0.0.0.0 / :: / REFUSED).
     */
    fun isSubresourceHostBlockedSync(host: String, enabled: Boolean = true): Boolean {
        if (!enabled) return false
        val normalizedHost = normalizeHost(host) ?: return false
        if (!isNetworkAvailable()) return false

        val cached = getCached(normalizedHost)
        if (cached != null) {
            return cached is AdGuardDnsLookupResult.Blocked
        }

        val result = queryDoHSync(normalizedHost)
        if (result is AdGuardDnsLookupResult.Allowed || result is AdGuardDnsLookupResult.Blocked) {
            cache[normalizedHost] = CachedVerdict(
                result = result,
                expiresAtMillis = System.currentTimeMillis() + cacheTtlMillis
            )
        }
        return result is AdGuardDnsLookupResult.Blocked
    }

    private fun getCached(normalizedHost: String): AdGuardDnsLookupResult? {
        val entry = cache[normalizedHost] ?: return null
        if (System.currentTimeMillis() > entry.expiresAtMillis) {
            cache.remove(normalizedHost)
            return null
        }
        return entry.result
    }

    private fun queryDoHSync(asciiHost: String): AdGuardDnsLookupResult {
        return try {
            val queryBytes = buildDnsQueryPacket(asciiHost, recordType = TYPE_A)
            val request = Request.Builder()
                .url(dohUrl)
                .header("Accept", DNS_MESSAGE_MIME)
                .post(queryBytes.toRequestBody(DNS_MESSAGE_MIME.toMediaType()))
                .build()

            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return AdGuardDnsLookupResult.Error("AdGuard DoH returned HTTP ${response.code}")
                }
                val bodyBytes = response.body?.bytes()
                    ?: return AdGuardDnsLookupResult.Error("Empty AdGuard DoH response")
                parseDnsResponsePacket(bodyBytes)
            }
        } catch (e: Exception) {
            AdGuardDnsLookupResult.Error(e.message ?: "AdGuard DNS lookup failed")
        }
    }

    private fun normalizeHost(rawHost: String): String? {
        val trimmed = rawHost.trim().lowercase(Locale.US).trimEnd('.')
        if (trimmed.isEmpty() || trimmed == "localhost") return null
        if (trimmed.startsWith("[") || IPV4_REGEX.matches(trimmed)) return null
        return try {
            val ascii = IDN.toASCII(trimmed, IDN.ALLOW_UNASSIGNED).lowercase(Locale.US)
            if (ascii.contains('.')) ascii else null
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        const val ADGUARD_FAMILY_DOH_URL = "https://family.adguard-dns.com/dns-query"
        const val ADGUARD_FAMILY_DOT_HOST = "family.adguard-dns.com"
        const val ADGUARD_FAMILY_DOQ_URL = "quic://family.adguard-dns.com"
        val ADGUARD_FAMILY_IPV4 = listOf("94.140.14.15", "94.140.15.16")
        val ADGUARD_FAMILY_IPV6 = listOf("2a10:50c0::bad1:ff", "2a10:50c0::bad2:ff")

        private const val DNS_MESSAGE_MIME = "application/dns-message"
        private const val TYPE_A = 1
        private const val TYPE_AAAA = 28
        private const val DEFAULT_CACHE_TTL_MS = 10 * 60 * 1000L
        private val IPV4_REGEX = Regex("^\\d{1,3}(\\.\\d{1,3}){3}$")

        fun createDefaultClient(): OkHttpClient {
            return OkHttpClient.Builder()
                .connectTimeout(1500, TimeUnit.MILLISECONDS)
                .readTimeout(2000, TimeUnit.MILLISECONDS)
                .writeTimeout(1500, TimeUnit.MILLISECONDS)
                .build()
        }

        internal fun buildDnsQueryPacket(asciiHost: String, recordType: Int = TYPE_A): ByteArray {
            val out = ByteArrayOutputStream(64)
            // DNS Header (12 bytes): ID=0, Flags=0x0100 (RD=1), QDCOUNT=1
            out.write(0x00)
            out.write(0x00)
            out.write(0x01)
            out.write(0x00)
            out.write(0x00)
            out.write(0x01)
            out.write(0x00)
            out.write(0x00)
            out.write(0x00)
            out.write(0x00)
            out.write(0x00)
            out.write(0x00)

            // QNAME labels
            for (label in asciiHost.split('.')) {
                val bytes = label.toByteArray(Charsets.US_ASCII)
                val len = bytes.size.coerceAtMost(63)
                out.write(len)
                out.write(bytes, 0, len)
            }
            out.write(0x00) // root terminator

            // QTYPE
            out.write((recordType ushr 8) and 0xFF)
            out.write(recordType and 0xFF)
            // QCLASS = IN (1)
            out.write(0x00)
            out.write(0x01)

            return out.toByteArray()
        }

        internal fun parseDnsResponsePacket(packet: ByteArray): AdGuardDnsLookupResult {
            if (packet.size < 12) {
                return AdGuardDnsLookupResult.Error("Malformed DNS packet")
            }

            val flags = ((packet[2].toInt() and 0xFF) shl 8) or (packet[3].toInt() and 0xFF)
            val rcode = flags and 0x0F
            if (rcode == 5) {
                return AdGuardDnsLookupResult.Blocked("Blocked by AdGuard Family DNS (REFUSED)")
            }

            val qdCount = ((packet[4].toInt() and 0xFF) shl 8) or (packet[5].toInt() and 0xFF)
            val anCount = ((packet[6].toInt() and 0xFF) shl 8) or (packet[7].toInt() and 0xFF)

            var offset = 12
            // Skip Question section
            for (q in 0 until qdCount) {
                offset = skipDnsName(packet, offset)
                if (offset < 0 || offset + 4 > packet.size) {
                    return AdGuardDnsLookupResult.Error("Malformed DNS question section")
                }
                offset += 4 // QTYPE + QCLASS
            }

            val resolvedIps = mutableListOf<String>()
            // Parse Answer section
            for (a in 0 until anCount) {
                offset = skipDnsName(packet, offset)
                if (offset < 0 || offset + 10 > packet.size) break

                val rrType = ((packet[offset].toInt() and 0xFF) shl 8) or (packet[offset + 1].toInt() and 0xFF)
                val rdLength = ((packet[offset + 8].toInt() and 0xFF) shl 8) or (packet[offset + 9].toInt() and 0xFF)
                offset += 10

                if (offset + rdLength > packet.size) break

                if (rrType == TYPE_A && rdLength == 4) {
                    val b0 = packet[offset].toInt() and 0xFF
                    val b1 = packet[offset + 1].toInt() and 0xFF
                    val b2 = packet[offset + 2].toInt() and 0xFF
                    val b3 = packet[offset + 3].toInt() and 0xFF
                    val ip = "$b0.$b1.$b2.$b3"
                    if (ip == "0.0.0.0" || ip == "127.0.0.1") {
                        return AdGuardDnsLookupResult.Blocked(
                            "Blocked by AdGuard Family DNS (ads, tracker, malware, or restricted domain)."
                        )
                    }
                    resolvedIps.add(ip)
                } else if (rrType == TYPE_AAAA && rdLength == 16) {
                    val isUnspecified = (0 until 16).all { packet[offset + it].toInt() == 0 }
                    if (isUnspecified) {
                        return AdGuardDnsLookupResult.Blocked(
                            "Blocked by AdGuard Family DNS (IPv6 sinkhole ::)."
                        )
                    }
                }
                offset += rdLength
            }

            return AdGuardDnsLookupResult.Allowed(resolvedIps)
        }

        private fun skipDnsName(packet: ByteArray, startOffset: Int): Int {
            var pos = startOffset
            var steps = 0
            while (pos < packet.size && steps < 128) {
                steps++
                val len = packet[pos].toInt() and 0xFF
                if (len == 0) {
                    return pos + 1
                }
                if ((len and 0xC0) == 0xC0) {
                    // Pointer compression (2 bytes total)
                    return if (pos + 2 <= packet.size) pos + 2 else -1
                }
                pos += 1 + len
            }
            return -1
        }
    }
}
