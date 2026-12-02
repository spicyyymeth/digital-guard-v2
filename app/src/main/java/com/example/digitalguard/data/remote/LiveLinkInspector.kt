package com.example.digitalguard.data.remote

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.security.cert.CertificateException
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLHandshakeException
import javax.net.ssl.SSLPeerUnverifiedException

sealed interface LiveLinkInspectionResult {
    data object Offline : LiveLinkInspectionResult
    data class Inspected(
        val finalUrl: String,
        val redirectChain: List<String>,
        val tlsVerified: Boolean,
        val httpStatusCode: Int
    ) : LiveLinkInspectionResult

    data class SslCertificateError(
        val url: String,
        val detail: String
    ) : LiveLinkInspectionResult

    data class UnsafeRedirect(
        val targetUrl: String,
        val detail: String
    ) : LiveLinkInspectionResult

    data class TooManyRedirects(
        val redirectChain: List<String>
    ) : LiveLinkInspectionResult

    data class Unreachable(val detail: String) : LiveLinkInspectionResult
    data class TimedOut(val detail: String) : LiveLinkInspectionResult
}

/**
 * API-free pre-load link inspector using OkHttp HEAD requests.
 * Unmasks URL shortener/server redirects and validates HTTPS TLS certificates
 * before WebView loads any page content or runs JavaScript.
 */
class LiveLinkInspector(
    private val okHttpClient: OkHttpClient = createDefaultClient(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val isNetworkAvailable: () -> Boolean
) {

    suspend fun inspect(
        initialUrl: String,
        shouldBlockRedirectTarget: (String) -> Boolean = { false }
    ): LiveLinkInspectionResult {
        if (!isNetworkAvailable()) {
            return LiveLinkInspectionResult.Offline
        }

        return withContext(ioDispatcher) {
            val visited = linkedSetOf<String>()
            val redirectChain = mutableListOf<String>()
            var currentUrl = initialUrl
            var tlsVerified = false

            for (hop in 0..MAX_REDIRECT_HOPS) {
                visited.add(currentUrl)
                val parsed = currentUrl.toHttpUrlOrNull()
                    ?: return@withContext LiveLinkInspectionResult.UnsafeRedirect(
                        targetUrl = currentUrl,
                        detail = "Redirect resolved to an invalid web address."
                    )

                val result = executeLightweightProbe(currentUrl)
                when (result) {
                    is ProbeOutcome.Failure -> return@withContext result.error
                    is ProbeOutcome.Success -> {
                        if (parsed.isHttps) {
                            tlsVerified = result.hasTlsHandshake
                        }

                        if (result.statusCode in REDIRECT_CODES && !result.locationHeader.isNullOrBlank()) {
                            val nextHttpUrl = parsed.resolve(result.locationHeader)
                            if (nextHttpUrl == null) {
                                val rawLoc = result.locationHeader.trim()
                                return@withContext LiveLinkInspectionResult.UnsafeRedirect(
                                    targetUrl = rawLoc,
                                    detail = "Blocked redirect to non-web address ($rawLoc)."
                                )
                            }
                            val nextUrl = nextHttpUrl.toString()
                            redirectChain.add(nextUrl)
                            if (shouldBlockRedirectTarget(nextUrl)) {
                                return@withContext LiveLinkInspectionResult.UnsafeRedirect(
                                    targetUrl = nextUrl,
                                    detail = "Link redirects to a suspicious destination ($nextUrl)."
                                )
                            }
                            if (nextUrl in visited || hop == MAX_REDIRECT_HOPS) {
                                return@withContext LiveLinkInspectionResult.TooManyRedirects(redirectChain)
                            }
                            currentUrl = nextUrl
                            continue
                        }

                        return@withContext LiveLinkInspectionResult.Inspected(
                            finalUrl = currentUrl,
                            redirectChain = redirectChain,
                            tlsVerified = tlsVerified,
                            httpStatusCode = result.statusCode
                        )
                    }
                }
            }

            LiveLinkInspectionResult.TooManyRedirects(redirectChain)
        }
    }

    private sealed interface ProbeOutcome {
        data class Success(
            val statusCode: Int,
            val locationHeader: String?,
            val hasTlsHandshake: Boolean
        ) : ProbeOutcome

        data class Failure(val error: LiveLinkInspectionResult) : ProbeOutcome
    }

    private fun executeLightweightProbe(url: String): ProbeOutcome {
        val headAttempt = runRequest(
            Request.Builder()
                .url(url)
                .head()
                .header("User-Agent", "DigitalGuardShield/1.0")
                .build()
        )
        if (headAttempt is ProbeOutcome.Success &&
            (headAttempt.statusCode == 405 || headAttempt.statusCode == 501)
        ) {
            return runRequest(
                Request.Builder()
                    .url(url)
                    .get()
                    .header("Range", "bytes=0-0")
                    .header("User-Agent", "DigitalGuardShield/1.0")
                    .build()
            )
        }
        return headAttempt
    }

    private fun runRequest(request: Request): ProbeOutcome {
        val urlString = request.url.toString()
        return try {
            okHttpClient.newCall(request).execute().use { response: Response ->
                ProbeOutcome.Success(
                    statusCode = response.code,
                    locationHeader = response.header("Location"),
                    hasTlsHandshake = response.handshake != null
                )
            }
        } catch (e: SSLPeerUnverifiedException) {
            ProbeOutcome.Failure(
                LiveLinkInspectionResult.SslCertificateError(
                    url = urlString,
                    detail = e.message ?: "Website certificate does not match domain name."
                )
            )
        } catch (e: SSLHandshakeException) {
            ProbeOutcome.Failure(
                LiveLinkInspectionResult.SslCertificateError(
                    url = urlString,
                    detail = e.message ?: "HTTPS security handshake failed."
                )
            )
        } catch (e: CertificateException) {
            ProbeOutcome.Failure(
                LiveLinkInspectionResult.SslCertificateError(
                    url = urlString,
                    detail = e.message ?: "Website security certificate is invalid or untrusted."
                )
            )
        } catch (_: UnknownHostException) {
            ProbeOutcome.Failure(
                LiveLinkInspectionResult.Unreachable(
                    "This website domain could not be found (DNS lookup failed)."
                )
            )
        } catch (_: SocketTimeoutException) {
            ProbeOutcome.Failure(
                LiveLinkInspectionResult.TimedOut(
                    "This website took too long to respond."
                )
            )
        } catch (e: IOException) {
            ProbeOutcome.Failure(
                LiveLinkInspectionResult.Unreachable(
                    e.message ?: "Could not connect to this website."
                )
            )
        }
    }

    companion object {
        private const val MAX_REDIRECT_HOPS = 5
        private val REDIRECT_CODES = setOf(301, 302, 303, 307, 308)

        fun createDefaultClient(): OkHttpClient {
            return OkHttpClient.Builder()
                .followRedirects(false)
                .followSslRedirects(false)
                .connectTimeout(2500, TimeUnit.MILLISECONDS)
                .readTimeout(3000, TimeUnit.MILLISECONDS)
                .writeTimeout(2500, TimeUnit.MILLISECONDS)
                .build()
        }
    }
}
