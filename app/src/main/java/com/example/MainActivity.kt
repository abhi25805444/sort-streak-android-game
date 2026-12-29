package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.game.analytics.GameAnalytics
import com.example.game.review.InAppReviewHelper
import com.example.game.ui.GameViewModel
import com.example.game.ui.SortStreakScreen
import com.example.game.ui.components.ForceUpdateDialog
import com.example.game.update.ForceUpdateManager
import com.example.ui.theme.SortStreakTheme

class MainActivity : ComponentActivity() {

    private val gameViewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )

        // Initialize Firebase analytics & crashlytics
        GameAnalytics.initialize(applicationContext)

        // Initialize Remote Config & Force Update Manager
        ForceUpdateManager.initialize(applicationContext, BuildConfig.VERSION_CODE)

        setContent {
            SortStreakTheme {
                val updateState by ForceUpdateManager.updateState.collectAsState()

                SortStreakScreen(
                    viewModel = gameViewModel,
                    onLevelCompleteMilestone = { level ->
                        InAppReviewHelper.launchReviewIfEligible(this@MainActivity, level)
                    },
                )

                if (updateState.isRequired) {
                    ForceUpdateDialog(
                        title = updateState.title,
                        message = updateState.message,
                        onUpdateClick = {
                            ForceUpdateManager.checkAndStartPlayUpdate(this@MainActivity, 1001)
                        },
                    )
                }
            }
        }
    }
}
