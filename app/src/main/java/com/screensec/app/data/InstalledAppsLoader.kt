package com.screensec.app.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class InstalledApp(
    val packageName: String,
    val label: String,
    val isSystemApp: Boolean,
    val hasLauncherActivity: Boolean
)

object InstalledAppsLoader {
    private val labelCache = ConcurrentHashMap<String, String>()

    suspend fun loadInstalledApps(context: Context): List<InstalledApp> = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val pm = appContext.packageManager
        val selfPackage = appContext.packageName

        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val launchablePackages = pm.queryIntentActivities(launcherIntent, 0)
            .mapNotNull { it.activityInfo?.packageName }
            .toSet()

        val applications = pm.getInstalledApplications(0)
        val apps = applications
            .asSequence()
            .filter { it.packageName != selfPackage }
            .map { appInfo ->
                val label = resolveLabelLocked(pm, appInfo)
                labelCache[appInfo.packageName] = label
                val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                    (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0
                InstalledApp(
                    packageName = appInfo.packageName,
                    label = label,
                    isSystemApp = isSystem,
                    hasLauncherActivity = appInfo.packageName in launchablePackages
                )
            }
            .sortedBy { it.label.lowercase() }
            .toList()

        apps
    }

    fun resolveAppLabel(context: Context, packageName: String): String {
        labelCache[packageName]?.let { return it }
        val pm = context.applicationContext.packageManager
        return try {
            val info = pm.getApplicationInfo(packageName, 0)
            val label = resolveLabelLocked(pm, info)
            labelCache[packageName] = label
            label
        } catch (_: Exception) {
            packageName
        }
    }

    suspend fun loadAppIconBitmap(context: Context, packageName: String): ImageBitmap? =
        withContext(Dispatchers.Default) {
            try {
                val drawable = context.applicationContext.packageManager.getApplicationIcon(packageName)
                drawable.toBitmap(width = ICON_SIZE_PX, height = ICON_SIZE_PX).asImageBitmap()
            } catch (_: Exception) {
                null
            }
        }

    private fun resolveLabelLocked(pm: PackageManager, info: ApplicationInfo): String {
        return try {
            pm.getApplicationLabel(info).toString().ifBlank { info.packageName }
        } catch (_: Exception) {
            info.packageName
        }
    }

    private const val ICON_SIZE_PX = 96
}
