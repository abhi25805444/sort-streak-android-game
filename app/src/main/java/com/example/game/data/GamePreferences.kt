package com.example.game.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.sortStreakDataStore by preferencesDataStore(name = "sort_streak_prefs")

data class SavedProgress(
    val currentLevel: Int = 1,
    val highestUnlockedLevel: Int = 1,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val soundEnabled: Boolean = true,
    val lastDailyCompletedDate: String = "",
    val levelStars: Map<Int, Int> = emptyMap(),
)

class GamePreferences(private val context: Context) {

    private object Keys {
        val CURRENT_LEVEL = intPreferencesKey("current_level")
        val HIGHEST_LEVEL = intPreferencesKey("highest_unlocked_level")
        val CURRENT_STREAK = intPreferencesKey("current_streak")
        val BEST_STREAK = intPreferencesKey("best_streak")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val DAILY_COMPLETED_DATE = stringPreferencesKey("daily_completed_date")
        val LEVEL_STARS = stringPreferencesKey("level_stars_map")
    }

    val progressFlow: Flow<SavedProgress> = context.sortStreakDataStore.data.map { prefs ->
        SavedProgress(
            currentLevel = prefs[Keys.CURRENT_LEVEL] ?: 1,
            highestUnlockedLevel = prefs[Keys.HIGHEST_LEVEL] ?: 1,
            currentStreak = prefs[Keys.CURRENT_STREAK] ?: 0,
            bestStreak = prefs[Keys.BEST_STREAK] ?: 0,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            lastDailyCompletedDate = prefs[Keys.DAILY_COMPLETED_DATE] ?: "",
            levelStars = parseStarsMap(prefs[Keys.LEVEL_STARS].orEmpty()),
        )
    }

    suspend fun loadOnce(): SavedProgress = progressFlow.first()

    suspend fun saveSoundEnabled(enabled: Boolean) {
        context.sortStreakDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun saveCurrentLevel(level: Int) {
        context.sortStreakDataStore.edit { prefs ->
            prefs[Keys.CURRENT_LEVEL] = level
            val highest = prefs[Keys.HIGHEST_LEVEL] ?: 1
            if (level > highest) {
                prefs[Keys.HIGHEST_LEVEL] = level
            }
        }
    }

    suspend fun resetStreak() {
        context.sortStreakDataStore.edit { it[Keys.CURRENT_STREAK] = 0 }
    }

    suspend fun recordLevelWin(
        levelNumber: Int,
        starsEarned: Int,
        isDaily: Boolean,
        dailyDateKey: String?,
    ): Int {
        var newStreak = 0
        context.sortStreakDataStore.edit { prefs ->
            val prevStreak = prefs[Keys.CURRENT_STREAK] ?: 0
            newStreak = prevStreak + 1
            prefs[Keys.CURRENT_STREAK] = newStreak
            val prevBest = prefs[Keys.BEST_STREAK] ?: 0
            if (newStreak > prevBest) {
                prefs[Keys.BEST_STREAK] = newStreak
            }
            if (isDaily && !dailyDateKey.isNullOrBlank()) {
                prefs[Keys.DAILY_COMPLETED_DATE] = dailyDateKey
            } else {
                val map = parseStarsMap(prefs[Keys.LEVEL_STARS].orEmpty()).toMutableMap()
                val prevStars = map[levelNumber] ?: 0
                if (starsEarned > prevStars) {
                    map[levelNumber] = starsEarned
                }
                prefs[Keys.LEVEL_STARS] = serializeStarsMap(map)
                val nextLevel = levelNumber + 1
                val highest = prefs[Keys.HIGHEST_LEVEL] ?: 1
                if (nextLevel > highest) {
                    prefs[Keys.HIGHEST_LEVEL] = nextLevel
                }
            }
        }
        return newStreak
    }

    private fun parseStarsMap(raw: String): Map<Int, Int> {
        if (raw.isBlank()) return emptyMap()
        val result = mutableMapOf<Int, Int>()
        raw.split(",").forEach { entry ->
            val parts = entry.split(":")
            if (parts.size == 2) {
                val lvl = parts[0].toIntOrNull()
                val stars = parts[1].toIntOrNull()
                if (lvl != null && stars != null) {
                    result[lvl] = stars
                }
            }
        }
        return result
    }

    private fun serializeStarsMap(map: Map<Int, Int>): String =
        map.entries.sortedBy { it.key }.joinToString(",") { "${it.key}:${it.value}" }
}
