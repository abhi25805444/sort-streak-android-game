package com.example.game.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.model.CHEST_BONUS_COINS
import com.example.game.model.CHEST_INTERVAL_LEVELS
import com.example.game.model.LEVEL_WIN_COINS
import com.example.game.model.MOSAIC_TILE_COUNT
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.sortStreakDataStore by preferencesDataStore(name = "sort_streak_prefs")

data class SavedProgress(
    val currentLevel: Int = 26,
    val highestUnlockedLevel: Int = 26,
    val currentStreak: Int = 25,
    val bestStreak: Int = 25,
    val coins: Int = 1250,
    val mosaicTilesUnlocked: Int = 3,
    val lastSeenMosaicTiles: Int = 3,
    val levelsCompletedTotal: Int = 25,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val lastDailyCompletedDate: String = "",
    val hasShownBufferGuide: Boolean = true,
)

data class WinRewardResult(
    val newStreak: Int,
    val coinsEarned: Int,
    val totalCoins: Int,
    val chestUnlocked: Boolean,
    val newChestProgress: Int,
    val newMosaicTiles: Int,
)

class GamePreferences(private val context: Context) {

    private object Keys {
        val CURRENT_LEVEL = intPreferencesKey("current_level")
        val HIGHEST_LEVEL = intPreferencesKey("highest_unlocked_level")
        val CURRENT_STREAK = intPreferencesKey("current_streak")
        val BEST_STREAK = intPreferencesKey("best_streak")
        val COINS = intPreferencesKey("coins")
        val MOSAIC_TILES = intPreferencesKey("mosaic_tiles_unlocked")
        val LAST_SEEN_MOSAIC = intPreferencesKey("last_seen_mosaic_tiles")
        val LEVELS_COMPLETED_TOTAL = intPreferencesKey("levels_completed_total")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val DAILY_COMPLETED_DATE = stringPreferencesKey("daily_completed_date")
        val HAS_SHOWN_BUFFER_GUIDE = booleanPreferencesKey("has_shown_buffer_guide")
    }

    val progressFlow: Flow<SavedProgress> = context.sortStreakDataStore.data.map { prefs ->
        SavedProgress(
            currentLevel = prefs[Keys.CURRENT_LEVEL] ?: 26,
            highestUnlockedLevel = prefs[Keys.HIGHEST_LEVEL] ?: 26,
            currentStreak = prefs[Keys.CURRENT_STREAK] ?: 25,
            bestStreak = prefs[Keys.BEST_STREAK] ?: 25,
            coins = prefs[Keys.COINS] ?: 1250,
            mosaicTilesUnlocked = (prefs[Keys.MOSAIC_TILES] ?: 3).coerceIn(0, MOSAIC_TILE_COUNT),
            lastSeenMosaicTiles = (prefs[Keys.LAST_SEEN_MOSAIC] ?: 3).coerceIn(0, MOSAIC_TILE_COUNT),
            levelsCompletedTotal = prefs[Keys.LEVELS_COMPLETED_TOTAL] ?: 25,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            lastDailyCompletedDate = prefs[Keys.DAILY_COMPLETED_DATE] ?: "",
            hasShownBufferGuide = prefs[Keys.HAS_SHOWN_BUFFER_GUIDE] ?: true,
        )
    }

    suspend fun loadOnce(): SavedProgress = progressFlow.first()

    suspend fun saveSoundEnabled(enabled: Boolean) {
        context.sortStreakDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun saveVibrationEnabled(enabled: Boolean) {
        context.sortStreakDataStore.edit { it[Keys.VIBRATION_ENABLED] = enabled }
    }

    suspend fun saveCurrentLevel(level: Int) {
        context.sortStreakDataStore.edit { prefs ->
            prefs[Keys.CURRENT_LEVEL] = level
            val highest = prefs[Keys.HIGHEST_LEVEL] ?: 1
            if (level > highest) prefs[Keys.HIGHEST_LEVEL] = level
        }
    }

    suspend fun markMosaicTilesSeen(seenCount: Int) {
        context.sortStreakDataStore.edit { prefs ->
            prefs[Keys.LAST_SEEN_MOSAIC] = seenCount.coerceIn(0, MOSAIC_TILE_COUNT)
        }
    }

    suspend fun markBufferGuideShown() {
        context.sortStreakDataStore.edit { it[Keys.HAS_SHOWN_BUFFER_GUIDE] = true }
    }

    suspend fun resetStreak() {
        context.sortStreakDataStore.edit { it[Keys.CURRENT_STREAK] = 0 }
    }

    suspend fun resetAllProgress() {
        context.sortStreakDataStore.edit { prefs ->
            prefs[Keys.CURRENT_LEVEL] = 1
            prefs[Keys.HIGHEST_LEVEL] = 1
            prefs[Keys.CURRENT_STREAK] = 0
            prefs[Keys.BEST_STREAK] = 0
            prefs[Keys.COINS] = 100
            prefs[Keys.MOSAIC_TILES] = 0
            prefs[Keys.LAST_SEEN_MOSAIC] = 0
            prefs[Keys.LEVELS_COMPLETED_TOTAL] = 0
            prefs[Keys.DAILY_COMPLETED_DATE] = ""
            prefs[Keys.HAS_SHOWN_BUFFER_GUIDE] = false
        }
    }

    suspend fun recordLevelWin(
        levelNumber: Int,
        isDaily: Boolean,
        dailyDateKey: String?,
    ): WinRewardResult {
        var result = WinRewardResult(1, LEVEL_WIN_COINS, 125, false, 1, 1)
        context.sortStreakDataStore.edit { prefs ->
            val prevStreak = prefs[Keys.CURRENT_STREAK] ?: 0
            val newStreak = prevStreak + 1
            prefs[Keys.CURRENT_STREAK] = newStreak
            val prevBest = prefs[Keys.BEST_STREAK] ?: 0
            if (newStreak > prevBest) prefs[Keys.BEST_STREAK] = newStreak

            val prevCompleted = prefs[Keys.LEVELS_COMPLETED_TOTAL] ?: 0
            val newCompleted = prevCompleted + 1
            prefs[Keys.LEVELS_COMPLETED_TOTAL] = newCompleted

            val chestUnlocked = (newCompleted % CHEST_INTERVAL_LEVELS == 0)
            val earnedCoins = LEVEL_WIN_COINS + (if (chestUnlocked) CHEST_BONUS_COINS else 0)
            val newCoins = (prefs[Keys.COINS] ?: 100) + earnedCoins
            prefs[Keys.COINS] = newCoins

            val prevTiles = prefs[Keys.MOSAIC_TILES] ?: 0
            val newTiles = (prevTiles + 1).coerceAtMost(MOSAIC_TILE_COUNT)
            prefs[Keys.MOSAIC_TILES] = newTiles

            if (isDaily && !dailyDateKey.isNullOrBlank()) {
                prefs[Keys.DAILY_COMPLETED_DATE] = dailyDateKey
            } else {
                val nextLevel = levelNumber + 1
                prefs[Keys.CURRENT_LEVEL] = nextLevel
                val highest = prefs[Keys.HIGHEST_LEVEL] ?: 1
                if (nextLevel > highest) prefs[Keys.HIGHEST_LEVEL] = nextLevel
            }

            val chestProgress = if (chestUnlocked) CHEST_INTERVAL_LEVELS else (newCompleted % CHEST_INTERVAL_LEVELS)
            result = WinRewardResult(
                newStreak = newStreak,
                coinsEarned = earnedCoins,
                totalCoins = newCoins,
                chestUnlocked = chestUnlocked,
                newChestProgress = chestProgress,
                newMosaicTiles = newTiles,
            )
        }
        return result
    }
}
