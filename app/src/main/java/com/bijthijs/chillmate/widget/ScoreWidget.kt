package com.bijthijs.chillmate.widget

import android.content.Context
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bijthijs.chillmate.ChillMateApplication
import com.bijthijs.chillmate.data.AppPrefs
import com.bijthijs.chillmate.domain.DailyRecoveryScore
import kotlinx.coroutines.flow.first

/**
 * Score-only home-screen widget. Shows the persisted daily recovery score —
 * no substance names, no timers, nothing sensitive. It refreshes only when the
 * app itself runs (MainActivity triggers an update); there is no background
 * work, in line with the no-background-timers constraint.
 */
class ScoreWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as ChillMateApplication
        val score = app.prefs
            .longFlow(AppPrefs.Keys.lastDailyRecoveryScore, 42L)
            .first()
            .toInt()

        provideContent {
            GlanceTheme {
                Column(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(Color(0xFF10131F))
                        .cornerRadius(20.dp)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "${DailyRecoveryScore.emojiFor(score)} $score",
                        style = TextStyle(
                            color = ColorProvider(Color.White),
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = DailyRecoveryScore.labelFor(score),
                        style = TextStyle(
                            color = ColorProvider(Color(0xB3FFFFFF)),
                            fontSize = 12.sp
                        )
                    )
                }
            }
        }
    }
}

class ScoreWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ScoreWidget()
}
