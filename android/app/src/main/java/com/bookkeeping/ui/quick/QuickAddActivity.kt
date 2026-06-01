package com.bookkeeping.ui.quick

import android.app.Activity
import android.os.Bundle
import android.view.WindowManager
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bookkeeping.data.local.AppDatabase
import com.bookkeeping.data.local.entity.CategoryEntity
import com.bookkeeping.data.repository.TransactionRepository
import kotlinx.coroutines.launch

class QuickAddActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
        )
        window.setBackgroundDrawableResource(android.R.color.transparent)

        val db = AppDatabase.getInstance(this)
        val txnRepo = TransactionRepository(db)
        val preAmount = intent.getStringExtra("amount") ?: ""
        val preMerchant = intent.getStringExtra("merchant") ?: ""

        setContentView(androidx.compose.ui.platform.ComposeView(this).apply {
            setContent {
                QuickAddDialog(
                    txnRepo = txnRepo,
                    db = db,
                    preAmount = preAmount,
                    preMerchant = preMerchant,
                    onDone = { finish() },
                )
            }
        })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuickAddDialog(
    txnRepo: TransactionRepository,
    db: AppDatabase,
    preAmount: String,
    preMerchant: String,
    onDone: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var cats by remember { mutableStateOf<List<CategoryEntity>>(emptyList()) }

    var amount by remember { mutableStateOf(preAmount) }
    var merchant by remember { mutableStateOf(preMerchant) }
    var selectedCat by remember { mutableStateOf<CategoryEntity?>(null) }
    var isExpense by remember { mutableStateOf(true) }
    var note by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        cats = db.categoryDao().getAll()
    }

    Surface(
        modifier = Modifier.fillMaxWidth().padding(24.dp),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp,
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                if (preAmount.isNotEmpty()) "确认记账" else "快速记账",
                fontSize = 20.sp, fontWeight = FontWeight.Bold,
            )

            Spacer(Modifier.height(4.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = isExpense, onClick = { isExpense = true }, label = { Text("支出") })
                FilterChip(selected = !isExpense, onClick = { isExpense = false }, label = { Text("收入") })
            }

            Spacer(Modifier.height(8.dp))

            // Amount — big and prominent
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
            ) {
                Text(
                    if (amount.isEmpty()) "0" else "¥$amount",
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 16.dp).fillMaxWidth(),
                )
            }

            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = merchant, onValueChange = { merchant = it },
                label = { Text("商户") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )

            Spacer(Modifier.height(8.dp))

            Text("分类", fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(4.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(cats, key = { it.id }) { cat ->
                    val selected = selectedCat?.id == cat.id
                    FilterChip(
                        selected = selected,
                        onClick = { selectedCat = if (selected) null else cat },
                        label = { Text("${cat.icon} ${cat.name}") },
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = note, onValueChange = { note = it },
                label = { Text("备注(可选)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )

            Spacer(Modifier.height(16.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val amt = amount.toDoubleOrNull()
                        if (amt != null && amt > 0) {
                            scope.launch {
                                txnRepo.insert(
                                    amount = amt,
                                    merchant = merchant.ifBlank { "手动记账" },
                                    categoryId = selectedCat?.id,
                                    type = if (isExpense) "expense" else "income",
                                    note = note,
                                )
                            }
                            onDone()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                ) { Text("记一笔", fontSize = 16.sp) }
                OutlinedButton(onClick = onDone, shape = RoundedCornerShape(12.dp)) { Text("取消") }
            }
        }
    }
}
