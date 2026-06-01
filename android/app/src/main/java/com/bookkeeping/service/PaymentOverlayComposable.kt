package com.bookkeeping.service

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentOverlay(
    preAmount: String,
    preMerchant: String,
    isIncome: Boolean,
    paymentMethod: String,
    onDone: () -> Unit,
    onDismiss: () -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val db = remember { AppDatabase.getInstance(ctx) }
    val txnRepo = remember { TransactionRepository(db) }
    var cats by remember { mutableStateOf<List<CategoryEntity>>(emptyList()) }
    var selectedCat by remember { mutableStateOf<CategoryEntity?>(null) }
    var note by remember { mutableStateOf("") }
    var expense by remember { mutableStateOf(!isIncome) }

    LaunchedEffect(Unit) { cats = db.categoryDao().getAll() }

    Box(
        modifier = Modifier.fillMaxSize().clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            onClick = { /* consume click */ },
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("确认记账", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = expense, onClick = { expense = true }, label = { Text("支出") })
                    FilterChip(selected = !expense, onClick = { expense = false }, label = { Text("收入") })
                }

                Spacer(Modifier.height(8.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Text(
                        "¥$preAmount",
                        fontSize = 36.sp, fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 16.dp).fillMaxWidth(),
                    )
                }

                if (preMerchant.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "${if (isIncome) "收入" else "支出"} · $preMerchant${if (paymentMethod.isNotEmpty()) " · $paymentMethod" else ""}",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Spacer(Modifier.height(8.dp))
                Text("分类", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(4.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(cats, key = { it.id }) { cat ->
                        val sel = selectedCat?.id == cat.id
                        FilterChip(
                            selected = sel,
                            onClick = { selectedCat = if (sel) null else cat },
                            label = { Text("${cat.icon} ${cat.name}") },
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = note, onValueChange = { note = it },
                    label = { Text("备注(可选)") },
                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                )

                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val amt = preAmount.toDoubleOrNull()
                            if (amt != null && amt > 0) {
                                scope.launch {
                                    txnRepo.insert(
                                        amount = amt, merchant = preMerchant.ifBlank { "手动记账" },
                                        categoryId = selectedCat?.id,
                                        type = if (expense) "expense" else "income",
                                        note = note,
                                    )
                                }
                                onDone()
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                    ) { Text("记一笔") }
                    OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(12.dp)) { Text("取消") }
                }
            }
        }
    }
}
