package com.linearsms.data.otp

object OtpExtractor {

    // Triggers that suggest the message is an OTP / verification code
    private val otpTriggerRegex = Regex(
        "(?i)(?:otp|code|verification|one[- ]time|secret|pin|v-code|password|auth)"
    )

    // Match 4 to 8 digit stand-alone numbers
    private val numericOtpRegex = Regex("\\b\\d{4,8}\\b")

    // Match alphanumeric OTPs like "G-123456"
    private val prefixedOtpRegex = Regex("(?i)[a-z]-(\\d{4,8})")

    fun extract(body: String?): String? {
        if (body.isNullOrBlank()) return null

        // Must contain an OTP context keyword to prevent false positives (e.g. order numbers, amounts)
        if (!otpTriggerRegex.containsMatchIn(body)) {
            return null
        }

        // Check for prefixed codes like G-123456
        val prefixedMatch = prefixedOtpRegex.find(body)
        if (prefixedMatch != null) {
            return prefixedMatch.groupValues[1]
        }

        // Search for numeric OTP near the trigger keywords
        val matches = numericOtpRegex.findAll(body).toList()
        if (matches.isEmpty()) return null

        // If single match found, return it
        if (matches.size == 1) {
            return matches.first().value
        }

        // If multiple numeric patterns, prioritize the one closest to OTP triggers or not resembling years/amounts
        for (match in matches) {
            val value = match.value
            // Skip common 4-digit years like 2024, 2025, 2026 if other candidate exists
            if (value.startsWith("202") && matches.size > 1) {
                continue
            }
            return value
        }

        return matches.first().value
    }
}
