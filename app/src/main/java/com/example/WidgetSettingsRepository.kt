package com.example

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import android.graphics.Color
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "widget_settings")

object WidgetSettingsRepository {
    private val BG_COLOR = intPreferencesKey("bg_color")
    private val TEXT_COLOR = intPreferencesKey("text_color")
    private val WIDGET_TEXT = stringPreferencesKey("widget_text")
    private val CORNER_RADIUS = intPreferencesKey("corner_radius")
    private val SHOW_ICON = androidx.datastore.preferences.core.booleanPreferencesKey("show_icon")
    private val DYNAMIC_WIDGET_JSON = stringPreferencesKey("dynamic_widget_json")
    private val APP_THEME = stringPreferencesKey("app_theme")
    private val APP_BG_THEME = stringPreferencesKey("app_bg_theme")

    fun getBackgroundColor(context: Context): Flow<Int> = context.dataStore.data.map { it[BG_COLOR] ?: Color.parseColor("#121212") }
    fun getTextColor(context: Context): Flow<Int> = context.dataStore.data.map { it[TEXT_COLOR] ?: Color.WHITE }
    fun getWidgetText(context: Context): Flow<String> = context.dataStore.data.map { it[WIDGET_TEXT] ?: "Hello Widget" }
    fun getCornerRadius(context: Context): Flow<Int> = context.dataStore.data.map { it[CORNER_RADIUS] ?: 16 }
    fun getShowIcon(context: Context): Flow<Boolean> = context.dataStore.data.map { it[SHOW_ICON] ?: false }
    fun getDynamicWidgetJson(context: Context): Flow<String> = context.dataStore.data.map { it[DYNAMIC_WIDGET_JSON] ?: "" }
    fun getAppTheme(context: Context): Flow<String> = context.dataStore.data.map { it[APP_THEME] ?: "System Default" }
    fun getAppBgTheme(context: Context): Flow<String> = context.dataStore.data.map { it[APP_BG_THEME] ?: "Default" }

    suspend fun setBackgroundColor(context: Context, color: Int) {
        context.dataStore.edit { it[BG_COLOR] = color }
    }
    suspend fun setTextColor(context: Context, color: Int) {
        context.dataStore.edit { it[TEXT_COLOR] = color }
    }
    suspend fun setWidgetText(context: Context, text: String) {
        context.dataStore.edit { it[WIDGET_TEXT] = text }
    }
    suspend fun setCornerRadius(context: Context, radius: Int) {
        context.dataStore.edit { it[CORNER_RADIUS] = radius }
    }
    suspend fun setShowIcon(context: Context, show: Boolean) {
        context.dataStore.edit { it[SHOW_ICON] = show }
    }
    suspend fun setDynamicWidgetJson(context: Context, json: String) {
        context.dataStore.edit { it[DYNAMIC_WIDGET_JSON] = json }
    }
    suspend fun setAppTheme(context: Context, theme: String) {
        context.dataStore.edit { it[APP_THEME] = theme }
    }
    suspend fun setAppBgTheme(context: Context, theme: String) {
        context.dataStore.edit { it[APP_BG_THEME] = theme }
    }
}
