package nl.rhaydus.softcover.core.diagnostics.data.datasource

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.app.ApplicationStartInfo
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager

internal class DeviceInfoDataSourceImpl(
    private val context: Context,
) : DeviceInfoDataSource {
    private val activityManager: ActivityManager
        get() = context.getSystemService(ActivityManager::class.java)

    override fun headerLines(): List<String> = listOfNotNull(
        "Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})",
        "Device ${Build.MANUFACTURER} ${Build.MODEL}",
        optionalLine { "Launcher ${launcherPackage() ?: "unknown"}" },
        optionalLine { "Battery optimisation ${if (ignoresBatteryOptimisations()) "off" else "on"}" },
        optionalLine { standbyBucket()?.let { "Standby bucket $it" } },
        optionalLine { backgroundRestricted()?.let { "Background restricted ${if (it) "yes" else "no"}" } },
        optionalLine { startReason()?.let { "Started by $it" } },
        optionalLine { previousExit()?.let { "Previous run ended: $it" } },
    )

    private fun optionalLine(line: () -> String?): String? = runCatching(line).getOrNull()

    private fun launcherPackage(): String? {
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)

        return context.packageManager
            .resolveActivity(
                home,
                PackageManager.MATCH_DEFAULT_ONLY,
            )
            ?.activityInfo
            ?.packageName
    }

    private fun ignoresBatteryOptimisations(): Boolean = context
        .getSystemService(PowerManager::class.java)
        .isIgnoringBatteryOptimizations(context.packageName)

    private fun standbyBucket(): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return null

        return when (val bucket = context.getSystemService(UsageStatsManager::class.java).appStandbyBucket) {
            UsageStatsManager.STANDBY_BUCKET_ACTIVE -> "active"
            UsageStatsManager.STANDBY_BUCKET_WORKING_SET -> "working set"
            UsageStatsManager.STANDBY_BUCKET_FREQUENT -> "frequent"
            UsageStatsManager.STANDBY_BUCKET_RARE -> "rare"
            STANDBY_BUCKET_RESTRICTED -> "restricted"
            else -> "$bucket"
        }
    }

    private fun backgroundRestricted(): Boolean? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return null

        return activityManager.isBackgroundRestricted
    }

    private fun startReason(): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return null

        val start = activityManager.getHistoricalProcessStartReasons(1).firstOrNull() ?: return null

        return when (start.reason) {
            ApplicationStartInfo.START_REASON_ALARM -> "an alarm"
            ApplicationStartInfo.START_REASON_BACKUP -> "a backup"
            ApplicationStartInfo.START_REASON_BOOT_COMPLETE -> "boot"
            ApplicationStartInfo.START_REASON_BROADCAST -> "a broadcast"
            ApplicationStartInfo.START_REASON_CONTENT_PROVIDER -> "a content provider"
            ApplicationStartInfo.START_REASON_JOB -> "a job"
            ApplicationStartInfo.START_REASON_LAUNCHER -> "the launcher"
            ApplicationStartInfo.START_REASON_LAUNCHER_RECENTS -> "recents"
            ApplicationStartInfo.START_REASON_PUSH -> "a push"
            ApplicationStartInfo.START_REASON_SERVICE -> "a service"
            ApplicationStartInfo.START_REASON_START_ACTIVITY -> "an activity start"
            else -> "other (${start.reason})"
        }
    }

    private fun previousExit(): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null

        val exit = activityManager
            .getHistoricalProcessExitReasons(
                context.packageName,
                0,
                1,
            )
            .firstOrNull()
            ?: return null

        val reason = when (exit.reason) {
            ApplicationExitInfo.REASON_ANR -> "not responding"
            ApplicationExitInfo.REASON_CRASH -> "crash"
            ApplicationExitInfo.REASON_CRASH_NATIVE -> "native crash"
            ApplicationExitInfo.REASON_DEPENDENCY_DIED -> "dependency died"
            ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE -> "excessive resource use"
            ApplicationExitInfo.REASON_EXIT_SELF -> "exited itself"
            ApplicationExitInfo.REASON_INITIALIZATION_FAILURE -> "initialisation failure"
            ApplicationExitInfo.REASON_LOW_MEMORY -> "low memory"
            ApplicationExitInfo.REASON_PERMISSION_CHANGE -> "permission change"
            ApplicationExitInfo.REASON_SIGNALED -> "signalled"
            ApplicationExitInfo.REASON_USER_REQUESTED -> "user requested"
            ApplicationExitInfo.REASON_USER_STOPPED -> "user stopped"
            else -> "other (${exit.reason})"
        }

        return listOfNotNull(reason, exit.description).joinToString(separator = ", ")
    }

    private companion object {
        const val STANDBY_BUCKET_RESTRICTED = 45
    }
}
