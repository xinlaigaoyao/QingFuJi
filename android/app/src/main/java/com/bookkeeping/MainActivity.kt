package com.bookkeeping

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.bookkeeping.data.local.AppDatabase
import com.bookkeeping.ui.navigation.AppNavigation
import com.bookkeeping.ui.quick.QuickAddActivity
import com.bookkeeping.ui.theme.BookkeepingTheme

class MainActivity : ComponentActivity() {
    private val db by lazy { AppDatabase.getInstance(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            BookkeepingTheme {
                AppNavigation(db = db)
            }
        }

        handleIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.getBooleanExtra("quick_add", false) == true) {
            intent.removeExtra("quick_add")
            startActivity(Intent(this, QuickAddActivity::class.java))
        }
    }
}
