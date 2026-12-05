package com.forge.workout.preferences

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStoreFile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class WeightUnit(val symbol: String) {
    KG("kg"), LB("lb");
    fun fromKg(value: Double): Double = if (this == LB) value * 2.2046226218 else value
    fun toKg(value: Double): Double = if (this == LB) value / 2.2046226218 else value
}
data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val weightUnit: WeightUnit = WeightUnit.KG,
    val restSeconds: Int = 90,
    val confirmDeletion: Boolean = true
)

internal data class UpdatePreferences(
    val lastCheckAt: Long?,
    val dismissedVersion: String?,
    val dismissedAt: Long?,
    val skippedVersion: String?
)

internal enum class RestNotificationPromptState { UNSEEN, OFFERED, RUNTIME_HANDLED }

class PreferencesRepository(context: Context, name: String = "forge_preferences") {
    private val store = PreferenceDataStoreFactory.create(produceFile = { context.applicationContext.preferencesDataStoreFile(name) })
    private val theme = stringPreferencesKey("theme")
    private val unit = stringPreferencesKey("weight_unit")
    private val rest = intPreferencesKey("rest_seconds")
    private val confirmation = booleanPreferencesKey("confirm_deletion")
    // Device-local update consent and bookkeeping stay outside portable UserPreferences.
    private val automaticUpdates = booleanPreferencesKey("automatic_update_checks")
    internal val automaticUpdateChecks: Flow<Boolean> = store.data.map { it[automaticUpdates] ?: true }
        .catch { failure -> if (failure is IOException) emit(false) else throw failure }

    internal suspend fun setAutomaticUpdateChecks(enabled: Boolean) {
        store.edit { it[automaticUpdates] = enabled }
    }
    private val updateCheckAt = longPreferencesKey("update_check_at")
    private val updateDismissed = stringPreferencesKey("update_dismissed")
    private val updateDismissedAt = longPreferencesKey("update_dismissed_at")
    private val updateSkipped = stringPreferencesKey("update_skipped")
    // This decision belongs to the current device. A portable restore must not reset it.
    private val restNotificationPromptKey = stringPreferencesKey("rest_notification_prompt")
    internal val restNotificationPrompt: Flow<RestNotificationPromptState> = store.data
        .map { values ->
            val remembered = values[restNotificationPromptKey]
            if (remembered == null) RestNotificationPromptState.UNSEEN
            else RestNotificationPromptState.entries.firstOrNull { it.name == remembered }
                ?: RestNotificationPromptState.RUNTIME_HANDLED
        }.catch { failure ->
            if (failure is IOException) emit(RestNotificationPromptState.RUNTIME_HANDLED) else throw failure
        }
    val preferences: Flow<UserPreferences> = store.data.catch {
        if (it is IOException) emit(emptyPreferences()) else throw it
    }.map { values ->
        UserPreferences(
            ThemeMode.entries.firstOrNull { it.name == values[theme] } ?: ThemeMode.SYSTEM,
            WeightUnit.entries.firstOrNull { it.name == values[unit] } ?: WeightUnit.KG,
            values[rest]?.takeIf { it in REST_PRESETS } ?: 90,
            values[confirmation] ?: true
        )
    }
    suspend fun setTheme(value: ThemeMode) { store.edit { it[theme] = value.name } }
    suspend fun setUnit(value: WeightUnit) { store.edit { it[unit] = value.name } }
    suspend fun setRest(value: Int) { require(value in REST_PRESETS); store.edit { it[rest] = value } }
    suspend fun setConfirmation(value: Boolean) { store.edit { it[confirmation] = value } }

    internal suspend fun claimRestNotificationOffer(): Boolean {
        var claimed = false
        store.edit {
            if (it[restNotificationPromptKey] == null) {
                it[restNotificationPromptKey] = RestNotificationPromptState.OFFERED.name
                claimed = true
            }
        }
        return claimed
    }

    internal suspend fun markRestNotificationRuntimeHandled() {
        store.edit { it[restNotificationPromptKey] = RestNotificationPromptState.RUNTIME_HANDLED.name }
    }

    internal suspend fun readUpdatePreferences(): UpdatePreferences {
        val values = store.data.first()
        return UpdatePreferences(values[updateCheckAt], values[updateDismissed], values[updateDismissedAt], values[updateSkipped])
    }

    internal suspend fun recordUpdateCheck(now: Long, minimumInterval: Long = 0, automatic: Boolean = false): Boolean {
        var reserved = false
        store.edit {
            if (automatic && it[automaticUpdates] == false) return@edit
            val previous = it[updateCheckAt]
            if (previous == null || previous !in 0..now || now - previous >= minimumInterval) {
                it[updateCheckAt] = now
                reserved = true
            }
        }
        return reserved
    }

    internal suspend fun dismissUpdate(version: String, now: Long, skip: Boolean) {
        store.edit {
            if (skip) {
                it[updateSkipped] = version
            } else {
                it[updateDismissed] = version
                it[updateDismissedAt] = now
            }
        }
    }
    suspend fun replace(values: UserPreferences) {
        require(values.restSeconds in REST_PRESETS)
        store.edit {
            it[theme] = values.themeMode.name
            it[unit] = values.weightUnit.name
            it[rest] = values.restSeconds
            it[confirmation] = values.confirmDeletion
        }
    }
    companion object { val REST_PRESETS = listOf(0, 30, 60, 90, 120, 180) }
}
