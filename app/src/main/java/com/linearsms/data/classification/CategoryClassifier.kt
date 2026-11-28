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

    private val bankSuffixes = listOf("BK", "BNK", "BANK", "INB", "CRD", "CARD", "PSG", "MUTUAL", "MF")

    private val bankBrandTokens = listOf(
        // Indian Major Banks
        "HDFC", "SBI", "SBIN", "ICICI", "AXIS", "KOTAK", "PNB", "BOB", "BOI", "BARBOD",
        "CANARA", "CANBNK", "UNION", "UNIONB", "INDUS", "INDUSB", "YESB", "YESBNK",
        "IDFC", "IDFCFB", "RBL", "RBLBNK", "BANDHAN", "AUBANK", "AUFIN", "FEDERAL",
        "FEDBNK", "UCO", "UCOBNK", "CENTRAL", "IOB", "INDIANB", "EQUITAS", "UJJIVAN",
        // Global Recognized Banks
        "CITI", "CITIBK", "CITIBANK", "HSBC", "SCBLTD", "STANCHAR", "BARCLAYS",
        "CHASE", "BOFA", "WELLS", "REVOLUT", "MONZO", "DBS", "SANTANDER",
        // Official Payment Networks & RBI-Regulated Fintechs
        "NPCI", "BHIM", "PAYTM", "PYTM", "GPAY", "PHONEPE", "PHNPE", "CRED",
        "SLICE", "AMEX", "BAJFIN", "BAJAJ", "TATACAP", "MUTHOOT", "ZERODH",
        "GROWW", "UPSTOX", "EPFOHO", "ITDEPT", "RUPAY", "MASTERCARD", "VISA"
    )

    fun isBankingSender(rawAddress: String?): Boolean {
        if (rawAddress.isNullOrBlank()) return false
        val cleaned = rawAddress.trim()

        // Numeric phone numbers can NEVER be institutional banking senders (strict anti-phishing rule)
        val numericOnly = cleaned.replace(" ", "").replace("-", "")
        if (standardMobilePattern.matches(numericOnly) || genericPhonePattern.matches(numericOnly)) {
            if (!cleaned.any { it.isLetter() }) return false
        }

        val entity = if (cleaned.contains("-")) {
            cleaned.substringAfter("-").trim().uppercase()
        } else {
            cleaned.uppercase()
        }

        // Must contain letters to be an authentic institutional entity
        if (!entity.any { it.isLetter() }) return false

        // Suffix matches (e.g. HDFCBK, SBIINB, SBICRD, CANBNK)
        if (bankSuffixes.any { entity.endsWith(it) }) {
            return true
        }

        // Brand token matches
        return bankBrandTokens.any { token ->
            entity.contains(token)
        }
    }

    fun classify(context: Context, rawAddress: String?): String {
        if (rawAddress.isNullOrBlank()) return "BUSINESS"

        val cleaned = rawAddress.trim()

        // 1. Saved contacts in phonebook are ALWAYS PERSONAL
        if (ContactHelper.isSavedContact(context, cleaned)) {
            return "PERSONAL"
        }

        // 2. Standard 10-digit mobile numbers are ALWAYS PERSONAL (Never Banking or Business)
        val numericOnly = cleaned.replace(" ", "").replace("-", "")
        if (standardMobilePattern.matches(numericOnly) || (genericPhonePattern.matches(numericOnly) && !cleaned.any { it.isLetter() })) {
            return "PERSONAL"
        }

        // 3. Official Institutional Banking & Financial Entity Headers
        if (isBankingSender(cleaned)) {
            return "BANKING"
        }

        // 4. Everything else commercial / telecom / promotions / delivery
        return "BUSINESS"
    }
}
