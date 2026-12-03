package com.example.digitalguard.data.analyzer

import java.util.Locale

/**
 * Verified Indian banking, payments, and shopping domain allowlist configuration.
 *
 * Allows exact/legitimate eTLD+1 matches (including valid `*.bank.in` registrable domains)
 * while supporting lookalike, homoglyph, combo-squatted, TLD-swapped, and subdomain-spoofed
 * brand impersonation detection in [UrlAnalyzer].
 */
object TrustedIndianDomains {

    val publicSectorBanks: Set<String> = setOf(
        "sbi.co.in",
        "onlinesbi.sbi",
        "sbi.bank.in",
        "bankofbaroda.in",
        "bankofbaroda.bank.in",
        "bankofindia.co.in",
        "bankofindia.bank.in",
        "bankofmaharashtra.in",
        "bankofmaharashtra.bank.in",
        "canarabank.com",
        "canarabank.bank.in",
        "centralbankofindia.co.in",
        "centralbank.bank.in",
        "indianbank.in",
        "indianbank.bank.in",
        "iob.in",
        "iob.bank.in",
        "punjabandsindbank.co.in",
        "punjabandsind.bank.in",
        "pnbindia.in",
        "netpnb.com",
        "pnb.bank.in",
        "ucobank.com",
        "ucobank.bank.in",
        "unionbankofindia.co.in",
        "unionbankonline.bank.in"
    )

    val privateSectorBanks: Set<String> = setOf(
        "axisbank.com",
        "axis.bank.in",
        "bandhanbank.com",
        "bandhan.bank.in",
        "csb.co.in",
        "csb.bank.in",
        "cityunionbank.com",
        "cityunionbank.bank.in",
        "dcbbank.com",
        "dcbbank.bank.in",
        "dhanbank.com",
        "dhanbank.bank.in",
        "federalbank.co.in",
        "federal.bank.in",
        "hdfcbank.com",
        "hdfc.bank.in",
        "icicibank.com",
        "icici.bank.in",
        "idbibank.in",
        "idbi.bank.in",
        "idfcfirstbank.com",
        "idfcfirst.bank.in",
        "indusind.com",
        "indusind.bank.in",
        "jkbank.com",
        "jkbank.bank.in",
        "karnatakabank.com",
        "karnatakabank.bank.in",
        "kvb.co.in",
        "kvb.bank.in",
        "kotak.com",
        "kotak.bank.in",
        "nainitalbank.co.in",
        "nainitalbank.bank.in",
        "rblbank.com",
        "rbl.bank.in",
        "southindianbank.com",
        "southindianbank.bank.in",
        "tmb.in",
        "tmb.bank.in",
        "yesbank.in",
        "yes.bank.in"
    )

    val smallFinanceBanks: Set<String> = setOf(
        "aubank.in",
        "au.bank.in",
        "capitalbank.co.in",
        "capital.bank.in",
        "equitasbank.com",
        "equitas.bank.in",
        "esafbank.com",
        "esaf.bank.in",
        "janabank.com",
        "jana.bank.in",
        "shivalikbank.com",
        "shivalik.bank.in",
        "sliceit.com",
        "nesfb.com",
        "slice.bank.in",
        "suryodaybank.com",
        "suryoday.bank.in",
        "ujjivansfb.in",
        "ujjivansfb.bank.in",
        "theunitybank.com",
        "unity.bank.in",
        "utkarsh.bank",
        "utkarsh.bank.in"
    )

    val paymentsLocalForeignAndRrbBanks: Set<String> = setOf(
        "airtel.in",
        "airtelpayments.bank.in",
        "ippbonline.com",
        "ippbonline.bank.in",
        "finobank.com",
        "fino.bank.in",
        "paytmbank.com",
        "paytm.com",
        "paytm.bank.in",
        "jiopaymentsbank.com",
        "jiopayments.bank.in",
        "nsdlbank.com",
        "nsdl.bank.in",
        "coastalareabank.com",
        "kbsbankindia.com",
        "hsbc.co.in",
        "sc.com",
        "citibank.co.in",
        "dbs.com",
        "db.com",
        "americanexpress.com",
        "barclays.in",
        "keralagbank.com",
        "tamilnadugramabank.com",
        "karnatakagraminbank.com",
        "apgvbank.in"
    )

    val shoppingAndUpiPlatforms: Set<String> = setOf(
        "amazon.in",
        "amazon.com",
        "amzn.in",
        "amzn.to",
        "flipkart.com",
        "dl.flipkart.com",
        "myntra.com",
        "meesho.com",
        "shopsy.in",
        "ajio.com",
        "nykaa.com",
        "tatacliq.com",
        "tataneu.com",
        "jiomart.com",
        "reliancedigital.in",
        "croma.com",
        "snapdeal.com",
        "shopclues.com",
        "bigbasket.com",
        "blinkit.com",
        "zeptonow.com",
        "swiggy.com",
        "zomato.com",
        "firstcry.com",
        "lenskart.com",
        "boat-lifestyle.com",
        "purplle.com",
        "pharmeasy.in",
        "1mg.com",
        "netmeds.com",
        "makemytrip.com",
        "irctc.co.in",
        "phonepe.com",
        "bhimupi.org.in",
        "cred.club",
        "mobikwik.com",
        "freecharge.in",
        "razorpay.com"
    )

    /** All configured allowlist entries across every category. */
    val allConfiguredDomains: Set<String> =
        publicSectorBanks +
            privateSectorBanks +
            smallFinanceBanks +
            paymentsLocalForeignAndRrbBanks +
            shoppingAndUpiPlatforms

    /**
     * Exact registrable eTLD+1 domains derived from [allConfiguredDomains].
     * Note: `dl.flipkart.com` is an allowed subdomain of `flipkart.com`, so `flipkart.com`
     * covers its eTLD+1 while `dl.flipkart.com` is preserved in [trustedExactHosts].
     */
    val trustedRegistrableDomains: Set<String> =
        allConfiguredDomains - "dl.flipkart.com"

    /** Explicit host entries that include a subdomain in the configuration. */
    val trustedExactHosts: Set<String> = setOf("dl.flipkart.com")

    /**
     * Distinctive brand names (length >= 5, non-generic) safe for substring,
     * combo-squatting, and fuzzy edit-distance checks.
     */
    val distinctiveBrands: Set<String> = setOf(
        // Public sector banks
        "onlinesbi", "bankofbaroda", "bankofindia", "bankofmaharashtra",
        "canarabank", "centralbankofindia", "centralbank", "indianbank",
        "punjabandsindbank", "punjabandsind", "pnbindia", "netpnb",
        "ucobank", "unionbankofindia", "unionbankonline", "unionbank",
        // Private sector banks
        "axisbank", "bandhanbank", "cityunionbank", "dcbbank", "dhanbank",
        "federalbank", "hdfcbank", "icicibank", "idbibank", "idfcfirstbank",
        "idfcfirst", "indusind", "jkbank", "karnatakabank", "nainitalbank",
        "rblbank", "southindianbank", "yesbank", "kotak",
        // Small finance banks
        "aubank", "capitalbank", "equitasbank", "esafbank", "janabank",
        "shivalikbank", "sliceit", "nesfb", "suryodaybank", "ujjivansfb",
        "theunitybank", "unitybank", "utkarshbank",
        // Payments, foreign & RRB banks
        "airtel", "airtelpayments", "ippbonline", "finobank", "paytmbank",
        "paytm", "jiopaymentsbank", "jiopayments", "nsdlbank", "coastalareabank",
        "kbsbankindia", "citibank", "americanexpress", "barclays",
        "keralagbank", "tamilnadugramabank", "karnatakagraminbank", "apgvbank",
        // Shopping & UPI platforms
        "amazon", "flipkart", "myntra", "meesho", "shopsy", "nykaa",
        "tatacliq", "tataneu", "jiomart", "reliancedigital", "snapdeal",
        "shopclues", "bigbasket", "blinkit", "zeptonow", "swiggy", "zomato",
        "firstcry", "lenskart", "boat-lifestyle", "boatlifestyle", "purplle",
        "pharmeasy", "netmeds", "makemytrip", "irctc", "phonepe", "bhimupi",
        "mobikwik", "freecharge", "razorpay"
    )

    /**
     * Unambiguous short acronyms (3-4 chars) for Indian banks/platforms.
     * Matched on exact subdomain/hyphen tokens, lookalike-leet substitutions,
     * and prefix/suffix combinations with deceptive words (avoiding substring collisions).
     */
    val unambiguousAcronymBrands: Set<String> = setOf(
        "sbi", "pnb", "iob", "csb", "kvb", "rbl", "tmb", "idbi",
        "hdfc", "icici", "hsbc", "nsdl", "amzn", "1mg", "dbs"
    )

    /**
     * Word-sensitive or pronounceable short brand names matched only on exact subdomain/hyphen
     * tokens or TLD-swap / full-domain spoofing, avoiding false positives on unrelated words
     * (e.g. `janata-bank` vs `jana`).
     */
    val exactTokenBrands: Set<String> = setOf(
        "axis", "cred", "croma", "utkarsh", "ajio", "fino", "jana", "esaf"
    )

    /**
     * Distinctive 5-letter Indian brands safe for Damerau-Levenshtein edit-distance 1 checks
     * (unlike dictionary words such as `apple` -> `apply` or `kotak` -> `kodak`).
     */
    val distinctiveFiveLetterFuzzyBrands: Set<String> = setOf(
        "paytm", "nykaa", "irctc"
    )

    /**
     * Indian-specific brand stems whose official registrable domains are strictly limited
     * to [trustedRegistrableDomains] (or `*.bank.in`), so any other TLD is TLD-swapped.
     */
    val strictTldSwapBrands: Set<String> =
        (distinctiveBrands + unambiguousAcronymBrands + setOf("croma")) -
            setOf("amazon", "airtel", "citibank", "americanexpress", "barclays", "hsbc", "dbs")

    /**
     * Multinational brands in the allowlist that may legitimately operate other official ccTLDs
     * (e.g., `amazon.co.uk`), but should be flagged on high-abuse or non-official generic TLDs.
     */
    val globalBrandsWithAbuseTldCheck: Set<String> = setOf(
        "amazon", "airtel", "citibank", "americanexpress", "barclays", "hsbc", "dbs"
    )

    /**
     * Returns true when [baseDomain] is a valid 3-label `*.bank.in` registrable domain (eTLD+1),
     * e.g., `sbi.bank.in` or `cosmos.bank.in` (not bare `bank.in`).
     */
    fun isLegitimateBankInRegistrableDomain(baseDomain: String): Boolean {
        val normalized = baseDomain.lowercase(Locale.US).trimEnd('.')
        if (!normalized.endsWith(".bank.in")) return false
        val labels = normalized.split('.')
        return labels.size == 3 && labels[0].isNotEmpty()
    }
}
