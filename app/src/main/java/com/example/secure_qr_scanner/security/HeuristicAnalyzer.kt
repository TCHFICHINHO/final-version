package com.example.secure_qr_scanner.security

import android.net.Uri
import android.util.Patterns
import java.net.IDN
import kotlin.math.max

/**
 * Stateless weighted-rule engine that assigns a safety score (0–100) to a URL.
 */
internal object HeuristicAnalyzer {

    data class Result(
        val score: Int,
        val matchedRules: List<String>,
        val sanitisedUrl: String,
    )

    fun analyse(rawUrl: String): Result {
        if (rawUrl.isBlank() || rawUrl.length > MAX_URL_LENGTH) {
            return Result(0, listOf("OVERSIZED_OR_BLANK_INPUT"), rawUrl)
        }

        val sanitised = sanitise(rawUrl)
        val uri = Uri.parse(sanitised)

        val findings = mutableListOf<Finding>()
        findings += checkScheme(uri, sanitised)
        findings += checkHost(uri, sanitised)
        findings += checkPath(uri)
        findings += checkQuery(uri)
        findings += checkFragment(uri)
        findings += checkOverall(sanitised)

        val penalty  = findings.sumOf { it.penalty }.coerceAtMost(100)
        val score    = max(0, 100 - penalty)
        val hitRules = findings.map { it.ruleName }

        return Result(score, hitRules, sanitised)
    }

    private const val MAX_URL_LENGTH     = 2_048
    private const val MAX_SUBDOMAINS     = 5
    private const val MAX_PATH_SEGMENTS  = 15
    private const val SUSPICIOUS_TLD_PENALTY  = 25
    private const val HIGH_ENTROPY_PENALTY    = 20

    private val DANGEROUS_SCHEMES = setOf(
        "javascript", "data", "vbscript", "file",
        "jar",        "blob", "about",    "res",
    )

    private val UNUSUAL_SCHEMES = setOf("ftp", "ftps", "sftp", "ws", "wss", "tel", "sms")

    private val SUSPICIOUS_TLDS = setOf(
        "xyz", "top", "club", "online", "site", "live", "icu",
        "work", "vip", "wang", "bid", "link", "click", "review",
        "loan", "win", "download", "racing", "party", "science",
        "gq", "cf", "tk", "ml", "ga", "men",
    )

    private val PHISHING_KEYWORDS = listOf(
        "secure", "login", "signin", "account", "verify", "update",
        "confirm", "banking", "paypal", "amazon", "apple", "google",
        "microsoft", "support", "helpdesk", "webscr", "cmd=_",
        "password", "credential", "invoice", "payment",
    )

    private val KNOWN_SAFE_BRANDS = setOf(
        "google", "apple", "microsoft", "amazon", "paypal", "facebook",
        "instagram", "twitter", "x", "linkedin", "github", "netflix",
    )

    private val IPV4_REGEX    = Regex("""^(\d{1,3}\.){3}\d{1,3}$""")
    private val IPV6_REGEX    = Regex("""^\[?[0-9a-fA-F:]+]?$""")
    private val ENCODED_HOST  = Regex("""%(2[0-9a-fA-F]|[4-7][0-9a-fA-F])""", RegexOption.IGNORE_CASE)
    private val DOUBLE_ENCODED = Regex("""%25[0-9a-fA-F]{2}""", RegexOption.IGNORE_CASE)
    private val HOMOGLYPH_REGEX = Regex("""[^\x00-\x7F]""")

    private data class Finding(val ruleName: String, val penalty: Int)

    private fun sanitise(raw: String): String {
        val trimmed = raw.trim()
        val schemeEnd = trimmed.indexOf("://")
        if (schemeEnd < 0) return trimmed
        val scheme = trimmed.substring(0, schemeEnd).lowercase(java.util.Locale.ROOT)
        return scheme + trimmed.substring(schemeEnd)
    }

    private fun checkScheme(uri: Uri, sanitised: String): List<Finding> {
        val findings = mutableListOf<Finding>()
        val scheme = uri.scheme?.lowercase(java.util.Locale.ROOT) ?: ""

        if (scheme.isEmpty()) {
            findings += Finding("R01_MISSING_SCHEME", 15)
        }
        if (scheme in DANGEROUS_SCHEMES) {
            findings += Finding("R02_DANGEROUS_SCHEME:$scheme", 100)
        }
        if (scheme in UNUSUAL_SCHEMES) {
            findings += Finding("R03_UNUSUAL_SCHEME:$scheme", 20)
        }
        if (scheme == "http") {
            findings += Finding("R04_PLAINTEXT_HTTP", 15)
        }
        if (scheme.isNotEmpty() && !scheme.all { it.isLetter() || it == '+' || it == '-' || it == '.' }) {
            findings += Finding("R05_MALFORMED_SCHEME", 40)
        }
        return findings
    }

    private fun checkHost(uri: Uri, sanitised: String): List<Finding> {
        val findings = mutableListOf<Finding>()
        val rawHost  = uri.host ?: run {
            findings += Finding("R10_NO_HOST", 50)
            return findings
        }

        val host = try {
            IDN.toASCII(rawHost, IDN.ALLOW_UNASSIGNED).lowercase(java.util.Locale.ROOT)
        } catch (_: IllegalArgumentException) {
            findings += Finding("R11_INVALID_IDN", 50)
            return findings
        }

        if (IPV4_REGEX.matches(host) || IPV6_REGEX.matches(host.trim('[', ']'))) {
            findings += Finding("R12_IP_ADDRESS_HOST", 35)
            if (host.startsWith("192.168.") || host.startsWith("10.") ||
                host.startsWith("172.16.") || host == "127.0.0.1" || host == "::1") {
                findings += Finding("R12b_PRIVATE_IP", 30)
            }
        }

        val labels = host.split('.')
        if (labels.size > MAX_SUBDOMAINS) {
            findings += Finding("R13_EXCESSIVE_SUBDOMAINS:${labels.size}", 20)
        }

        if (ENCODED_HOST.containsMatchIn(rawHost)) {
            findings += Finding("R14_ENCODED_HOST_CHARS", 35)
        }

        if (HOMOGLYPH_REGEX.containsMatchIn(rawHost)) {
            findings += Finding("R15_IDN_HOMOGLYPH", 45)
        }

        val tld = labels.lastOrNull() ?: ""
        if (tld in SUSPICIOUS_TLDS) {
            findings += Finding("R16_SUSPICIOUS_TLD:$tld", SUSPICIOUS_TLD_PENALTY)
        }

        val registrableDomain = if (labels.size >= 2) labels[labels.size - 2] else host
        val isBrandDomain = registrableDomain in KNOWN_SAFE_BRANDS
        if (!isBrandDomain) {
            for (kw in PHISHING_KEYWORDS) {
                if (host.contains(kw)) {
                    findings += Finding("R17_PHISHING_KEYWORD_IN_HOST:$kw", 20)
                    break
                }
            }
        }

        if (labels.any { it.length > 63 }) {
            findings += Finding("R18_LABEL_TOO_LONG", 25)
        }

        val hostEntropy = shannonEntropy(host)
        if (hostEntropy > 4.0) {
            findings += Finding("R19_HIGH_HOST_ENTROPY:${"%.2f".format(hostEntropy)}", HIGH_ENTROPY_PENALTY)
        }

        val digitRatio = host.count { it.isDigit() }.toDouble() / host.length.coerceAtLeast(1)
        if (digitRatio > 0.4) {
            findings += Finding("R20_DIGIT_HEAVY_HOST", 15)
        }

        val port = uri.port
        if (port > 0 && port !in setOf(80, 443, 8080, 8443)) {
            findings += Finding("R21_UNUSUAL_PORT:$port", 20)
        }

        if (sanitised.contains("@")) {
            val authorityStart = sanitised.indexOf("://")
            if (authorityStart >= 0) {
                val authority = sanitised.substring(authorityStart + 3).substringBefore("/")
                if (authority.contains("@")) {
                    findings += Finding("R22_USERINFO_IN_URL", 40)
                }
            }
        }

        if (host.contains("..")) {
            findings += Finding("R23_CONSECUTIVE_DOTS", 30)
        }

        return findings
    }

    private fun checkPath(uri: Uri): List<Finding> {
        val findings = mutableListOf<Finding>()
        val path = uri.path ?: return findings

        if (path.contains("../") || path.contains("..\\") || path.endsWith("..")) {
            findings += Finding("R30_PATH_TRAVERSAL", 50)
        }

        val segments = path.split('/').filter { it.isNotEmpty() }
        if (segments.size > MAX_PATH_SEGMENTS) {
            findings += Finding("R31_EXCESSIVE_PATH_DEPTH:${segments.size}", 10)
        }

        if (DOUBLE_ENCODED.containsMatchIn(path)) {
            findings += Finding("R32_DOUBLE_ENCODED_PATH", 35)
        }

        if (path.any { it.code < 0x20 || it.code == 0x7F }) {
            findings += Finding("R33_CONTROL_CHARS_IN_PATH", 50)
        }

        val ext = path.substringAfterLast('.', "").lowercase(java.util.Locale.ROOT)
        if (ext in setOf("exe", "bat", "cmd", "sh", "ps1", "vbs", "apk", "ipa", "dmg", "msi", "jar")) {
            findings += Finding("R34_EXECUTABLE_EXTENSION:$ext", 35)
        }

        for (kw in PHISHING_KEYWORDS) {
            if (path.lowercase(java.util.Locale.ROOT).contains(kw)) {
                findings += Finding("R35_PHISHING_KEYWORD_IN_PATH:$kw", 15)
                break
            }
        }

        return findings
    }

    private fun checkQuery(uri: Uri): List<Finding> {
        val findings = mutableListOf<Finding>()
        val query = uri.query ?: return findings

        val redirectParams = listOf("url", "redirect", "next", "return", "goto",
                                    "target", "rurl", "dest", "destination", "redir",
                                    "link", "continue", "forward", "location", "out")
        for (param in redirectParams) {
            if (uri.getQueryParameter(param) != null) {
                val val_ = uri.getQueryParameter(param) ?: ""
                if (val_.startsWith("http") || val_.startsWith("//")) {
                    findings += Finding("R40_OPEN_REDIRECT_PARAM:$param", 30)
                    break
                }
            }
        }

        if (query.length > 512) {
            findings += Finding("R41_LONG_QUERY_STRING:${query.length}", 15)
        }

        if (DOUBLE_ENCODED.containsMatchIn(query)) {
            findings += Finding("R42_DOUBLE_ENCODED_QUERY", 30)
        }

        if (query.any { it.code == 0 }) {
            findings += Finding("R43_NULL_BYTE_IN_QUERY", 50)
        }

        val lowerQuery = query.lowercase(java.util.Locale.ROOT)
        val xssPatterns = listOf("<script", "javascript:", "onerror=", "onload=", "alert(", "eval(")
        for (xss in xssPatterns) {
            if (lowerQuery.contains(xss)) {
                findings += Finding("R44_XSS_PATTERN_IN_QUERY:$xss", 45)
                break
            }
        }

        return findings
    }

    private fun checkFragment(uri: Uri): List<Finding> {
        val findings = mutableListOf<Finding>()
        val fragment = uri.fragment ?: return findings

        if (fragment.lowercase(java.util.Locale.ROOT).contains("javascript:")) {
            findings += Finding("R50_JAVASCRIPT_IN_FRAGMENT", 50)
        }

        if (fragment.length > 256) {
            findings += Finding("R51_LONG_FRAGMENT", 10)
        }

        return findings
    }

    private fun checkOverall(sanitised: String): List<Finding> {
        val findings = mutableListOf<Finding>()

        val entropy = shannonEntropy(sanitised)
        if (entropy > 4.5) {
            findings += Finding("R60_HIGH_OVERALL_ENTROPY:${"%.2f".format(entropy)}", 10)
        }

        if (!Patterns.WEB_URL.matcher(sanitised).matches() &&
            sanitised.startsWith("http", ignoreCase = true)) {
            findings += Finding("R61_FAILS_WEB_URL_PATTERN", 10)
        }

        if (sanitised.length > 1_000) {
            findings += Finding("R62_VERY_LONG_URL:${sanitised.length}", 10)
        }

        return findings
    }

    private fun shannonEntropy(input: String): Double {
        if (input.isEmpty()) return 0.0
        val freq = input.groupingBy { it }.eachCount()
        val len  = input.length.toDouble()
        return -freq.values.sumOf { c ->
            val p = c / len
            p * (Math.log(p) / Math.log(2.0))
        }
    }
}
