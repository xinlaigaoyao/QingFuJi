package com.bookkeeping.service

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

data class OcrResult(
    val amount: String,
    val merchant: String,
    val isIncome: Boolean = false,
    val paymentMethod: String = "",
    val dateStr: String = "",
)

object OcrHelper {
    private val recognizer = TextRecognition.getClient(ChineseTextRecognizerOptions.Builder().build())

    suspend fun recognize(context: Context, uri: Uri): OcrResult = withContext(Dispatchers.IO) {
        val image = InputImage.fromFilePath(context, uri)
        val result = recognizer.process(image).await()
        val fullText = result.text

        // 1. Detect amount
        val amountPatterns = listOf(
            Regex("""[¥￥]\s*(\d+\.?\d{0,2})"""),
            Regex("""(\d+\.\d{2})\s*元"""),
            Regex("""支付金额[：:]\s*(\d+\.?\d{0,2})"""),
            Regex("""付款[：:]\s*(\d+\.?\d{0,2})"""),
            Regex("""金额[：:]\s*(\d+\.?\d{0,2})"""),
            Regex("""合计[：:]\s*(\d+\.?\d{0,2})"""),
            Regex("""实付[：:]\s*(\d+\.?\d{0,2})"""),
        )
        var amount = ""
        for (p in amountPatterns) {
            val m = p.find(fullText)
            if (m != null) { amount = m.groupValues[1]; break }
        }
        if (amount.isEmpty()) {
            val numbers = Regex("""(\d+\.\d{2})""").findAll(fullText).map { it.groupValues[1] }.toList()
            if (numbers.isNotEmpty()) amount = numbers.maxByOrNull { it.toDoubleOrNull() ?: 0.0 } ?: ""
        }

        // 2. Detect merchant
        val merchantPatterns = listOf(
            Regex("""收款方[：:]\s*(.+)"""),
            Regex("""商户[：:]\s*(.+)"""),
            Regex("""对方[：:]\s*(.+)"""),
            Regex("""(?:向|给)\s*(.{2,20}?)\s*(?:支付|付款|转账)"""),
            Regex("""商品说明[：:]\s*(.+)"""),
        )
        var merchant = ""
        for (p in merchantPatterns) {
            val m = p.find(fullText)
            if (m != null) { merchant = m.groupValues[1].trim().take(20); break }
        }

        // 3. Detect income vs expense
        val isIncome = fullText.contains("收入") || fullText.contains("收款") || fullText.contains("入账")
                || fullText.contains("到账") || fullText.contains("转入")

        // 4. Detect payment method
        val method = when {
            fullText.contains("微信") -> "微信"
            fullText.contains("支付宝") -> "支付宝"
            fullText.contains("银行卡") || fullText.contains("储蓄卡") || fullText.contains("信用卡") -> "银行卡"
            fullText.contains("零钱") -> "微信"
            fullText.contains("余额宝") -> "支付宝"
            else -> ""
        }

        // 5. Detect date
        val datePatterns = listOf(
            Regex("""(\d{4}[-/]\d{2}[-/]\d{2})"""),
            Regex("""(\d{2}:\d{2}:\d{2})"""),
        )
        var dateStr = ""
        for (p in datePatterns) {
            val m = p.find(fullText)
            if (m != null) { dateStr = m.groupValues[1]; break }
        }

        OcrResult(amount, merchant, isIncome, method, dateStr)
    }
}
