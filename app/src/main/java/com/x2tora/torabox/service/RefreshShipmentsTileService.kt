package com.x2tora.torabox.service

import android.os.Build
import android.os.Handler
import android.os.Looper
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.x2tora.torabox.R
import com.x2tora.torabox.data.ToraBoxRepository
import com.x2tora.torabox.model.StandardDeliveryPhase
import com.x2tora.torabox.worker.ShipmentSyncScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Quick Settings tile that enqueues an immediate expedited refresh of all active shipments.
 */
class RefreshShipmentsTileService : TileService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var resetRunnable: Runnable? = null

    override fun onStartListening() {
        super.onStartListening()
        updateTileState(
            state = Tile.STATE_INACTIVE,
            subtitle = getString(R.string.tile_refresh_subtitle_idle)
        )
        scope.launch {
            val activeCount = runCatching {
                ToraBoxRepository(applicationContext).load().shipments.count {
                    !it.isArchived && it.currentPhase != StandardDeliveryPhase.DELIVERED
                }
            }.getOrDefault(0)
            withContext(Dispatchers.Main) {
                updateTileState(
                    state = Tile.STATE_INACTIVE,
                    subtitle = if (activeCount > 0) {
                        getString(R.string.tile_refresh_subtitle_count, activeCount)
                    } else {
                        getString(R.string.tile_refresh_subtitle_idle)
                    }
                )
            }
        }
    }

    override fun onClick() {
        super.onClick()
        cancelPendingReset()
        updateTileState(
            state = Tile.STATE_ACTIVE,
            subtitle = getString(R.string.tile_refresh_subtitle_syncing)
        )
        runCatching {
            ShipmentSyncScheduler.triggerImmediateSync(applicationContext, expedited = true)
        }
        val reset = Runnable {
            updateTileState(
                state = Tile.STATE_INACTIVE,
                subtitle = getString(R.string.tile_refresh_subtitle_requested)
            )
        }
        resetRunnable = reset
        mainHandler.postDelayed(reset, RESET_DELAY_MS)
    }

    override fun onStopListening() {
        cancelPendingReset()
        super.onStopListening()
    }

    override fun onDestroy() {
        cancelPendingReset()
        scope.cancel()
        super.onDestroy()
    }

    private fun updateTileState(state: Int, subtitle: String) {
        val tile = qsTile ?: return
        tile.state = state
        tile.label = getString(R.string.tile_refresh_label)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = subtitle
        }
        tile.updateTile()
    }

    private fun cancelPendingReset() {
        resetRunnable?.let { mainHandler.removeCallbacks(it) }
        resetRunnable = null
    }

    companion object {
        private const val RESET_DELAY_MS = 2_000L
    }
}
