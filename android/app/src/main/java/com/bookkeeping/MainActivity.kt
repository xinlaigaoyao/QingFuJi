package com.bookkeeping

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.bookkeeping.data.local.AppDatabase
import com.bookkeeping.ui.navigation.AppNavigation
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
    }
}
