package com.example.game.analytics

import android.content.Context
import android.os.Bundle
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.crashlytics.FirebaseCrashlytics

object GameAnalytics {

    private var analytics: FirebaseAnalytics? = null
    private var crashlytics: FirebaseCrashlytics? = null

    fun initialize(context: Context) {
        try {
            analytics = FirebaseAnalytics.getInstance(context)
            crashlytics = FirebaseCrashlytics.getInstance()
        } catch (_: Throwable) {
            // Safe fallback if google-services.json not configured yet
        }
    }

    fun logLevelStart(level: Int) {
        val bundle = Bundle().apply {
            putInt("level_number", level)
        }
        analytics?.logEvent("level_start", bundle)
        crashlytics?.setCustomKey("current_level", level)
    }

    fun logLevelComplete(level: Int, moves: Int, elapsedSeconds: Int, stars: Int) {
        val bundle = Bundle().apply {
            putInt("level_number", level)
            putInt("moves_count", moves)
            putInt("elapsed_seconds", elapsedSeconds)
            putInt("stars_earned", stars)
        }
        analytics?.logEvent("level_complete", bundle)
        crashlytics?.setCustomKey("last_completed_level", level)
    }

    fun logLevelFail(level: Int, moves: Int) {
        val bundle = Bundle().apply {
            putInt("level_number", level)
            putInt("moves_count", moves)
        }
        analytics?.logEvent("level_fail", bundle)
    }

    fun logBoosterUsed(boosterType: String, level: Int) {
        val bundle = Bundle().apply {
            putString("booster_type", boosterType)
            putInt("level_number", level)
        }
        analytics?.logEvent("booster_used", bundle)
    }

    fun logSceneUnlocked(sceneNumber: Int) {
        val bundle = Bundle().apply {
            putInt("scene_number", sceneNumber)
        }
        analytics?.logEvent("scene_unlocked", bundle)
        crashlytics?.setCustomKey("active_scene", sceneNumber)
    }

    fun logNonFatal(tag: String, throwable: Throwable) {
        crashlytics?.log("[$tag] ${throwable.message}")
        crashlytics?.recordException(throwable)
    }
}
