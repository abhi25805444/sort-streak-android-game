package com.example.game.review

import android.app.Activity
import com.google.android.play.core.review.ReviewManagerFactory

object InAppReviewHelper {

    private var lastPromptedTimestamp = 0L

    fun launchReviewIfEligible(activity: Activity, level: Int) {
        // Prompt after completing milestone level 5 or scene 1 (level 25), max once per 30 days
        val now = System.currentTimeMillis()
        if ((level == 5 || level == 25) && (now - lastPromptedTimestamp > 30L * 24 * 3600 * 1000)) {
            try {
                val manager = ReviewManagerFactory.create(activity)
                val request = manager.requestReviewFlow()
                request.addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        val reviewInfo = task.result
                        manager.launchReviewFlow(activity, reviewInfo)
                        lastPromptedTimestamp = now
                    }
                }
            } catch (_: Throwable) {
                // Safe ignore
            }
        }
    }
}
