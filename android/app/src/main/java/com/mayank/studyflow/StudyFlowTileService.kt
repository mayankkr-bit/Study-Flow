package com.mayank.studyflow

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.mayank.studyflow.data.BlockerStore

/**
 * 1-tap Android Quick Settings Tile ("StudyFlow").
 * Pull down the notification shade and jump straight into a 25-minute Focus session from any screen.
 * Compatible with Android 7.0 (API 24) through Android 16 (API 36).
 */
class StudyFlowTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refreshTileState()
    }

    override fun onClick() {
        super.onClick()
        val intent = Intent(this, MainActivity::class.java).apply {
            action = MainActivity.ACTION_SHORTCUT_START_25M
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val pi = PendingIntent.getActivity(
                    this,
                    REQUEST_CODE_START_FOCUS,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                startActivityAndCollapse(pi)
            } else {
                @Suppress("DEPRECATION")
                startActivityAndCollapse(intent)
            }
        } catch (_: Throwable) {
            runCatching { startActivity(intent) }
        }
        refreshTileState()
    }

    private fun refreshTileState() {
        val tile = qsTile ?: return
        val (running, remainingMin) = BlockerStore.getFocusTimerStatus(this)
        tile.label = getString(R.string.tile_focus_label)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = if (running && remainingMin > 0) {
                "${remainingMin}m left"
            } else if (running) {
                "Focusing"
            } else {
                "Start 25m"
            }
        }
        tile.state = if (running) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        runCatching { tile.updateTile() }
    }

    companion object {
        private const val REQUEST_CODE_START_FOCUS = 4102
    }
}
