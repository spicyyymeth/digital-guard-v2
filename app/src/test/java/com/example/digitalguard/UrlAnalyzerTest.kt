package com.example.digitalguard

import com.example.digitalguard.data.analyzer.UrlAnalyzer
import com.example.digitalguard.domain.model.RiskLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlAnalyzerTest {

    private val analyzer = UrlAnalyzer()

    @Test
    fun normalHttpsWebsites_areLowRiskAndValid() {
        val urls = listOf(
            "https://www.wikipedia.org/wiki/Phishing",
            "https://support.apple.com/en-us",
            "https://www.bbc.co.uk/news",
            "https://accounts.google.com"
        )
        urls.forEach { url ->
            val result = analyzer.analyze(url)
            assertEquals("Expected LOW_RISK for $url", RiskLevel.LOW_RISK, result.riskLevel)
            assertTrue("Expected valid for browsing: $url", result.isValidForBrowsing)
        }
    }

    @Test
    fun normalHttpWebsite_isMediumRiskAndNotClassifiedAsPhishing() {
        val result = analyzer.analyze("http://example.com")
        assertEquals(RiskLevel.MEDIUM_RISK, result.riskLevel)
        assertTrue(result.isValidForBrowsing)
        assertTrue(result.reasons.any { it.id == "non_https" })
    }

    @Test
    fun invalidAndEmptyUrls_areUnknownAndBlocked() {
        val invalidInputs = listOf("", "   ", "not a valid url", "https://", "https://localhost_bad")
        invalidInputs.forEach { input ->
            val result = analyzer.analyze(input)
            assertEquals("Expected UNKNOWN for '$input'", RiskLevel.UNKNOWN, result.riskLevel)
            assertFalse("Expected invalid for browsing: '$input'", result.isValidForBrowsing)
        }
    }

    @Test
    fun unsupportedSchemes_areBlocked() {
        val jsResult = analyzer.analyze("javascript:alert(1)")
        assertEquals(RiskLevel.HIGH_RISK, jsResult.riskLevel)
        assertFalse(jsResult.isValidForBrowsing)

        val ftpResult = analyzer.analyze("ftp://files.example.com/archive.zip")
        assertEquals(RiskLevel.UNKNOWN, ftpResult.riskLevel)
        assertFalse(ftpResult.isValidForBrowsing)
    }

    @Test
    fun ipAddressUrls_areHighRisk() {
        val ipv4 = analyzer.analyze("https://192.168.1.25/login")
        assertEquals(RiskLevel.HIGH_RISK, ipv4.riskLevel)
        assertTrue(ipv4.reasons.any { it.id == "ip_address_url" })

        val decimalIp = analyzer.analyze("https://2130706433/verify")
        assertEquals(RiskLevel.HIGH_RISK, decimalIp.riskLevel)
        assertTrue(decimalIp.reasons.any { it.id == "ip_address_url" })
    }

    @Test
    fun misleadingCharactersAndPunycode_areHighRisk() {
        val atTrick = analyzer.analyze("https://paypal.com@evil-site.example/login")
        assertEquals(RiskLevel.HIGH_RISK, atTrick.riskLevel)
        assertTrue(atTrick.reasons.any { it.id == "at_symbol_userinfo" })

        val punycode = analyzer.analyze("https://xn--pple-43d.com/support")
        assertEquals(RiskLevel.HIGH_RISK, punycode.riskLevel)
        assertTrue(punycode.reasons.any { it.id == "punycode_homograph" })

        // Cyrillic 'а' (\u0430) instead of Latin 'a'
        val homograph = analyzer.analyze("https://\u0430pple.com/signin")
        assertEquals(RiskLevel.HIGH_RISK, homograph.riskLevel)
        assertTrue(homograph.reasons.any { it.id == "punycode_homograph" })
    }

    @Test
    fun suspiciousBrandSpoofingAndShorteners_areFlagged() {
        val subdomainSpoof = analyzer.analyze("https://paypal.com.verify-account.xyz/signin")
        assertEquals(RiskLevel.HIGH_RISK, subdomainSpoof.riskLevel)

        val hyphenBrand = analyzer.analyze("https://amazon-refund-support.com/claim")
        assertEquals(RiskLevel.HIGH_RISK, hyphenBrand.riskLevel)

        val typosquat = analyzer.analyze("https://paypa1-account.com")
        assertEquals(RiskLevel.HIGH_RISK, typosquat.riskLevel)

        val shortener = analyzer.analyze("https://bit.ly/3example")
        assertEquals(RiskLevel.MEDIUM_RISK, shortener.riskLevel)
        assertTrue(shortener.reasons.any { it.id == "url_shortener" })

        val redirectParam = analyzer.analyze("https://example.org/redirect?next=https://other.org")
        assertEquals(RiskLevel.MEDIUM_RISK, redirectParam.riskLevel)
        assertTrue(redirectParam.reasons.any { it.id == "nested_redirect_param" })
    }

    @Test
    fun fuzzyTyposquatting_catchesNearMissDomainsWithoutFalsePositives() {
        val nearMisses = listOf(
            "https://gogle.com/login",
            "https://amazn.com/orders",
            "https://microsft.com/auth",
            "https://payapl.com/signin"
        )
        nearMisses.forEach { url ->
            val result = analyzer.analyze(url)
            assertEquals("Expected HIGH_RISK for $url", RiskLevel.HIGH_RISK, result.riskLevel)
        }

        // Common legitimate 5-letter English word near 'apple' should not be falsely flagged
        val legit = analyzer.analyze("https://apply.com")
        assertEquals(RiskLevel.LOW_RISK, legit.riskLevel)
    }
}
