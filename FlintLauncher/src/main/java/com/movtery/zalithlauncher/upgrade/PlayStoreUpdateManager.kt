/*
 * Flint Launcher
 * Google Play In-App Updates Manager (Flexible & Immediate)
 */

package com.movtery.zalithlauncher.upgrade

import android.app.Activity
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import com.movtery.zalithlauncher.utils.logging.Logger

private const val TAG = "PlayStoreUpdateManager"

/**
 * Handles live Google Play Store In-App Updates using Play Core's
 * official Flexible & Immediate update flows.
 */
class PlayStoreUpdateManager(
    private val activity: ComponentActivity
) {
    private val appUpdateManager: AppUpdateManager = AppUpdateManagerFactory.create(activity)
    private var activeUpdateType: Int = AppUpdateType.FLEXIBLE
    private var listenerRegistered: Boolean = false

    private val updateLauncher: ActivityResultLauncher<IntentSenderRequest> =
        activity.registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
            if (result.resultCode != Activity.RESULT_OK) {
                Logger.info(TAG, "Play Store update flow dismissed or cancelled (resultCode=${result.resultCode})")
            }
        }

    private val installStateListener = InstallStateUpdatedListener { state ->
        when (state.installStatus()) {
            InstallStatus.DOWNLOADING -> {
                val total = state.totalBytesToDownload()
                if (total > 0L) {
                    val pct = ((state.bytesDownloaded() * 100L) / total).toInt()
                    Logger.info(TAG, "Play Store update downloading: $pct%")
                }
            }
            InstallStatus.DOWNLOADED -> {
                Logger.info(TAG, "Play Store update downloaded; installing update")
                Toast.makeText(
                    activity,
                    "Flint Launcher update downloaded — restarting to install...",
                    Toast.LENGTH_LONG
                ).show()
                runCatching { appUpdateManager.completeUpdate() }
            }
            InstallStatus.FAILED -> {
                Logger.warning(TAG, "Play Store update failed (errorCode=${state.installErrorCode()})")
            }
            else -> Unit
        }
    }

    /**
     * Checks Google Play Store for a newer app version and starts Flexible (preferred)
     * or Immediate in-app update flow if available.
     */
    fun checkForUpdates(
        preferImmediate: Boolean = false,
        onUnavailableOrUpToDate: (() -> Unit)? = null
    ) {
        ensureListenerRegistered()

        appUpdateManager.appUpdateInfo
            .addOnSuccessListener { appUpdateInfo ->
                if (appUpdateInfo.installStatus() == InstallStatus.DOWNLOADED) {
                    runCatching { appUpdateManager.completeUpdate() }
                    return@addOnSuccessListener
                }

                if (appUpdateInfo.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE) {
                    val targetType = when {
                        preferImmediate && appUpdateInfo.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE) -> AppUpdateType.IMMEDIATE
                        appUpdateInfo.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE) -> AppUpdateType.FLEXIBLE
                        appUpdateInfo.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE) -> AppUpdateType.IMMEDIATE
                        else -> null
                    }

                    if (targetType != null) {
                        activeUpdateType = targetType
                        runCatching {
                            appUpdateManager.startUpdateFlowForResult(
                                appUpdateInfo,
                                updateLauncher,
                                AppUpdateOptions.newBuilder(targetType).build()
                            )
                        }.onFailure { e ->
                            Logger.info(TAG, "Could not launch Play update flow: ${e.message}")
                            onUnavailableOrUpToDate?.invoke()
                        }
                    } else {
                        onUnavailableOrUpToDate?.invoke()
                    }
                } else {
                    onUnavailableOrUpToDate?.invoke()
                }
            }
            .addOnFailureListener { e ->
                // Expected when sideloaded outside Google Play Store
                Logger.info(TAG, "Play Store update check skipped: ${e.message}")
                onUnavailableOrUpToDate?.invoke()
            }
    }

    /**
     * Resumes in-progress Immediate updates or completes downloaded Flexible updates on onResume.
     */
    fun onResumeCheck() {
        appUpdateManager.appUpdateInfo
            .addOnSuccessListener { appUpdateInfo ->
                if (appUpdateInfo.installStatus() == InstallStatus.DOWNLOADED) {
                    runCatching { appUpdateManager.completeUpdate() }
                } else if (
                    activeUpdateType == AppUpdateType.IMMEDIATE &&
                    appUpdateInfo.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS
                ) {
                    runCatching {
                        appUpdateManager.startUpdateFlowForResult(
                            appUpdateInfo,
                            updateLauncher,
                            AppUpdateOptions.newBuilder(AppUpdateType.IMMEDIATE).build()
                        )
                    }
                }
            }
    }

    fun unregister() {
        if (listenerRegistered) {
            runCatching { appUpdateManager.unregisterListener(installStateListener) }
            listenerRegistered = false
        }
    }

    private fun ensureListenerRegistered() {
        if (!listenerRegistered) {
            runCatching {
                appUpdateManager.registerListener(installStateListener)
                listenerRegistered = true
            }
        }
    }
}
