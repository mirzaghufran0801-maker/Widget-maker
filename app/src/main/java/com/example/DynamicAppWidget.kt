package com.example

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.Button
import androidx.glance.ButtonDefaults
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.appwidget.GlanceAppWidget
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
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import kotlinx.coroutines.runBlocking

class DynamicAppWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        var localSchemaJson = ""
        try {
            updateAppWidgetState(context, id) { prefs ->
                val key = stringPreferencesKey("dynamic_widget_json")
                localSchemaJson = prefs[key] ?: ""
                if (localSchemaJson.isEmpty()) {
                    localSchemaJson = WidgetSettingsRepository.getDynamicWidgetJson(context).first()
                    prefs[key] = localSchemaJson
                }
            }
        } catch (e: Exception) {
            // Safe fallback
        }

        provideContent {
            val prefs = currentState<androidx.datastore.preferences.core.Preferences>()
            val schemaJson = prefs[stringPreferencesKey("dynamic_widget_json")] ?: localSchemaJson

            val schema = try {
                if (schemaJson.isNotEmpty()) {
                    Json { ignoreUnknownKeys = true }.decodeFromString<WidgetSchema>(schemaJson)
                } else null
            } catch (e: Exception) {
                null
            }

            GlanceTheme {
                if (schema == null || schemaJson.isNullOrEmpty()) {
                    Column(
                        modifier = GlanceModifier.fillMaxSize().background(Color(0xFF1E1E1E)).padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "No widget generated yet. Please enter a prompt in the app to create one.",
                            style = TextStyle(color = ColorProvider(Color.White))
                        )
                    }
                } else {
                    RenderElement(schema.ui, initialState = schema.initialState)
                }
            }
        }
    }

    private fun safeParseColor(colorStr: String?, defaultColorStr: String): Int {
        if (colorStr.isNullOrBlank()) return android.graphics.Color.parseColor(defaultColorStr)
        return try {
            val validStr = if (!colorStr.startsWith("#")) "#$colorStr" else colorStr
            android.graphics.Color.parseColor(validStr)
        } catch (e: Exception) {
            android.graphics.Color.parseColor(defaultColorStr)
        }
    }

    @Composable
    fun RenderElement(element: UIElement, parentModifier: GlanceModifier = GlanceModifier, initialState: Map<String, String>) {
        var modifier: GlanceModifier = parentModifier
        element.backgroundColor?.let { modifier = modifier.background(Color(safeParseColor(it, "#00000000"))) }
        element.padding?.let { modifier = modifier.padding(it.dp) }
        element.cornerRadius?.let { modifier = modifier.cornerRadius(it.dp) }
        if (element.fillMaxWidth == true) modifier = modifier.fillMaxWidth()
        if (element.fillMaxHeight == true) modifier = modifier.fillMaxHeight()

        when (element.type) {
            "Column" -> {
                val horizontalAlign = when (element.horizontalAlignment) {
                    "Start" -> Alignment.Start
                    "End" -> Alignment.End
                    else -> Alignment.CenterHorizontally
                }
                val verticalAlign = when (element.verticalAlignment) {
                    "Top" -> Alignment.Top
                    "Bottom" -> Alignment.Bottom
                    else -> Alignment.CenterVertically
                }
                Column(modifier = modifier, horizontalAlignment = horizontalAlign, verticalAlignment = verticalAlign) {
                    element.children?.forEach { child -> 
                        var childMod: GlanceModifier = GlanceModifier
                        if (child.weight != null) childMod = childMod.defaultWeight()
                        RenderElement(child, childMod, initialState) 
                    }
                }
            }
            "Row" -> {
                val horizontalAlign = when (element.horizontalAlignment) {
                    "Start" -> Alignment.Start
                    "End" -> Alignment.End
                    else -> Alignment.CenterHorizontally
                }
                val verticalAlign = when (element.verticalAlignment) {
                    "Top" -> Alignment.Top
                    "Bottom" -> Alignment.Bottom
                    else -> Alignment.CenterVertically
                }
                Row(modifier = modifier, horizontalAlignment = horizontalAlign, verticalAlignment = verticalAlign) {
                    element.children?.forEach { child -> 
                        var childMod: GlanceModifier = GlanceModifier
                        if (child.weight != null) childMod = childMod.defaultWeight()
                        RenderElement(child, childMod, initialState) 
                    }
                }
            }
            "Text" -> {
                val stateText = if (element.bindText != null) {
                    val key = stringPreferencesKey(element.bindText)
                    currentState(key = key) ?: initialState[element.bindText] ?: ""
                } else {
                    element.text ?: ""
                }

                val style = TextStyle(
                    color = element.textColor?.let { ColorProvider(Color(safeParseColor(it, "#FFFFFF"))) }
                        ?: ColorProvider(Color.White),
                    fontSize = element.fontSize?.let { it.sp } ?: 14.sp
                )
                Text(text = stateText, modifier = modifier, style = style)
            }
            "Button" -> {
                Button(
                    text = element.text ?: "",
                    onClick = actionRunCallback<DynamicActionCallback>(
                        actionParametersOf(ActionParameters.Key<String>("action") to (element.action ?: ""))
                    ),
                    modifier = modifier,
                    colors = ButtonDefaults.buttonColors(
                        backgroundColor = ColorProvider(Color(safeParseColor(element.backgroundColor, "#333333"))),
                        contentColor = ColorProvider(Color(safeParseColor(element.textColor, "#FFFFFF")))
                    )
                )
            }
        }
    }
}

class DynamicActionCallback : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val actionStr = parameters[ActionParameters.Key<String>("action")] ?: return
        if (actionStr.isBlank()) return

        val parts = actionStr.split(":", limit = 3)
        val cmd = parts.getOrNull(0) ?: return
        val key = parts.getOrNull(1) ?: return
        val arg = parts.getOrNull(2)

        updateAppWidgetState(context, glanceId) { prefs ->
            val keyJson = stringPreferencesKey("dynamic_widget_json")
            var schemaJson = prefs[keyJson]
            if (schemaJson.isNullOrEmpty()) {
                schemaJson = WidgetSettingsRepository.getDynamicWidgetJson(context).first()
                prefs[keyJson] = schemaJson
            }
            val schema = try { 
                if (!schemaJson.isNullOrEmpty()) {
                    Json { ignoreUnknownKeys = true }.decodeFromString<WidgetSchema>(schemaJson)
                } else null
            } catch (e: Exception) { null }

            val prefKey = stringPreferencesKey(key)
            val initial = schema?.initialState?.get(key) ?: ""
            val state = prefs[prefKey] ?: initial

            when (cmd) {
                "APPEND" -> {
                    if (state == "0") prefs[prefKey] = arg ?: ""
                    else prefs[prefKey] = state + (arg ?: "")
                }
                "CLEAR" -> {
                    prefs[prefKey] = initial
                }
                "SET" -> {
                    prefs[prefKey] = arg ?: ""
                }
                "CALCULATE" -> {
                    try {
                        val result = evalMath(state)
                        // If it's a whole number, remove .0
                        val resStr = if (result % 1.0 == 0.0) result.toLong().toString() else result.toString()
                        prefs[prefKey] = resStr
                    } catch (e: Exception) {
                        prefs[prefKey] = "Error"
                    }
                }
            }
        }
        DynamicAppWidget().update(context, glanceId)
    }

    private fun evalMath(str: String): Double {
        return object : Any() {
            var pos = -1
            var ch = 0

            fun nextChar() {
                ch = if (++pos < str.length) str[pos].code else -1
            }

            fun eat(charToEat: Int): Boolean {
                while (ch == ' '.code) nextChar()
                if (ch == charToEat) {
                    nextChar()
                    return true
                }
                return false
            }

            fun parse(): Double {
                nextChar()
                val x = parseExpression()
                if (pos < str.length) throw RuntimeException("Unexpected: " + ch.toChar())
                return x
            }

            fun parseExpression(): Double {
                var x = parseTerm()
                while (true) {
                    if (eat('+'.code)) x += parseTerm()
                    else if (eat('-'.code)) x -= parseTerm()
                    else return x
                }
            }

            fun parseTerm(): Double {
                var x = parseFactor()
                while (true) {
                    if (eat('*'.code)) x *= parseFactor()
                    else if (eat('/'.code)) x /= parseFactor()
                    else return x
                }
            }

            fun parseFactor(): Double {
                if (eat('+'.code)) return parseFactor()
                if (eat('-'.code)) return -parseFactor()
                var x: Double
                val startPos = this.pos
                if (eat('('.code)) {
                    x = parseExpression()
                    eat(')'.code)
                } else if (ch >= '0'.code && ch <= '9'.code || ch == '.'.code) {
                    while (ch >= '0'.code && ch <= '9'.code || ch == '.'.code) nextChar()
                    x = str.substring(startPos, this.pos).toDouble()
                } else {
                    throw RuntimeException("Unexpected: " + ch.toChar())
                }
                return x
            }
        }.parse()
    }
}
