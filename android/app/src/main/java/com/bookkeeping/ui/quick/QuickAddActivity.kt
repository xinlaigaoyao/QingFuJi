package com.bookkeeping.ui.quick

import android.app.Activity
import android.os.Bundle
import android.view.WindowManager
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bookkeeping.data.local.AppDatabase
import com.bookkeeping.data.repository.TransactionRepository
import kotlinx.coroutines.launch

class QuickAddActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT
        )
        window.setBackgroundDrawableResource(android.R.color.transparent)

        val db = AppDatabase.getInstance(this)
        val txnRepo = TransactionRepository(db)

        setContentView(androidx.compose.ui.platform.ComposeView(this).apply {
            setContent {
                QuickAddDialog(txnRepo = txnRepo, onDone = { finish() })
            }
        })
    }
}

@Composable
private fun QuickAddDialog(txnRepo: TransactionRepository, onDone: () -> Unit) {
    val scope = rememberCoroutineScope()
    var amount by remember { mutableStateOf("") }
    var merchant by remember { mutableStateOf("") }

    Surface(
        modifier = Modifier.fillMaxWidth().padding(32.dp),
        shape = MaterialTheme.shapes.extraLarge,
        tonalElevation = 8.dp,
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text("快速记账", fontSize = 18.sp)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(amount, { amount = it }, label = { Text("金额") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(merchant, { merchant = it }, label = { Text("商户") })
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    val amt = amount.toDoubleOrNull()
                    if (amt != null) {
                        scope.launch {
                            txnRepo.insert(amt, merchant.ifBlank { "快速记账" })
                        }
                        onDone()
                    }
                }, modifier = Modifier.weight(1f)) { Text("记一笔") }
                OutlinedButton(onClick = onDone) { Text("取消") }
            }
        }
    }
}
