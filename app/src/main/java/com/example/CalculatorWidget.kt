package com.example

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.Button
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.text.FontWeight
import kotlinx.coroutines.flow.first
import androidx.compose.ui.unit.sp

val displayKey = stringPreferencesKey("display_text")

class CalculatorWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val bgColor = WidgetSettingsRepository.getBackgroundColor(context).first()
        val textColor = WidgetSettingsRepository.getTextColor(context).first()
        val radius = WidgetSettingsRepository.getCornerRadius(context).first()

        provideContent {
            GlanceTheme {
                val display = currentState(key = displayKey) ?: "0"

                Column(
                    modifier = GlanceModifier.fillMaxSize()
                        .background(Color(bgColor))
                        .cornerRadius(radius.dp)
                        .padding(16.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = display,
                        style = TextStyle(color = ColorProvider(Color(textColor)), fontWeight = FontWeight.Bold, fontSize = 32.sp),
                        modifier = GlanceModifier.padding(bottom = 16.dp)
                    )

                    val buttons = listOf(
                        listOf("7", "8", "9", "/"),
                        listOf("4", "5", "6", "*"),
                        listOf("1", "2", "3", "-"),
                        listOf("C", "0", "=", "+")
                    )

                    buttons.forEach { row ->
                        Row(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
                            row.forEach { btn ->
                                Button(
                                    text = btn,
                                    onClick = actionRunCallback<CalculatorAction>(
                                        actionParametersOf(ActionParameters.Key<String>("btn") to btn)
                                    ),
                                    colors = androidx.glance.ButtonDefaults.buttonColors(
                                        backgroundColor = ColorProvider(Color(textColor).copy(alpha = 0.2f)),
                                        contentColor = ColorProvider(Color(textColor))
                                    ),
                                    modifier = GlanceModifier.defaultWeight().fillMaxSize().padding(4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

class CalculatorAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val btn = parameters[ActionParameters.Key<String>("btn")] ?: return
        updateAppWidgetState(context, glanceId) { prefs ->
            val current = prefs[displayKey] ?: "0"
            if (btn == "C") {
                prefs[displayKey] = "0"
            } else if (btn == "=") {
                // simple evaluate (not fully robust, just for demo)
                try {
                    val parts = current.split(Regex("(?<=[-+*/])|(?=[-+*/])"))
                    if (parts.size == 3) {
                        val a = parts[0].toFloat()
                        val b = parts[2].toFloat()
                        val res = when (parts[1]) {
                            "+" -> a + b
                            "-" -> a - b
                            "*" -> a * b
                            "/" -> a / b
                            else -> a
                        }
                        prefs[displayKey] = res.toString()
                    }
                } catch (e: Exception) {
                    prefs[displayKey] = "Err"
                }
            } else if (listOf("+", "-", "*", "/").contains(btn)) {
                if (!listOf("+", "-", "*", "/").any { current.contains(it) }) {
                    prefs[displayKey] = current + btn
                }
            } else {
                if (current == "0") prefs[displayKey] = btn
                else prefs[displayKey] = current + btn
            }
        }
        CalculatorWidget().update(context, glanceId)
    }
}

class CalculatorWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CalculatorWidget()
}
