package com.bijthijs.chillmate.wear

import androidx.wear.tiles.TileService
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.WearableListenerService

/**
 * Caches every phone snapshot locally and refreshes the tile. Bound by Play
 * services only while a data item arrives — no polling, no background work.
 */
class WearDataListenerService : WearableListenerService() {

    override fun onDataChanged(events: DataEventBuffer) {
        for (event in events) {
            if (event.type != DataEvent.TYPE_CHANGED) continue
            val item = event.dataItem
            if (item.uri.path != WearStateCache.STATE_PATH) continue
            val raw = runCatching {
                DataMapItem.fromDataItem(item).dataMap.getString(WearStateCache.KEY_JSON)
            }.getOrNull() ?: continue
            WearStateCache.update(applicationContext, raw)
            TileService.getUpdater(applicationContext)
                .requestUpdate(ScoreTileService::class.java)
        }
    }
}
