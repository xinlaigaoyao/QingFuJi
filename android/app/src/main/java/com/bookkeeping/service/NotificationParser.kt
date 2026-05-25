package com.bookkeeping.service

data class ParsedPayment(
    val amount: Double?,
    val merchant: String?,
)

object NotificationParser {
    val whitelist = setOf(
        "com.tencent.mm",
        "com.eg.android.AlipayGphone",
        "com.android.mms",
    )

    private val amountPatterns = listOf(
        Regex("""支付\s*[¥￥]?\s*(\d+\.?\d*)\s*元?"""),
        Regex("""消费\s*[¥￥]?\s*(\d+\.?\d*)\s*元?"""),
        Regex("""成功支付\s*[¥￥]?\s*(\d+\.?\d*)"""),
        Regex("""付款\s*[¥￥]?\s*(\d+\.?\d*)"""),
        Regex("""支出[¥￥]?(\d+\.?\d*)"""),
        Regex("""扣款[¥￥]?(\d+\.?\d*)"""),
    )

    private val merchantPatterns = listOf(
        Regex("""收款方[:：]?\s*(.{2,30}?)(?:[，,。.！!]|$)"""),
        Regex("""商户[:：]?\s*(.{2,30}?)(?:[，,。.！!]|$)"""),
        Regex("""(?:在|向)\s*(.{2,30}?)\s*(?:消费|支付|付款)"""),
    )

    fun parse(title: String, text: String): ParsedPayment {
        val combined = "$title $text"
        var amount: Double? = null
        var merchant: String? = null

        for (p in amountPatterns) {
            val m = p.find(combined)
            if (m != null) {
                amount = m.groupValues[1].toDoubleOrNull()
                break
            }
        }

        for (p in merchantPatterns) {
            val m = p.find(combined)
            if (m != null) {
                merchant = m.groupValues[1].trim()
                break
            }
        }

        return ParsedPayment(amount, merchant)
    }
}
