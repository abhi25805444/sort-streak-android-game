package com.example.game.update

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.R
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.UpdateAvailability
import com.google.firebase.FirebaseApp
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ForceUpdateState(
    val isRequired: Boolean = false,
    val title: String = "Update Required",
    val message: String = "A new version of Sort Streak is available. Please update to continue playing.",
)

object ForceUpdateManager {

    private val _updateState = MutableStateFlow(ForceUpdateState())
    val updateState: StateFlow<ForceUpdateState> = _updateState.asStateFlow()

    private var remoteConfig: FirebaseRemoteConfig? = null

    fun initialize(context: Context, currentVersionCode: Int) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (FirebaseApp.getApps(context).isNotEmpty()) {
                    val config = FirebaseRemoteConfig.getInstance()
                    val settings = FirebaseRemoteConfigSettings.Builder()
                        .setMinimumFetchIntervalInSeconds(3600)
                        .build()
                    config.setConfigSettingsAsync(settings)
                    config.setDefaultsAsync(R.xml.remote_config_defaults)
                    config.fetchAndActivate().addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            val minVersion = config.getLong("min_required_version_code")
                            val title = config.getString("force_update_title")
                            val message = config.getString("force_update_message")
                            if (currentVersionCode < minVersion) {
                                _updateState.value = ForceUpdateState(
                                    isRequired = true,
                                    title = title.ifBlank { "Update Required" },
                                    message = message.ifBlank { "A new version of Sort Streak is available. Please update to continue playing." },
                                )
                            }
                        }
                    }
                    remoteConfig = config
                }
            } catch (_: Throwable) {
                // Safe fallback if Remote Config not ready
            }
        }
    }

    fun checkAndStartPlayUpdate(activity: Activity, requestCode: Int) {
        try {
            val appUpdateManager = AppUpdateManagerFactory.create(activity)
            val appUpdateInfoTask = appUpdateManager.appUpdateInfo
            appUpdateInfoTask.addOnSuccessListener { appUpdateInfo: AppUpdateInfo ->
                if (appUpdateInfo.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE &&
                    appUpdateInfo.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)
                ) {
                    appUpdateManager.startUpdateFlowForResult(
                        appUpdateInfo,
                        AppUpdateType.IMMEDIATE,
                        activity,
                        requestCode,
                    )
                } else {
                    openPlayStore(activity)
                }
            }.addOnFailureListener {
                openPlayStore(activity)
            }
        } catch (_: Throwable) {
            openPlayStore(activity)
        }
    }

    fun openPlayStore(context: Context) {
        val packageName = context.packageName
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Throwable) {
            val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$packageName")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(webIntent)
        }
    }
}
