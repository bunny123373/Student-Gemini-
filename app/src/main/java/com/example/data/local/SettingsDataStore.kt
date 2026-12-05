package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AppSettings
import com.example.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "balu_tools_settings")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("language")
        // Reuse existing preference keys so previously saved xKiro settings persist smoothly.
        val XKIRO_MODEL = stringPreferencesKey("custom_model")
        val XKIRO_API_KEY = stringPreferencesKey("custom_api_key")
        val REQUEST_TIMEOUT = intPreferencesKey("request_timeout_seconds")
        val DEFAULT_IMAGE_QUALITY = intPreferencesKey("default_image_quality")
        val DAILY_USAGE_COUNT = intPreferencesKey("daily_usage_count")
        val DAILY_USAGE_DATE = stringPreferencesKey("daily_usage_date")
        val STUDENT_MODE_ENABLED = booleanPreferencesKey("student_mode_enabled")
        val STUDENT_DEPARTMENT = stringPreferencesKey("student_department")
        val STUDENT_SEMESTER = stringPreferencesKey("student_semester")
    }

    private fun todayKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        val savedDate = prefs[Keys.DAILY_USAGE_DATE] ?: ""
        val usageCount = if (savedDate == todayKey()) prefs[Keys.DAILY_USAGE_COUNT] ?: 0 else 0
        val savedModel = prefs[Keys.XKIRO_MODEL]?.trim().orEmpty()
        val legacyNonFreeModels = setOf(
            "gpt-4o-mini",
            "deepseek/deepseek-v4-flash",
            "deepseek/deepseek-v4-pro",
            "openai/gpt-5.6-sol",
            "qwen/qwen3-coder"
        )
        val normalizedModel = if (savedModel.isBlank() || savedModel in legacyNonFreeModels) {
            "deepseek/deepseek-v4.1-flash:free"
        } else {
            savedModel
        }

        AppSettings(
            themeMode = runCatching {
                ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name)
            }.getOrDefault(ThemeMode.SYSTEM),
            language = prefs[Keys.LANGUAGE] ?: "English",
            xkiroModel = normalizedModel,
            xkiroApiKey = prefs[Keys.XKIRO_API_KEY] ?: "",
            requestTimeoutSeconds = (prefs[Keys.REQUEST_TIMEOUT] ?: 45).coerceIn(15, 90),
            defaultImageQuality = (prefs[Keys.DEFAULT_IMAGE_QUALITY] ?: 82).coerceIn(20, 100),
            dailyAiRequestsUsed = usageCount,
            dailyAiRequestLimit = 200,
            studentModeEnabled = prefs[Keys.STUDENT_MODE_ENABLED] ?: false,
            studentDepartment = prefs[Keys.STUDENT_DEPARTMENT] ?: "CSE",
            studentSemester = prefs[Keys.STUDENT_SEMESTER] ?: ""
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLanguage(language: String) {
        context.settingsDataStore.edit { it[Keys.LANGUAGE] = language }
    }

    suspend fun setXkiroModel(model: String) {
        context.settingsDataStore.edit { it[Keys.XKIRO_MODEL] = model.trim() }
    }

    suspend fun setXkiroApiKey(key: String) {
        context.settingsDataStore.edit { it[Keys.XKIRO_API_KEY] = key.trim() }
    }

    suspend fun setRequestTimeoutSeconds(seconds: Int) {
        context.settingsDataStore.edit { it[Keys.REQUEST_TIMEOUT] = seconds.coerceIn(15, 90) }
    }

    suspend fun setDefaultImageQuality(quality: Int) {
        context.settingsDataStore.edit { it[Keys.DEFAULT_IMAGE_QUALITY] = quality.coerceIn(20, 100) }
    }

    suspend fun incrementDailyUsage() {
        val today = todayKey()
        context.settingsDataStore.edit { prefs ->
            val current = if (prefs[Keys.DAILY_USAGE_DATE] == today) {
                prefs[Keys.DAILY_USAGE_COUNT] ?: 0
            } else {
                0
            }
            prefs[Keys.DAILY_USAGE_DATE] = today
            prefs[Keys.DAILY_USAGE_COUNT] = current + 1
        }
    }

    suspend fun resetDailyUsage() {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.DAILY_USAGE_DATE] = todayKey()
            prefs[Keys.DAILY_USAGE_COUNT] = 0
        }
    }

    suspend fun setStudentModeEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.STUDENT_MODE_ENABLED] = enabled }
    }

    suspend fun setStudentDepartment(departmentCode: String) {
        context.settingsDataStore.edit { it[Keys.STUDENT_DEPARTMENT] = departmentCode }
    }

    suspend fun setStudentSemester(semester: String) {
        context.settingsDataStore.edit { it[Keys.STUDENT_SEMESTER] = semester.trim() }
    }
}
