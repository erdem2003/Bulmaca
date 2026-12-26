package com.voyaword.app.core.update

import android.app.Activity
import android.app.Application
import android.os.Bundle
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability

/**
 * Offers a newer version from Google Play. Play shows its own window and downloads while the game
 * goes on; the new version is installed once the player leaves the app, so no puzzle, flight or ad
 * is interrupted. Does nothing in a copy that was not installed from Google Play.
 */
class AppUpdate(app: Application) : Application.ActivityLifecycleCallbacks {
    private val manager = AppUpdateManagerFactory.create(app)
    private var offered = false
    private var visibleActivities = 0

    init {
        app.registerActivityLifecycleCallbacks(this)
    }

    /** Asks at most once each time the app is started, so a refusal is respected until then. */
    fun offer(activity: Activity) {
        if (offered) return
        offered = true
        manager.appUpdateInfo.addOnSuccessListener { info ->
            val available = info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE
            if (available && info.installStatus() != InstallStatus.DOWNLOADED && info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)) {
                manager.startUpdateFlow(info, activity, AppUpdateOptions.newBuilder(AppUpdateType.FLEXIBLE).build())
            }
        }
    }

    private fun installDownloaded() {
        manager.appUpdateInfo.addOnSuccessListener { info ->
            // The player may have come back while Play was answering.
            if (visibleActivities == 0 && info.installStatus() == InstallStatus.DOWNLOADED) manager.completeUpdate()
        }
    }

    override fun onActivityStarted(activity: Activity) {
        visibleActivities++
    }

    // A full-screen ad is an activity of this app too, so it does not count as leaving.
    override fun onActivityStopped(activity: Activity) {
        visibleActivities--
        if (visibleActivities == 0 && !activity.isChangingConfigurations) installDownloaded()
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
    override fun onActivityResumed(activity: Activity) = Unit
    override fun onActivityPaused(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
    override fun onActivityDestroyed(activity: Activity) = Unit
}
