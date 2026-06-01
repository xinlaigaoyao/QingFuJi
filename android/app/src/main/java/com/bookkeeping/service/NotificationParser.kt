package com.bookkeeping.service

data class ParsedPayment(
    val amount: Double?,
    val merchant: String?,
    val isIncome: Boolean = false,
    val paymentMethod: String = "",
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
        Regex("""收款\s*[¥￥]?\s*(\d+\.?\d*)\s*元?"""),
        Regex("""收到\s*[¥￥]?\s*(\d+\.?\d*)\s*元?"""),
        Regex("""\b[¥￥](\d+\.?\d*)\b"""),
    )

    private val merchantPatterns = listOf(
        // WeChat-specific patterns from notification text
        Regex("""收款方[:：]?\s*(.{2,30}?)(?:[，,。.！!\n]|$)"""),
        Regex("""付款给[:：]?\s*(.{2,30}?)(?:[，,。.！!\n]|$)"""),
        Regex("""商户[:：]?\s*(.{2,30}?)(?:[，,。.！!\n]|$)"""),
        Regex("""对方[:：]?\s*(.{2,30}?)(?:[，,。.！!\n]|$)"""),
        // Common WeChat notification format: "你已成功支付 ¥XX 元 收款方:XXX"
        Regex("""收款方\s*(.{2,30}?)\s*$"""),
        // Generic patterns
        Regex("""(?:在|向)\s*(.{2,20}?)\s*(?:消费|支付|付款)"""),
        // WeChat message notification format: "XXX - ¥XX.XX"
        Regex("""^(.{2,20}?)\s*[-–—]\s*[¥￥]"""),
    )

    fun parse(title: String, text: String, ticker: String? = null): ParsedPayment {
        val combined = listOfNotNull(title, text, ticker).joinToString(" ")
        var amount: Double? = null
        var merchant: String? = null

        for (p in amountPatterns) {
            val m = p.find(combined)
            if (m != null) {
                amount = m.groupValues[1].toDoubleOrNull()
                break
            }
        }

        // Try each merchant pattern
        for (p in merchantPatterns) {
            val m = p.find(combined)
            if (m != null) {
                val raw = m.groupValues[1].trim()
                // Filter out noise
                if (raw.length in 2..25 && !raw.contains("支付") && !raw.contains("微信")) {
                    merchant = raw
                    break
                }
            }
        }

        // If no merchant from patterns, use the notification title as fallback (for some apps)
        if (merchant == null && title.isNotBlank() && title.length in 2..20) {
            merchant = title
        }

        // Detect income
        val isIncome = combined.contains("收入") || combined.contains("收款") || combined.contains("收到")
                || combined.contains("红包") || combined.contains("转账") || combined.contains("入账")

        // Detect payment method
        val method = when {
            combined.contains("微信") -> "微信"
            combined.contains("支付宝") -> "支付宝"
            combined.contains("银行卡") || combined.contains("储蓄卡") -> "银行卡"
            else -> ""
        }

        return ParsedPayment(amount, merchant, isIncome, method)
    }
}
