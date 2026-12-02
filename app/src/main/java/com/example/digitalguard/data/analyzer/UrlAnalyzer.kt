package com.example.digitalguard.data.analyzer

import com.example.digitalguard.domain.model.ReasonSeverity
import com.example.digitalguard.domain.model.RiskLevel
import com.example.digitalguard.domain.model.RiskReason
import com.example.digitalguard.domain.model.RiskResult
import com.example.digitalguard.domain.model.ScanSource
import java.net.IDN
import java.net.URI
import java.util.Locale

class UrlAnalyzer {

    fun analyze(
        rawInput: String,
        source: ScanSource = ScanSource.MANUAL,
        nowMillis: Long = System.currentTimeMillis()
    ): RiskResult {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) {
            return invalidResult(
                rawInput = rawInput,
                normalizedUrl = "",
                host = "",
                scheme = "",
                riskLevel = RiskLevel.UNKNOWN,
                reason = RiskReason(
                    id = "empty_url",
                    title = "No website link entered",
                    description = "Please type or paste a web address (for example, https://example.com) before scanning.",
                    severity = ReasonSeverity.CAUTION
                ),
                recommendedAction = "Enter a valid website link starting with https:// or http://.",
                simpleExplanation = "No link was provided to check.",
                nowMillis = nowMillis,
                source = source
            )
        }

        if (trimmed.any { it.isWhitespace() || it.isISOControl() }) {
            return invalidResult(
                rawInput = rawInput,
                normalizedUrl = trimmed,
                host = "",
                scheme = "",
                riskLevel = RiskLevel.UNKNOWN,
                reason = RiskReason(
                    id = "whitespace_or_control",
                    title = "Invalid spaces or hidden characters in link",
                    description = "Web addresses cannot contain spaces or hidden control characters.",
                    severity = ReasonSeverity.CAUTION
                ),
                recommendedAction = "Check the link for accidental spaces or do not open it.",
                simpleExplanation = "This does not look like a valid website link because it contains spaces or hidden characters.",
                nowMillis = nowMillis,
                source = source
            )
        }

        val explicitSchemeMatch = SCHEME_PREFIX_REGEX.find(trimmed)
        val rawScheme = explicitSchemeMatch?.groupValues?.get(1)?.lowercase(Locale.US)

        if (rawScheme != null && rawScheme != "http" && rawScheme != "https") {
            val isDangerousScriptScheme = rawScheme in DANGEROUS_SCHEMES
            return invalidResult(
                rawInput = rawInput,
                normalizedUrl = trimmed,
                host = "",
                scheme = rawScheme,
                riskLevel = if (isDangerousScriptScheme) RiskLevel.HIGH_RISK else RiskLevel.UNKNOWN,
                reason = RiskReason(
                    id = "unsupported_scheme",
                    title = "Unsupported link type ($rawScheme:)",
                    description = if (isDangerousScriptScheme) {
                        "This link tries to run special commands ($rawScheme:) instead of opening a normal web page. Digital Guard blocks these for your safety."
                    } else {
                        "Digital Guard only opens standard web links starting with http:// or https://."
                    },
                    severity = if (isDangerousScriptScheme) ReasonSeverity.DANGER else ReasonSeverity.CAUTION
                ),
                recommendedAction = "Go back to safety. Only open normal website links starting with https:// or http://.",
                simpleExplanation = "This link uses '$rawScheme:', which is not a standard website address.",
                nowMillis = nowMillis,
                source = source
            )
        }

        val addedHttps = rawScheme == null
        val candidateUrl = if (addedHttps) "https://$trimmed" else trimmed

        val parsedUri = try {
            URI(candidateUrl)
        } catch (e: Exception) {
            return invalidResult(
                rawInput = rawInput,
                normalizedUrl = candidateUrl,
                host = "",
                scheme = rawScheme ?: "https",
                riskLevel = RiskLevel.UNKNOWN,
                reason = RiskReason(
                    id = "malformed_uri",
                    title = "Invalid website address",
                    description = "This text could not be read as a valid website link.",
                    severity = ReasonSeverity.CAUTION
                ),
                recommendedAction = "Do not open this link unless you double-check the address.",
                simpleExplanation = "This link is formatted incorrectly and cannot be checked safely.",
                nowMillis = nowMillis,
                source = source
            )
        }

        val scheme = (parsedUri.scheme ?: "").lowercase(Locale.US)
        if (scheme != "http" && scheme != "https") {
            return invalidResult(
                rawInput = rawInput,
                normalizedUrl = candidateUrl,
                host = "",
                scheme = scheme,
                riskLevel = RiskLevel.UNKNOWN,
                reason = RiskReason(
                    id = "unsupported_scheme",
                    title = "Unsupported website type",
                    description = "Only http:// and https:// website links are supported.",
                    severity = ReasonSeverity.CAUTION
                ),
                recommendedAction = "Only open standard http:// or https:// links.",
                simpleExplanation = "This link is not a standard website address.",
                nowMillis = nowMillis,
                source = source
            )
        }

        val rawAuthority = extractAuthority(candidateUrl)
        val rawHost = parsedUri.host ?: extractHostFromAuthority(rawAuthority)
        if (rawHost.isNullOrBlank()) {
            return invalidResult(
                rawInput = rawInput,
                normalizedUrl = candidateUrl,
                host = "",
                scheme = scheme,
                riskLevel = RiskLevel.UNKNOWN,
                reason = RiskReason(
                    id = "missing_host",
                    title = "Missing website name",
                    description = "This link does not contain a valid website domain name.",
                    severity = ReasonSeverity.CAUTION
                ),
                recommendedAction = "Check the address and try again.",
                simpleExplanation = "This link has no website name to inspect.",
                nowMillis = nowMillis,
                source = source
            )
        }

        val hostLower = rawHost.lowercase(Locale.US).trimEnd('.')
        val reasons = mutableListOf<RiskReason>()

        if (addedHttps) {
            reasons.add(
                RiskReason(
                    id = "assumed_https",
                    title = "Checked using HTTPS",
                    description = "You typed a web address without http:// or https://, so Digital Guard checked it with https://.",
                    severity = ReasonSeverity.INFO
                )
            )
        }

        // 1. Check userinfo / '@' trick in authority
        if (parsedUri.rawUserInfo != null || rawAuthority.contains('@')) {
            reasons.add(
                RiskReason(
                    id = "at_symbol_userinfo",
                    title = "Deceptive '@' sign in web address",
                    description = "This link contains an '@' symbol before the website name. Scammers use this trick to make a fake site look like a trusted company.",
                    severity = ReasonSeverity.DANGER
                )
            )
        }

        // 2. Check backslashes or suspicious encoding in authority
        if (rawAuthority.contains('\\') || rawAuthority.contains('%')) {
            reasons.add(
                RiskReason(
                    id = "suspicious_authority_chars",
                    title = "Unusual characters in website name",
                    description = "The website name contains encoded or backslash characters that are commonly used to disguise where a link really goes.",
                    severity = ReasonSeverity.DANGER
                )
            )
        }

        // 3. Check IP-address-based URL (IPv4, IPv6, or obfuscated numeric/hex IP)
        val isIpAddress = isIpAddressHost(hostLower)
        if (isIpAddress) {
            reasons.add(
                RiskReason(
                    id = "ip_address_url",
                    title = "Uses raw IP numbers instead of a website name",
                    description = "Legitimate banks and services almost always use a real website name (like example.com) rather than raw numbers like $hostLower.",
                    severity = ReasonSeverity.DANGER
                )
            )
        }

        // 4. Check Punycode / IDN homograph characters
        val asciiHost = try {
            IDN.toASCII(hostLower, IDN.ALLOW_UNASSIGNED).lowercase(Locale.US)
        } catch (_: Exception) {
            hostLower
        }
        val hasNonAsciiHost = hostLower.any { it.code > 127 }
        val hasPunycodeLabel = asciiHost.split('.').any { it.startsWith("xn--") }
        if (hasNonAsciiHost || hasPunycodeLabel) {
            reasons.add(
                RiskReason(
                    id = "punycode_homograph",
                    title = "Lookalike special characters in website name",
                    description = "This address uses special international encoding (Punycode) or non-standard letters that can imitate familiar brands.",
                    severity = ReasonSeverity.DANGER
                )
            )
        }

        // 5. Validate domain syntax (if not IP address)
        val isValidDomain = isIpAddress || isValidHostname(asciiHost)
        if (!isValidDomain) {
            return invalidResult(
                rawInput = rawInput,
                normalizedUrl = candidateUrl,
                host = hostLower,
                scheme = scheme,
                riskLevel = RiskLevel.UNKNOWN,
                reason = RiskReason(
                    id = "invalid_hostname",
                    title = "Invalid website domain name",
                    description = "The website name '$hostLower' does not follow valid internet naming rules.",
                    severity = ReasonSeverity.CAUTION
                ),
                recommendedAction = "Do not open this link. Verify the website name carefully.",
                simpleExplanation = "The website name '$hostLower' is not a valid domain.",
                nowMillis = nowMillis,
                source = source
            )
        }

        // 6. Check non-HTTPS (HTTP) — clearly explain without calling every HTTP site phishing
        if (scheme == "http") {
            reasons.add(
                RiskReason(
                    id = "non_https",
                    title = "Unencrypted connection (HTTP)",
                    description = "This link uses http:// instead of https://. Anything you type on an HTTP site is not encrypted, though this alone does not prove it is a scam.",
                    severity = ReasonSeverity.CAUTION
                )
            )
        }

        // 7. Check non-standard port
        val port = parsedUri.port
        if (port != -1 && ((scheme == "http" && port != 80) || (scheme == "https" && port != 443))) {
            reasons.add(
                RiskReason(
                    id = "unusual_port",
                    title = "Unusual network port (:$port)",
                    description = "Normal websites do not usually ask you to connect through custom port number $port.",
                    severity = ReasonSeverity.CAUTION
                )
            )
        }

        if (!isIpAddress) {
            val labels = asciiHost.split('.').filter { it.isNotEmpty() }
            val baseDomain = extractRegistrableDomain(labels)
            val subdomainLabels = extractSubdomainLabels(labels, baseDomain)

            // 8. URL Shortening service
            if (asciiHost in SHORTENER_DOMAINS || baseDomain in SHORTENER_DOMAINS) {
                reasons.add(
                    RiskReason(
                        id = "url_shortener",
                        title = "Shortened link hides real destination",
                        description = "Links from shortening services like $baseDomain hide the actual website you will visit until you open them.",
                        severity = ReasonSeverity.CAUTION
                    )
                )
            }

            // 9. Excessive subdomains (ignoring leading www)
            val meaningfulSubdomains = subdomainLabels.filter { it != "www" }
            if (meaningfulSubdomains.size >= 2) {
                reasons.add(
                    RiskReason(
                        id = "excessive_subdomains",
                        title = "Too many nested website prefixes",
                        description = "This address has ${meaningfulSubdomains.size} extra prefixes before '$baseDomain', a pattern sometimes used to make fake pages look official.",
                        severity = ReasonSeverity.CAUTION
                    )
                )
            }

            // 10. Misleading domain structures / brand spoofing / typosquatting
            checkBrandSpoofing(
                baseDomain = baseDomain,
                subdomainLabels = subdomainLabels,
                reasons = reasons
            )

            // 11. Suspicious TLDs + deceptive keywords
            val tld = labels.lastOrNull().orEmpty()
            val fullPathAndQuery = buildString {
                append(parsedUri.rawPath.orEmpty())
                if (!parsedUri.rawQuery.isNullOrBlank()) {
                    append('?')
                    append(parsedUri.rawQuery)
                }
            }.lowercase(Locale.US)

            val matchedUrgentKeywords = URGENT_PHISHING_KEYWORDS.filter { keyword ->
                asciiHost.contains(keyword) || fullPathAndQuery.contains(keyword)
            }

            if (tld in HIGH_ABUSE_TLDS && matchedUrgentKeywords.isNotEmpty()) {
                reasons.add(
                    RiskReason(
                        id = "suspicious_tld_and_keywords",
                        title = "High-risk domain ending (.$tld) with urgent account words",
                        description = "This site uses a '.$tld' ending often abused by scammers along with words like '${matchedUrgentKeywords.first()}'.",
                        severity = ReasonSeverity.DANGER
                    )
                )
            } else if (tld in HIGH_ABUSE_TLDS) {
                reasons.add(
                    RiskReason(
                        id = "uncommon_tld",
                        title = "Uncommon domain ending (.$tld)",
                        description = "The '.$tld' domain ending is frequently used for temporary or suspicious websites. Check carefully who sent this link.",
                        severity = ReasonSeverity.CAUTION
                    )
                )
            }

            if (matchedUrgentKeywords.size >= 2 && tld !in HIGH_ABUSE_TLDS && !isTrustedBrandBase(baseDomain)) {
                reasons.add(
                    RiskReason(
                        id = "suspicious_phishing_keywords",
                        title = "Urgent login or verification wording in link",
                        description = "The web address includes multiple pressure words (${matchedUrgentKeywords.take(3).joinToString(", ")}) often seen in account-stealing links.",
                        severity = ReasonSeverity.CAUTION
                    )
                )
            }
        }

        // 12. Unusual URL structure (excessive length, percent-encoding abuse, embedded redirect URL, dangerous download)
        val rawPath = parsedUri.rawPath.orEmpty().lowercase(Locale.US)
        val rawQuery = parsedUri.rawQuery.orEmpty().lowercase(Locale.US)
        val fullPathQuery = "$rawPath?$rawQuery"

        if (candidateUrl.length > 150 || asciiHost.length > 60) {
            reasons.add(
                RiskReason(
                    id = "unusually_long_url",
                    title = "Unusually long web address (${candidateUrl.length} characters)",
                    description = "Very long addresses can be used to hide the true website name on smaller phone screens.",
                    severity = ReasonSeverity.CAUTION
                )
            )
        }

        val percentMatches = PERCENT_ENCODING_REGEX.findAll(candidateUrl).count()
        if (percentMatches >= 8) {
            reasons.add(
                RiskReason(
                    id = "heavy_encoding",
                    title = "Heavily encoded web address",
                    description = "This link contains many hidden '%' character codes, making it harder to read where it leads.",
                    severity = ReasonSeverity.CAUTION
                )
            )
        }

        if (rawQuery.contains("http://") || rawQuery.contains("https://") ||
            rawQuery.contains("http%3a") || rawQuery.contains("https%3a")
        ) {
            reasons.add(
                RiskReason(
                    id = "nested_redirect_param",
                    title = "Link contains another hidden link inside it",
                    description = "This address may forward you to a different website after opening.",
                    severity = ReasonSeverity.CAUTION
                )
            )
        }

        if (DANGEROUS_FILE_EXTENSIONS.any { rawPath.endsWith(it) }) {
            reasons.add(
                RiskReason(
                    id = "executable_download",
                    title = "Points directly to a downloadable app or file",
                    description = "Opening this link may try to download an installer or program file. Only download files from official app stores.",
                    severity = ReasonSeverity.DANGER
                )
            )
        }

        if (fullPathQuery.contains("@") && !rawQuery.contains("email=")) {
            reasons.add(
                RiskReason(
                    id = "path_at_symbol",
                    title = "Contains '@' symbol inside link path",
                    description = "Unexpected '@' symbols in a link can be used to confuse readers.",
                    severity = ReasonSeverity.CAUTION
                )
            )
        }

        // Determine final RiskLevel from explainable rules
        val hasDanger = reasons.any {
            it.severity == ReasonSeverity.DANGER || it.severity == ReasonSeverity.CONFIRMED_THREAT
        }
        val hasCaution = reasons.any { it.severity == ReasonSeverity.CAUTION }

        val riskLevel = when {
            hasDanger -> RiskLevel.HIGH_RISK
            hasCaution -> RiskLevel.MEDIUM_RISK
            else -> RiskLevel.LOW_RISK
        }

        if (reasons.none { it.severity != ReasonSeverity.INFO }) {
            reasons.add(
                RiskReason(
                    id = "local_checks_passed",
                    title = "No obvious phishing patterns found",
                    description = "The website name and structure look standard. Remember: local checks cannot prove a site is completely trustworthy, so never share passwords or bank PINs unless you are sure.",
                    severity = ReasonSeverity.INFO
                )
            )
        }

        val simpleExplanation = when (riskLevel) {
            RiskLevel.HIGH_RISK -> "This link shows strong warning signs commonly used in scam or fake websites. Do not enter personal details or passwords."
            RiskLevel.MEDIUM_RISK -> "This link has some unusual or unencrypted features. Check who sent it before opening."
            RiskLevel.LOW_RISK -> "No obvious suspicious patterns were found in this link, though you should always stay cautious with personal information."
            RiskLevel.UNKNOWN -> "Digital Guard could not verify this link."
        }

        val recommendedAction = when (riskLevel) {
            RiskLevel.HIGH_RISK -> "Go back to safety. Do not open this website or share passwords, bank details, or one-time codes."
            RiskLevel.MEDIUM_RISK -> "Verify the sender first. Only continue if you trust where this link came from."
            RiskLevel.LOW_RISK -> "You may open this website, and still verify the page before entering sensitive information."
            RiskLevel.UNKNOWN -> "Do not open this link until you verify it."
        }

        return RiskResult(
            rawInput = rawInput,
            normalizedUrl = candidateUrl,
            host = asciiHost,
            scheme = scheme,
            riskLevel = riskLevel,
            reasons = reasons,
            recommendedAction = recommendedAction,
            simpleExplanation = simpleExplanation,
            isValidForBrowsing = true,
            scannedAtMillis = nowMillis,
            source = source
        )
    }

    private fun checkBrandSpoofing(
        baseDomain: String,
        subdomainLabels: List<String>,
        reasons: MutableList<RiskReason>
    ) {
        val baseWithoutTld = baseDomain.substringBefore('.')

        // If the registrable domain itself IS an official brand domain, do not flag
        if (isTrustedBrandBase(baseDomain)) {
            return
        }

        // Check brand names placed in subdomains (e.g., paypal.com.verify-login.xyz)
        val spoofedInSubdomain = SENSITIVE_BRANDS.firstOrNull { brand ->
            subdomainLabels.any { label -> label == brand || label.contains(brand) }
        }
        if (spoofedInSubdomain != null) {
            reasons.add(
                RiskReason(
                    id = "brand_in_subdomain",
                    title = "Impersonates '$spoofedInSubdomain' in a subdomain",
                    description = "This link puts '$spoofedInSubdomain' at the front, but the real website owner is '$baseDomain'. This is a very common phishing trick.",
                    severity = ReasonSeverity.DANGER
                )
            )
            return
        }

        // Check brand name combined with hyphens or urgency words in an unrelated domain
        val hyphenParts = baseWithoutTld.split('-')
        val brandInBase = SENSITIVE_BRANDS.firstOrNull { brand ->
            baseWithoutTld != brand && (hyphenParts.contains(brand) || baseWithoutTld.contains(brand))
        }
        if (brandInBase != null) {
            val hasDeceptiveWord = DECEPTIVE_DOMAIN_WORDS.any { baseWithoutTld.contains(it) } ||
                hyphenParts.size >= 2
            if (hasDeceptiveWord) {
                reasons.add(
                    RiskReason(
                        id = "misleading_brand_domain",
                        title = "Misleading domain name mimicking '$brandInBase'",
                        description = "The domain '$baseDomain' mixes '$brandInBase' with extra words or hyphens. Official websites normally use their simple main name.",
                        severity = ReasonSeverity.DANGER
                    )
                )
                return
            }
        }

        // Check obvious lookalike character substitutions (typosquatting)
        val matchedTyposquat = TYPOSQUAT_PATTERNS.entries.firstOrNull { (pattern, _) ->
            baseWithoutTld.contains(pattern)
        }
        if (matchedTyposquat != null) {
            reasons.add(
                RiskReason(
                    id = "typosquat_domain",
                    title = "Lookalike spelling of '${matchedTyposquat.value}'",
                    description = "The website '$baseDomain' uses altered letters or numbers that look like '${matchedTyposquat.value}'.",
                    severity = ReasonSeverity.DANGER
                )
            )
            return
        }

        // Fuzzy edit-distance & leet-normalized typosquatting check across domain tokens
        val tokensToCheck = (listOf(baseWithoutTld) + hyphenParts).filter { it.length >= 4 }.distinct()
        for (token in tokensToCheck) {
            val leetCandidates = normalizeLookalikes(token)
            val fuzzyMatch = SENSITIVE_BRANDS.firstOrNull { brand ->
                if (token == brand) return@firstOrNull false
                if (brand.length >= 5 && leetCandidates.any { it == brand }) {
                    return@firstOrNull true
                }
                if (brand.length >= 6 && kotlin.math.abs(token.length - brand.length) <= 1) {
                    if (damerauLevenshteinDistance(token, brand) == 1) return@firstOrNull true
                }
                if (brand.length >= 8 && kotlin.math.abs(token.length - brand.length) <= 2) {
                    if (damerauLevenshteinDistance(token, brand) <= 2) return@firstOrNull true
                }
                false
            }
            if (fuzzyMatch != null) {
                reasons.add(
                    RiskReason(
                        id = "fuzzy_typosquat_domain",
                        title = "Lookalike domain closely resembling '$fuzzyMatch'",
                        description = "The domain '$baseDomain' is spelled almost identically to '$fuzzyMatch' and may be a fake copycat site.",
                        severity = ReasonSeverity.DANGER
                    )
                )
                return
            }
        }
    }

    private fun normalizeLookalikes(input: String): List<String> {
        val base = input
            .replace('0', 'o')
            .replace('3', 'e')
            .replace('5', 's')
            .replace("rn", "m")
            .replace("vv", "w")
        return listOf(
            base.replace('1', 'l'),
            base.replace('1', 'i')
        ).distinct()
    }

    private fun damerauLevenshteinDistance(a: String, b: String): Int {
        val m = a.length
        val n = b.length
        val dp = Array(m + 1) { IntArray(n + 1) }
        for (i in 0..m) dp[i][0] = i
        for (j in 0..n) dp[0][j] = j

        for (i in 1..m) {
            for (j in 1..n) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                var best = minOf(
                    dp[i - 1][j] + 1,
                    dp[i][j - 1] + 1,
                    dp[i - 1][j - 1] + cost
                )
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                    best = minOf(best, dp[i - 2][j - 2] + 1)
                }
                dp[i][j] = best
            }
        }
        return dp[m][n]
    }

    private fun isTrustedBrandBase(baseDomain: String): Boolean {
        val domainName = baseDomain.substringBefore('.')
        return domainName in SENSITIVE_BRANDS || baseDomain in TRUSTED_EXACT_DOMAINS
    }

    private fun extractAuthority(url: String): String {
        val afterScheme = url.substringAfter("://", url)
        return afterScheme.substringBefore('/').substringBefore('?').substringBefore('#')
    }

    private fun extractHostFromAuthority(authority: String): String {
        val withoutUser = authority.substringAfterLast('@')
        return if (withoutUser.startsWith("[")) {
            withoutUser.substringBefore(']') + "]"
        } else {
            withoutUser.substringBefore(':')
        }
    }

    private fun isIpAddressHost(host: String): Boolean {
        val cleaned = host.removePrefix("[").removeSuffix("]")
        if (IPV4_REGEX.matches(cleaned)) {
            val octets = cleaned.split('.').mapNotNull { it.toIntOrNull() }
            if (octets.size == 4 && octets.all { it in 0..255 }) return true
        }
        // Hex/octal/single-integer IP obfuscation (e.g. 0x7f000001 or 2130706433 or 0177.0.0.1)
        if (DECIMAL_IP_REGEX.matches(cleaned) || HEX_IP_REGEX.matches(cleaned)) return true
        if (OBFUSCATED_IPV4_REGEX.matches(cleaned)) return true
        // IPv6 literal
        if (cleaned.contains(':') && IPV6_CHARS_REGEX.matches(cleaned)) return true
        return false
    }

    private fun isValidHostname(asciiHost: String): Boolean {
        if (asciiHost.length !in 1..253) return false
        if (asciiHost == "localhost") return true
        if (!asciiHost.contains('.')) return false
        val labels = asciiHost.split('.')
        if (labels.any { it.isEmpty() || it.length > 63 }) return false
        if (labels.any { !DOMAIN_LABEL_REGEX.matches(it) }) return false
        val tld = labels.last()
        return tld.length >= 2 && (tld.all { it.isLetter() } || tld.startsWith("xn--"))
    }

    private fun extractRegistrableDomain(labels: List<String>): String {
        if (labels.size <= 2) return labels.joinToString(".")
        val lastTwo = "${labels[labels.size - 2]}.${labels[labels.size - 1]}"
        return if (lastTwo in TWO_LEVEL_PUBLIC_SUFFIXES && labels.size >= 3) {
            "${labels[labels.size - 3]}.$lastTwo"
        } else {
            lastTwo
        }
    }

    private fun extractSubdomainLabels(labels: List<String>, baseDomain: String): List<String> {
        val baseLabelCount = baseDomain.split('.').size
        val subCount = (labels.size - baseLabelCount).coerceAtLeast(0)
        return labels.take(subCount)
    }

    private fun invalidResult(
        rawInput: String,
        normalizedUrl: String,
        host: String,
        scheme: String,
        riskLevel: RiskLevel,
        reason: RiskReason,
        recommendedAction: String,
        simpleExplanation: String,
        nowMillis: Long,
        source: ScanSource
    ): RiskResult {
        return RiskResult(
            rawInput = rawInput,
            normalizedUrl = normalizedUrl,
            host = host,
            scheme = scheme,
            riskLevel = riskLevel,
            reasons = listOf(reason),
            recommendedAction = recommendedAction,
            simpleExplanation = simpleExplanation,
            isValidForBrowsing = false,
            scannedAtMillis = nowMillis,
            source = source
        )
    }

    companion object {
        private val SCHEME_PREFIX_REGEX = Regex("^([a-zA-Z][a-zA-Z0-9+.-]*):.*")
        private val IPV4_REGEX = Regex("^\\d{1,3}(\\.\\d{1,3}){3}$")
        private val OBFUSCATED_IPV4_REGEX = Regex("^(0x[0-9a-f]+|0[0-7]+|\\d+)(\\.(0x[0-9a-f]+|0[0-7]+|\\d+)){3}$")
        private val DECIMAL_IP_REGEX = Regex("^\\d{7,10}$")
        private val HEX_IP_REGEX = Regex("^0x[0-9a-f]{6,8}$")
        private val IPV6_CHARS_REGEX = Regex("^[0-9a-f:]+$")
        private val DOMAIN_LABEL_REGEX = Regex("^[a-z0-9]([a-z0-9-]*[a-z0-9])?$")
        private val PERCENT_ENCODING_REGEX = Regex("%[0-9a-fA-F]{2}")

        private val DANGEROUS_SCHEMES = setOf("javascript", "data", "vbscript", "file", "intent")

        private val SHORTENER_DOMAINS = setOf(
            "bit.ly", "tinyurl.com", "t.co", "goo.gl", "ow.ly", "is.gd",
            "buff.ly", "cutt.ly", "rb.gy", "shorturl.at", "rebrand.ly",
            "tiny.cc", "v.gd", "bl.ink", "clck.ru", "short.io"
        )

        private val HIGH_ABUSE_TLDS = setOf(
            "tk", "ml", "ga", "cf", "gq", "xyz", "top", "click",
            "zip", "mov", "work", "loan", "win", "bid", "buzz"
        )

        private val SENSITIVE_BRANDS = setOf(
            "paypal", "google", "apple", "amazon", "microsoft", "whatsapp",
            "facebook", "instagram", "netflix", "chase", "wellsfargo",
            "bankofamerica", "citibank", "hdfcbank", "icicibank", "onlinesbi",
            "sbi", "paytm", "phonepe", "fedex", "dhl", "usps", "linkedin"
        )

        private val TRUSTED_EXACT_DOMAINS = setOf(
            "sbi.co.in", "hdfcbank.com", "icicibank.com", "amazon.in",
            "amazon.co.uk", "google.co.in", "paypal.me"
        )

        private val DECEPTIVE_DOMAIN_WORDS = setOf(
            "secure", "verify", "login", "signin", "update", "support",
            "account", "alert", "billing", "refund", "otp", "kyc",
            "bank", "official", "service", "unlock", "helpdesk", "confirm"
        )

        private val URGENT_PHISHING_KEYWORDS = listOf(
            "verify", "login", "signin", "confirm", "password", "suspend",
            "urgent", "claim", "prize", "otp", "kyc", "webscr",
            "unlock", "billing", "refund", "wallet", "security-alert"
        )

        private val TYPOSQUAT_PATTERNS = mapOf(
            "paypa1" to "PayPal",
            "paypai" to "PayPal",
            "arnazon" to "Amazon",
            "amaz0n" to "Amazon",
            "g00gle" to "Google",
            "go0gle" to "Google",
            "micros0ft" to "Microsoft",
            "rnicrosoft" to "Microsoft",
            "app1e" to "Apple",
            "faceb00k" to "Facebook",
            "whatssap" to "WhatsApp",
            "vvhatsapp" to "WhatsApp"
        )

        private val DANGEROUS_FILE_EXTENSIONS = setOf(
            ".apk", ".exe", ".bat", ".cmd", ".scr", ".msi", ".vbs", ".ps1"
        )

        private val TWO_LEVEL_PUBLIC_SUFFIXES = setOf(
            "co.uk", "org.uk", "gov.uk", "ac.uk",
            "com.au", "net.au", "org.au", "gov.au",
            "co.in", "net.in", "org.in", "gov.in", "ac.in",
            "co.jp", "ne.jp", "or.jp",
            "com.br", "com.mx", "co.nz", "co.za"
        )
    }
}
