package com.bijthijs.chillmate.wear

import android.content.Context
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.tasks.await

/** Watch → phone messaging plus a pull of the latest snapshot on app open. */
object PhoneLink {

    /** Sends an action to the phone; false when no phone is reachable. */
    suspend fun send(context: Context, action: ActionPayload): Boolean = runCatching {
        val nodes = Wearable.getNodeClient(context).connectedNodes.await()
        if (nodes.isEmpty()) return false
        val bytes = action.encode()
        for (node in nodes) {
            Wearable.getMessageClient(context)
                .sendMessage(node.id, WearStateCache.ACTION_PATH, bytes).await()
        }
        true
    }.getOrDefault(false)

    /**
     * Reads the current state item straight from the Data Layer — covers the
     * case where the snapshot arrived before this app was first opened.
     */
    suspend fun pullSnapshot(context: Context) {
        runCatching {
            val items = Wearable.getDataClient(context).dataItems.await()
            try {
                for (item in items) {
                    if (item.uri.path != WearStateCache.STATE_PATH) continue
                    val raw = DataMapItem.fromDataItem(item)
                        .dataMap.getString(WearStateCache.KEY_JSON) ?: continue
                    WearStateCache.update(context, raw)
                }
            } finally {
                items.release()
            }
        }
        // Ask the phone for a fresh push too (no-op if unreachable).
        send(context, ActionPayload(type = "refresh"))
    }
}
