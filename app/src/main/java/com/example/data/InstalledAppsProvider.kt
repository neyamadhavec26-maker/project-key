package com.example.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.example.model.EssentialPackageInfo
import com.example.model.ExportedActivityInfo
import com.example.model.InstalledAppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class InstalledAppsProvider(context: Context) {
    private val appContext = context.applicationContext

    suspend fun loadLaunchableApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val pm = appContext.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val activities = runCatching {
            pm.queryIntentActivities(mainIntent, PackageManager.MATCH_ALL)
        }.getOrDefault(emptyList())

        val ownPackage = appContext.packageName
        activities
            .mapNotNull { resolveInfo ->
                val pkg = resolveInfo.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == ownPackage) return@mapNotNull null
                val label = resolveInfo.loadLabel(pm)?.toString()?.trim().orEmpty()
                if (label.isEmpty()) return@mapNotNull null
                InstalledAppInfo(packageName = pkg, label = label)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    suspend fun loadExportedActivities(packageName: String): List<ExportedActivityInfo> =
        withContext(Dispatchers.IO) {
            val pm = appContext.packageManager
            val pkgInfo = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(
                        packageName,
                        PackageManager.PackageInfoFlags.of(PackageManager.GET_ACTIVITIES.toLong())
                    )
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(packageName, PackageManager.GET_ACTIVITIES)
                }
            }.getOrNull() ?: return@withContext emptyList()

            val activities = pkgInfo.activities ?: return@withContext emptyList()
            activities
                .filter { it.exported && it.enabled }
                .map { info ->
                    val rawLabel = runCatching { info.loadLabel(pm)?.toString()?.trim() }.getOrNull()
                    val shortName = info.name.substringAfterLast('.')
                    val label = if (!rawLabel.isNullOrBlank()) "$rawLabel ($shortName)" else shortName
                    ExportedActivityInfo(
                        packageName = packageName,
                        className = info.name,
                        displayLabel = label
                    )
                }
                .distinctBy { it.className }
                .sortedBy { it.displayLabel.lowercase() }
        }

    fun inspectEssentialPackages(): List<EssentialPackageInfo> {
        val pm = appContext.packageManager
        val knownPackages = listOf(
            Triple(
                "com.nothing.ntessentialspace",
                "Essential Space",
                "Claims single press to capture screenshots & notes"
            ),
            Triple(
                "com.nothing.ntessentialrecorder",
                "Essential Recorder",
                "Claims long press for quick voice memos"
            )
        )
        return knownPackages.map { (pkg, title, role) ->
            val appInfo = runCatching {
                pm.getApplicationInfo(pkg, 0)
            }.getOrNull()
            EssentialPackageInfo(
                packageName = pkg,
                displayName = title,
                role = role,
                isInstalled = appInfo != null,
                isEnabled = appInfo?.enabled ?: false
            )
        }
    }

    fun isPackageInstalled(packageName: String): Boolean {
        return runCatching {
            appContext.packageManager.getApplicationInfo(packageName, 0)
            true
        }.getOrDefault(false)
    }
}
