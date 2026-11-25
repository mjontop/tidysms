package com.linearsms.data.classification

import android.content.Context
import com.linearsms.data.model.SmsCategory
import com.linearsms.data.telephony.ContactHelper

object CategoryClassifier {

    // Standard Indian TRAI Header format: e.g., VM-HDFCBK, AD-ZOMATO, AX-SBIINB
    private val traiHeaderPattern = Regex("^[A-Za-z]{2}-[A-Za-z0-9]{5,8}$", RegexOption.IGNORE_CASE)

    // Standard 10-digit mobile number with optional +91, 91, or 0
    private val standardMobilePattern = Regex("^(\\+?91|0)?[6-9]\\d{9}$")

    // Pure numeric international phone numbers (at least 7 digits)
    private val genericPhonePattern = Regex("^\\+?\\d{7,15}$")

    fun classify(context: Context, rawAddress: String?): SmsCategory {
        if (rawAddress.isNullOrBlank()) return SmsCategory.BUSINESS

        val cleaned = rawAddress.trim()

        // 1. Check if the sender is an existing saved contact in the device phonebook
        if (ContactHelper.isSavedContact(context, cleaned)) {
            return SmsCategory.PERSONAL
        }

        // 2. Explicit TRAI sender headers (e.g., VM-HDFCBK, AD-ZOMATO)
        if (traiHeaderPattern.matches(cleaned)) {
            return SmsCategory.BUSINESS
        }

        // 3. Short codes (3 to 6 digits, e.g. 56767, 1901)
        if (cleaned.length in 3..6 && cleaned.all { it.isDigit() }) {
            return SmsCategory.BUSINESS
        }

        // 4. Any sender containing letters (e.g. "HDFCBK", "AMAZON", "GOOGLE")
        if (cleaned.any { it.isLetter() }) {
            return SmsCategory.BUSINESS
        }

        // 5. Standard 10-digit mobile phone numbers
        val numericOnly = cleaned.replace(" ", "").replace("-", "")
        if (standardMobilePattern.matches(numericOnly)) {
            return SmsCategory.PERSONAL
        }

        // 6. Generic international phone number format
        if (genericPhonePattern.matches(numericOnly)) {
            return SmsCategory.PERSONAL
        }

        return SmsCategory.BUSINESS
    }
}
