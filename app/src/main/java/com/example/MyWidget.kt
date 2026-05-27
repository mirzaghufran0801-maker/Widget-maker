package com.example

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class MyWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val bgColor = WidgetSettingsRepository.getBackgroundColor(context).first()
        val textColor = WidgetSettingsRepository.getTextColor(context).first()
        val textStr = WidgetSettingsRepository.getWidgetText(context).first()
        val radius = WidgetSettingsRepository.getCornerRadius(context).first()
        val showIcon = WidgetSettingsRepository.getShowIcon(context).first()

        provideContent {
            GlanceTheme {
                Box(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(Color(bgColor))
                        .cornerRadius(radius.dp)
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.glance.layout.Row(
                        verticalAlignment = Alignment.Vertical.CenterVertically
                    ) {
                        if (showIcon) {
                            androidx.glance.Image(
                                provider = androidx.glance.ImageProvider(R.drawable.ic_launcher_foreground),
                                contentDescription = "Widget Icon",
                                modifier = GlanceModifier.size(24.dp).padding(end = 8.dp),
                                colorFilter = androidx.glance.ColorFilter.tint(ColorProvider(Color(textColor)))
                            )
                        }
                        Text(
                            text = textStr,
                            style = TextStyle(color = ColorProvider(Color(textColor)))
                        )
                    }
                }
            }
        }
    }
}

class MyWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MyWidget()
}
