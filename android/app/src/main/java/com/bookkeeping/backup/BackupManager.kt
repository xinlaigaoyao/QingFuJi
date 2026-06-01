package com.bookkeeping.backup

import android.content.Context
import android.net.Uri
import com.bookkeeping.data.local.AppDatabase
import com.bookkeeping.data.local.entity.TransactionEntity
import com.bookkeeping.data.model.BackupData
import com.bookkeeping.data.repository.TransactionRepository
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.*
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element
import org.w3c.dom.NodeList

object BackupManager {
    private val gson: Gson = GsonBuilder().setPrettyPrinting().create()

    suspend fun exportToJson(context: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            val db = AppDatabase.getInstance(context)
            val data = BackupData(
                version = 1,
                exported_at = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault()).format(Date()),
                transactions = db.transactionDao().search(null, null, null, null),
                categories = db.categoryDao().getAll(),
                budgets = db.budgetDao().getAll(),
                templates = emptyList(),
                accounts = db.accountDao().getAll().first(),
                books = db.bookDao().getAll().first(),
            )
            val json = gson.toJson(data)
            context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    suspend fun importFromJson(context: Context, uri: Uri): Int = withContext(Dispatchers.IO) {
        try {
            val json = context.contentResolver.openInputStream(uri)?.use { input ->
                BufferedReader(InputStreamReader(input)).readText()
            } ?: return@withContext 0
            val data = gson.fromJson(json, BackupData::class.java)
            val db = AppDatabase.getInstance(context)
            var count = 0
            for (cat in data.categories) {
                if (db.categoryDao().getById(cat.id) == null) {
                    db.categoryDao().insert(cat)
                    count++
                }
            }
            for (txn in data.transactions) {
                if (db.transactionDao().getById(txn.id) == null) {
                    db.transactionDao().insert(txn)
                    count++
                }
            }
            for (b in data.budgets) {
                db.budgetDao().upsert(b)
                count++
            }
            for (acc in data.accounts) {
                if (db.accountDao().getById(acc.id) == null) { db.accountDao().insert(acc); count++ }
            }
            for (bk in data.books) {
                if (db.bookDao().getById(bk.id) == null) { db.bookDao().insert(bk); count++ }
            }
            count
        } catch (e: Exception) {
            e.printStackTrace()
            -1
        }
    }

    suspend fun exportToCsv(context: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            val db = AppDatabase.getInstance(context)
            val txns = db.transactionDao().search(null, null, null, null)
            val cats = db.categoryDao().getAll().associateBy { it.id }
            val accts = db.accountDao().getAll().first().associateBy { it.id }
            val dateSdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val sb = StringBuilder()
            sb.appendLine("日期,类型,金额,商户,分类,账户,备注")
            for (t in txns.sortedByDescending { it.transactionTime }) {
                val date = dateSdf.format(Date(t.transactionTime))
                val type = if (t.type == "expense") "支出" else "收入"
                val cat = cats[t.categoryId]?.name ?: ""
                val acc = accts[t.accountId]?.name ?: ""
                fun csv(s: String) = "\"${s.replace("\"", "\"\"")}\""
                sb.appendLine("$date,$type,${
                    String.format("%.2f", t.amount)},${csv(t.merchant)},$cat,$acc,${csv(t.note)}")
            }
            context.contentResolver.openOutputStream(uri)?.use {
                it.write(sb.toString().toByteArray())
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    suspend fun importFromCsv(context: Context, uri: Uri): Int = withContext(Dispatchers.IO) {
        try {
            val text = context.contentResolver.openInputStream(uri)?.use { input ->
                BufferedReader(InputStreamReader(input)).readText()
            } ?: return@withContext 0
            val lines = text.lines().filter { it.isNotBlank() }
            if (lines.size < 2) return@withContext 0

            val header = lines[0].split(",").map { it.trim().replace("\"", "") }
            val timeIdx = header.indexOfFirst { "时间" in it || "time" in it.lowercase() }
            val amountIdx = header.indexOfFirst { "金额" in it || "amount" in it.lowercase() }
            val typeIdx = header.indexOfFirst { "收支" in it || "type" in it.lowercase() || "收/支" in it }
            val merchantIdx = header.indexOfFirst { "对方" in it || "商户" in it || "商品" in it || "merchant" in it || "说明" in it }

            if (amountIdx < 0) return@withContext 0

            val db = AppDatabase.getInstance(context)
            val repo = TransactionRepository(db)
            var count = 0
            val dateFormats = listOf(
                SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()),
                SimpleDateFormat("yyyy/MM/dd HH:mm:ss", Locale.getDefault()),
                SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()),
                SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault()),
            )

            for (line in lines.drop(1)) {
                val parts = parseCsvLine(line)
                if (parts.size <= maxOf(amountIdx, 0)) continue
                val amtStr = parts.getOrNull(amountIdx)?.replace("\"", "")?.trim() ?: continue
                val amount = amtStr.toDoubleOrNull() ?: continue
                if (amount <= 0) continue

                val merchant = if (merchantIdx >= 0 && merchantIdx < parts.size)
                    parts[merchantIdx].replace("\"", "").trim() else "导入"
                val isExpense = if (typeIdx >= 0 && typeIdx < parts.size) {
                    val t = parts[typeIdx].replace("\"", "").trim()
                    t.contains("支出") || t.contains("支") || t.contains("expense", ignoreCase = true)
                } else true

                var time = System.currentTimeMillis()
                if (timeIdx >= 0 && timeIdx < parts.size) {
                    val ts = parts[timeIdx].replace("\"", "").trim()
                    for (f in dateFormats) {
                        try { time = f.parse(ts)?.time ?: time; break } catch (_: Exception) {}
                    }
                }

                val catId = repo.let {
                    if (isExpense) db.categoryDao().getAll().let { cats ->
                        var best: Long? = null; var bestLen = 0
                        for (c in cats) {
                            val kws: List<String> = try {
                                Gson().fromJson(c.keywords, Array<String>::class.java).toList()
                            } catch (_: Exception) { emptyList() }
                            for (kw in kws) {
                                if (kw.isNotBlank() && merchant.contains(kw) && kw.length > bestLen) {
                                    best = c.id; bestLen = kw.length
                                }
                            }
                        }
                        best
                    } else null
                }

                val txn = TransactionEntity(
                    amount = amount, merchant = merchant,
                    type = if (isExpense) "expense" else "income",
                    categoryId = catId, transactionTime = time,
                )
                db.transactionDao().insert(txn)
                count++
            }
            count
        } catch (e: Exception) {
            e.printStackTrace()
            -1
        }
    }

    private fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        var inQuotes = false
        val current = StringBuilder()
        for (ch in line) {
            when {
                ch == '"' -> inQuotes = !inQuotes
                ch == ',' && !inQuotes -> { result.add(current.toString()); current.clear() }
                else -> current.append(ch)
            }
        }
        result.add(current.toString())
        return result
    }

    suspend fun importFromXlsx(context: Context, uri: Uri): Int = withContext(Dispatchers.IO) {
        try {
            val input = context.contentResolver.openInputStream(uri) ?: return@withContext 0
            // Read entire zip into memory to avoid stream consumption issues with XML parsing
            val zipBytes = input.readBytes()
            input.close()
            val zipIn = ZipInputStream(java.io.ByteArrayInputStream(zipBytes))
            val sharedStrings = mutableListOf<String>()

            // Read all zip entries into memory
            var sharedStrBytes: ByteArray? = null
            var sheetBytes: ByteArray? = null
            var entry = zipIn.nextEntry
            while (entry != null) {
                when {
                    entry.name == "xl/sharedStrings.xml" -> sharedStrBytes = zipIn.readBytes()
                    entry.name == "xl/worksheets/sheet1.xml" -> sheetBytes = zipIn.readBytes()
                }
                zipIn.closeEntry()
                entry = zipIn.nextEntry
            }
            zipIn.close()

            // Parse shared strings from byte array
            if (sharedStrBytes != null) {
                val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                    .parse(java.io.ByteArrayInputStream(sharedStrBytes))
                val siList = doc.getElementsByTagName("si")
                for (i in 0 until siList.length) {
                    val si = siList.item(i) as Element
                    val texts = si.getElementsByTagName("t")
                    val sb = StringBuilder()
                    for (j in 0 until texts.length) sb.append(texts.item(j).textContent)
                    sharedStrings.add(sb.toString())
                }
            }

            // Parse sheet from byte array
            if (sheetBytes == null) return@withContext 0
            val sheetDoc = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(java.io.ByteArrayInputStream(sheetBytes))
            val rows = sheetDoc.getElementsByTagName("row")
            if (rows.length == 0) return@withContext 0

            // Detect header columns
            var timeCol = -1; var typeCol = -1; var mchCol = -1
            var productCol = -1; var inoutCol = -1; var amountCol = -1
            val db = AppDatabase.getInstance(context)
            val cats = db.categoryDao().getAll()
            val gson = Gson()
            var count = 0
            var headerDone = false

            for (i in 0 until rows.length) {
                val row = rows.item(i) as Element
                val cells = row.getElementsByTagName("c")
                val vals = mutableListOf<String>()

                for (j in 0 until cells.length) {
                    val cell = cells.item(j) as Element
                    val v = cell.getElementsByTagName("v")
                    val value = if (v.length > 0) v.item(0).textContent else ""
                    val t = cell.getAttribute("t")
                    vals.add(if (t == "s" && value.isNotEmpty()) {
                        val idx = value.toIntOrNull() ?: 0
                        sharedStrings.getOrElse(idx) { "" }
                    } else value)
                }

                if (!headerDone) {
                    if (vals.any { it.contains("收/支") || it.contains("交易时间") }) {
                        timeCol = vals.indexOfFirst { it.contains("交易时间") }
                        typeCol = vals.indexOfFirst { it.contains("交易类型") }
                        mchCol = vals.indexOfFirst { it.contains("交易对方") }.let { if (it < 0) vals.indexOfFirst { v -> v.contains("对方") } else it }
                        productCol = vals.indexOfFirst { it.contains("商品") }
                        inoutCol = vals.indexOfFirst { it.contains("收/支") }
                        amountCol = vals.indexOfFirst { it.contains("金额") }
                        headerDone = true
                    }
                    continue
                }
                if (!headerDone || vals.size < 5) continue

                // Extract fields by detected columns
                val dateSerial = if (timeCol in vals.indices) vals[timeCol].toDoubleOrNull() else null
                val time = if (dateSerial != null) ((dateSerial - 25569) * 86400 * 1000).toLong() else System.currentTimeMillis()

                val typeStr = if (inoutCol in vals.indices) vals[inoutCol] else ""
                val isExpense = typeStr.contains("支出")

                val merchant = (if (mchCol in vals.indices) vals[mchCol] else if (mchCol + 1 in vals.indices) vals.getOrElse(2) { "" } else "").trim().ifBlank { "未知商户" }
                val product = if (productCol in vals.indices) vals[productCol] else ""

                val amtStr = if (amountCol in vals.indices) vals[amountCol] else ""
                val amount = amtStr.toDoubleOrNull() ?: continue
                if (amount <= 0) continue

                // Auto-classify using merchant + product
                val searchText = "$merchant $product"
                var bestCatId: Long? = null; var bestLen = 0
                for (c in cats) {
                    val kws: List<String> = try {
                        gson.fromJson(c.keywords, Array<String>::class.java).toList()
                    } catch (_: Exception) { emptyList() }
                    for (kw in kws) {
                        if (kw.isNotBlank() && searchText.contains(kw) && kw.length > bestLen) {
                            bestCatId = c.id; bestLen = kw.length
                        }
                    }
                }

                db.transactionDao().insert(TransactionEntity(
                    amount = amount, merchant = merchant,
                    type = if (isExpense) "expense" else "income",
                    categoryId = bestCatId, transactionTime = time,
                ))
                count++
            }
            count
        } catch (e: Exception) {
            e.printStackTrace()
            -1
        }
    }
}
