package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.jarvisDataStore: DataStore<Preferences> by preferencesDataStore(name = "jarvis_preferences")

enum class AppLanguage(val code: String, val label: String) {
    AUTO("AUTO", "Auto (EN / हिंदी)"),
    ENGLISH("EN", "English"),
    HINDI("HI", "हिंदी (Hindi)")
}

enum class AssistantMood(val label: String, val hindiLabel: String) {
    FOCUSED("Focused", "एकाग्र"),
    ENERGIZED("Energized", "ऊर्जावान"),
    CALM("Calm", "शांत"),
    INSPIRED("Inspired", "प्रेरित"),
    TIRED("Rest Mode", "आराम मोड")
}

data class JarvisSettings(
    val userName: String = "Sir",
    val language: AppLanguage = AppLanguage.AUTO,
    val autoSpeak: Boolean = true,
    val speechRate: Float = 1.0f,
    val voicePitch: Float = 1.08f,
    val wakeWordMode: Boolean = false,
    val saveChatHistory: Boolean = true,
    val weatherCity: String = "New Delhi",
    val weatherLat: Double = 28.6139,
    val weatherLon: Double = 77.2090,
    val useLocationForWeather: Boolean = true,
    val currentMood: AssistantMood = AssistantMood.FOCUSED,
    val useOfflineHologramAvatar: Boolean = false
)

class JarvisPreferencesRepository(private val context: Context) {

    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val LANGUAGE = stringPreferencesKey("language")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val VOICE_PITCH = floatPreferencesKey("voice_pitch")
        val WAKE_WORD_MODE = booleanPreferencesKey("wake_word_mode")
        val SAVE_CHAT_HISTORY = booleanPreferencesKey("save_chat_history")
        val WEATHER_CITY = stringPreferencesKey("weather_city")
        val WEATHER_LAT = doublePreferencesKey("weather_lat")
        val WEATHER_LON = doublePreferencesKey("weather_lon")
        val USE_LOCATION_WEATHER = booleanPreferencesKey("use_location_weather")
        val CURRENT_MOOD = stringPreferencesKey("current_mood")
        val OFFLINE_HOLOGRAM = booleanPreferencesKey("offline_hologram")
    }

    val settingsFlow: Flow<JarvisSettings> = context.jarvisDataStore.data.map { prefs ->
        JarvisSettings(
            userName = prefs[Keys.USER_NAME]?.takeIf { it.isNotBlank() } ?: "Sir",
            language = AppLanguage.entries.firstOrNull { it.code == prefs[Keys.LANGUAGE] } ?: AppLanguage.AUTO,
            autoSpeak = prefs[Keys.AUTO_SPEAK] ?: true,
            speechRate = prefs[Keys.SPEECH_RATE] ?: 1.0f,
            voicePitch = prefs[Keys.VOICE_PITCH] ?: 1.08f,
            wakeWordMode = prefs[Keys.WAKE_WORD_MODE] ?: false,
            saveChatHistory = prefs[Keys.SAVE_CHAT_HISTORY] ?: true,
            weatherCity = prefs[Keys.WEATHER_CITY] ?: "New Delhi",
            weatherLat = prefs[Keys.WEATHER_LAT] ?: 28.6139,
            weatherLon = prefs[Keys.WEATHER_LON] ?: 77.2090,
            useLocationForWeather = prefs[Keys.USE_LOCATION_WEATHER] ?: true,
            currentMood = AssistantMood.entries.firstOrNull { it.name == prefs[Keys.CURRENT_MOOD] }
                ?: AssistantMood.FOCUSED,
            useOfflineHologramAvatar = prefs[Keys.OFFLINE_HOLOGRAM] ?: false
        )
    }

    suspend fun updateUserName(name: String) {
        context.jarvisDataStore.edit { it[Keys.USER_NAME] = name.trim().ifBlank { "Sir" } }
    }

    suspend fun updateLanguage(language: AppLanguage) {
        context.jarvisDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun updateAutoSpeak(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.AUTO_SPEAK] = enabled }
    }

    suspend fun updateVoiceTuning(rate: Float, pitch: Float) {
        context.jarvisDataStore.edit {
            it[Keys.SPEECH_RATE] = rate.coerceIn(0.6f, 1.6f)
            it[Keys.VOICE_PITCH] = pitch.coerceIn(0.7f, 1.5f)
        }
    }

    suspend fun updateWakeWordMode(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.WAKE_WORD_MODE] = enabled }
    }

    suspend fun updateSaveChatHistory(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.SAVE_CHAT_HISTORY] = enabled }
    }

    suspend fun updateWeatherLocation(city: String, lat: Double, lon: Double) {
        context.jarvisDataStore.edit {
            it[Keys.WEATHER_CITY] = city
            it[Keys.WEATHER_LAT] = lat
            it[Keys.WEATHER_LON] = lon
        }
    }

    suspend fun updateUseLocationWeather(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.USE_LOCATION_WEATHER] = enabled }
    }

    suspend fun updateMood(mood: AssistantMood) {
        context.jarvisDataStore.edit { it[Keys.CURRENT_MOOD] = mood.name }
    }

    suspend fun updateOfflineHologramAvatar(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.OFFLINE_HOLOGRAM] = enabled }
    }
}
