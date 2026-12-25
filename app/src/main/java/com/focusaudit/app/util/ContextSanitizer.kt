package com.focusaudit.app.util

import java.net.URI
import java.util.Locale

/**
 * Privacy-first sanitizer for optional context signals.
 * Extracts only clean domains or short non-sensitive keyword snippets.
 * Never returns passwords, tokens, OTPs, card numbers, emails, or query parameters.
 */
object ContextSanitizer {

    private val urlRegex = Regex(
        pattern = """(https?://[^\s<>"]+|(?:[a-zA-Z0-9-]+\.)+[a-zA-Z]{2,}(?:/[^\s<>"]*)?)""",
        option = RegexOption.IGNORE_CASE
    )
    private val emailRegex = Regex("""[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}""")
    private val longDigitSeqRegex = Regex("""\b\d{4,}\b""")
    private val sensitiveWordRegex = Regex(
        pattern = """\b(password|passwd|pwd|otp|one[- ]?time|pin\s*code|cvv|card\s*number|aadhaar|ssn|bearer|secret|api[-_ ]?key|access[-_ ]?token|auth[-_ ]?token|passcode|login\s*code)\b""",
        option = RegexOption.IGNORE_CASE
    )
    private val whitespaceRegex = Regex("""\s+""")

    fun isLikelySensitive(raw: String?): Boolean {
        if (raw.isNullOrBlank()) return false
        return sensitiveWordRegex.containsMatchIn(raw) || longDigitSeqRegex.containsMatchIn(raw)
    }

    /**
     * Returns only a normalized lowercase host (e.g. "github.com", "in.pinterest.com"),
     * stripping scheme, credentials, path, query string, and fragment.
     */
    fun extractDomain(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val match = urlRegex.find(raw)?.value ?: raw.trim()
        if (match.contains("@") && !match.contains("://")) return null
        val withScheme = if (match.startsWith("http://", true) || match.startsWith("https://", true)) {
            match
        } else if (match.contains('.') && !match.contains(' ')) {
            "https://$match"
        } else {
            return null
        }

        val host = runCatching { URI(withScheme).host }.getOrNull() ?: return null
        val normalized = host
            .lowercase(Locale.US)
            .removePrefix("www.")
            .removePrefix("m.")
            .trim('.')

        if (normalized.length < 4 || !normalized.contains('.') || normalized.any { it.isWhitespace() }) {
            return null
        }
        // Reject raw IP addresses to avoid storing local/internal host details
        if (normalized.all { it.isDigit() || it == '.' }) return null
        return normalized.take(64)
    }

    /**
     * Returns a short sanitized snippet safe for in-memory rule matching.
     * Drops anything resembling secrets, OTPs, emails, or form credentials.
     */
    fun sanitizeSnippet(raw: String?, maxLen: Int = 80): String? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw.trim()
        if (sensitiveWordRegex.containsMatchIn(trimmed)) return null

        val cleaned = trimmed
            .replace(urlRegex, " ")
            .replace(emailRegex, " ")
            .replace(longDigitSeqRegex, " ")
            .replace(whitespaceRegex, " ")
            .trim(' ', '-', '|', '•', '·', ':', ';', ',', '.')

        if (cleaned.length < 3) return null
        return cleaned.take(maxLen)
    }

    /**
     * Keeps only a compact, privacy-safe label for Room persistence.
     */
    fun sanitizeContextTag(raw: String?, maxLen: Int = 48): String? {
        if (raw.isNullOrBlank()) return null
        extractDomain(raw)?.let { return it }
        return sanitizeSnippet(raw, maxLen)
    }

    /**
     * Matches exact host or subdomain cleanly (e.g. "in.pinterest.com" matches "pinterest.com").
     */
    fun domainMatches(candidateDomain: String, rulePattern: String): Boolean {
        val candidate = candidateDomain.lowercase(Locale.US).removePrefix("www.").removePrefix("m.")
        val pattern = rulePattern.lowercase(Locale.US).removePrefix("www.").removePrefix("m.").trim('/')
        if (pattern.isEmpty()) return false
        return candidate == pattern || candidate.endsWith(".$pattern")
    }
}
