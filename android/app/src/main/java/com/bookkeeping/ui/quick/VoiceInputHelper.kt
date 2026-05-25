package com.bookkeeping.ui.quick

object VoiceInputHelper {
    fun parse(text: String): Pair<Double?, String?> {
        var amount: Double? = null
        var merchant: String? = null
        val amountRegex = Regex("""(\d+\.?\d*)\s*[块元]?""")
        val m = amountRegex.find(text)
        if (m != null) {
            amount = m.groupValues[1].toDoubleOrNull()
            merchant = text.replace(m.value, "").trim().ifBlank { null }
        } else {
            merchant = text
        }
        return Pair(amount, merchant)
    }
}
