package com.bookkeeping

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.bookkeeping.data.local.AppDatabase
import com.bookkeeping.ui.screens.HomeScreen
import com.bookkeeping.ui.theme.BookkeepingTheme
import kotlinx.coroutines.*

class MainActivity : ComponentActivity() {
    private val db by lazy { AppDatabase.getInstance(this) }
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val confirmId = intent.getLongExtra("confirm_id", -1L)

        setContent {
            BookkeepingTheme {
                HomeScreen(db = db)
            }
        }

        if (confirmId >= 0) {
            scope.launch {
                // 用户点击了"记录"通知按钮，确认这笔交易有效
            }
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
