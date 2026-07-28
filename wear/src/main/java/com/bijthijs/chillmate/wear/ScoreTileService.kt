package com.bijthijs.chillmate.wear

import androidx.compose.ui.graphics.toArgb
import androidx.concurrent.futures.CallbackToFutureAdapter
import androidx.wear.protolayout.ActionBuilders
import androidx.wear.protolayout.ColorBuilders.argb
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.ModifiersBuilders
import androidx.wear.protolayout.ResourceBuilders
import androidx.wear.protolayout.TimelineBuilders
import androidx.wear.protolayout.material.CircularProgressIndicator
import androidx.wear.protolayout.material.ProgressIndicatorColors
import androidx.wear.protolayout.material.Text
import androidx.wear.protolayout.material.Typography
import androidx.wear.protolayout.material.layouts.EdgeContentLayout
import androidx.wear.tiles.RequestBuilders
import androidx.wear.tiles.TileBuilders
import androidx.wear.tiles.TileService
import com.google.common.util.concurrent.ListenableFuture

/**
 * Recovery-score tile. Renders purely from the locally cached snapshot —
 * it never fetches anything itself; the data listener service refreshes it
 * whenever the phone pushes new state.
 */
class ScoreTileService : TileService() {

    override fun onTileRequest(
        requestParams: RequestBuilders.TileRequest
    ): ListenableFuture<TileBuilders.Tile> =
        CallbackToFutureAdapter.getFuture { completer ->
            completer.set(buildTile(requestParams))
            "score-tile"
        }

    override fun onTileResourcesRequest(
        requestParams: RequestBuilders.ResourcesRequest
    ): ListenableFuture<ResourceBuilders.Resources> =
        CallbackToFutureAdapter.getFuture { completer ->
            completer.set(ResourceBuilders.Resources.Builder().setVersion("1").build())
            "score-tile-resources"
        }

    private fun buildTile(requestParams: RequestBuilders.TileRequest): TileBuilders.Tile {
        val state = WearStateCache.load(this)
        val lang = state?.language ?: "en"
        val score = state?.score ?: 88
        val scoreColor = WearColors.forScore(score)
        val now = System.currentTimeMillis()

        val openApp = ModifiersBuilders.Clickable.Builder()
            .setId("open")
            .setOnClick(
                ActionBuilders.LaunchAction.Builder()
                    .setAndroidActivity(
                        ActionBuilders.AndroidActivity.Builder()
                            .setPackageName(packageName)
                            .setClassName(WearMainActivity::class.java.name)
                            .build()
                    )
                    .build()
            )
            .build()

        val nextTimer = state?.timers
            ?.filter { it.endsAt > now }
            ?.minByOrNull { it.endsAt }
        val bottomLine = when {
            nextTimer != null -> {
                val minutes = ((nextTimer.endsAt - now) / 60_000).coerceAtLeast(1)
                val h = minutes / 60
                val m = minutes % 60
                "${nextTimer.substance} · " + if (h > 0) "$h h $m m" else "$m m"
            }
            (state?.streakDays ?: 0) > 0 ->
                "🌱 ${state?.streakDays} ${WearStrings.t("day streak", lang)}"
            else -> WearStrings.t("Recovery score", lang)
        }

        val layout = EdgeContentLayout.Builder(requestParams.deviceConfiguration)
            .setEdgeContent(
                CircularProgressIndicator.Builder()
                    .setProgress(score / 100f)
                    .setCircularProgressIndicatorColors(
                        ProgressIndicatorColors(
                            argb(scoreColor.toArgb()),
                            argb(WearColors.surface.toArgb())
                        )
                    )
                    .build()
            )
            .setContent(
                Text.Builder(this, "$score")
                    .setTypography(Typography.TYPOGRAPHY_DISPLAY1)
                    .setColor(argb(WearColors.text.toArgb()))
                    .build()
            )
            .setPrimaryLabelTextContent(
                Text.Builder(this, WearStrings.t(state?.scoreLabel ?: "steady", lang))
                    .setTypography(Typography.TYPOGRAPHY_CAPTION1)
                    .setColor(argb(scoreColor.toArgb()))
                    .build()
            )
            .setSecondaryLabelTextContent(
                Text.Builder(this, bottomLine)
                    .setTypography(Typography.TYPOGRAPHY_CAPTION2)
                    .setColor(argb(WearColors.secondaryText.toArgb()))
                    .build()
            )
            .build()

        val root = LayoutElementBuilders.Box.Builder()
            .setModifiers(
                ModifiersBuilders.Modifiers.Builder().setClickable(openApp).build()
            )
            .addContent(layout)
            .build()

        return TileBuilders.Tile.Builder()
            .setResourcesVersion("1")
            // Re-render at most every 15 min while visible so the "next timer"
            // line doesn't go stale; data pushes refresh it immediately anyway.
            .setFreshnessIntervalMillis(15 * 60_000L)
            .setTileTimeline(
                TimelineBuilders.Timeline.fromLayoutElement(root)
            )
            .build()
    }
}
