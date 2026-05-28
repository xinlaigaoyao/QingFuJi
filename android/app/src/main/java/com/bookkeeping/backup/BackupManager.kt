package com.bookkeeping.backup

import android.content.Context
import android.net.Uri
import com.bookkeeping.data.local.AppDatabase
import com.bookkeeping.data.model.BackupData
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.*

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
                accounts = kotlinx.coroutines.flow.first(db.accountDao().getAll()),
                books = kotlinx.coroutines.flow.first(db.bookDao().getAll()),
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
}
