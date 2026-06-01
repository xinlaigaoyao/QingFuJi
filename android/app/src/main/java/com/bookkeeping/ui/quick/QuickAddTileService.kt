package com.bookkeeping.ui.quick

import android.content.Intent
import android.os.Build
import android.service.quicksettings.TileService
import android.util.Log
import androidx.annotation.RequiresApi

@RequiresApi(Build.VERSION_CODES.N)
class QuickAddTileService : TileService() {
    override fun onClick() {
        try {
            startActivityAndCollapse(Intent(this, QuickAddActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        } catch (e: Exception) {
            Log.e("QuickAddTile", "Direct launch failed, trying PendingIntent", e)
            try {
                val pi = android.app.PendingIntent.getActivity(
                    this, 0,
                    Intent(this, QuickAddActivity::class.java).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) },
                    android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT,
                )
                pi.send()
            } catch (e2: Exception) {
                Log.e("QuickAddTile", "All approaches failed", e2)
            }
        }
    }
}
