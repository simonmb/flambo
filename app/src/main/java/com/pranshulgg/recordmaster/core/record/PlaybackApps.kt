package com.pranshulgg.recordmaster.core.record

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Process
import java.util.concurrent.TimeUnit
import java.text.Collator

internal data class PlaybackApp(
    val packageName: String,
    val label: String,
    val icon: Drawable,
    val uid: Int,
    val sharedUid: Boolean,
    val lastUsed: Long = 0L
)

@Suppress("DEPRECATION")
internal class PlaybackApps(private val context: Context) {
    private val packages = context.packageManager
    private val ownPackage = context.packageName

    fun installed(): List<PlaybackApp> {
        val collator = Collator.getInstance()
        val recent = recentApps()
        return packages.getInstalledApplications(0)
            .asSequence()
            .filter { it.enabled && it.packageName != ownPackage }
            .mapNotNull { find(it.packageName) }
            .map { it.copy(lastUsed = recent[it.packageName] ?: 0L) }
            .sortedWith { first, second ->
                second.lastUsed.compareTo(first.lastUsed).takeIf { it != 0 }
                    ?: collator.compare(first.label, second.label)
                    .takeIf { it != 0 } ?: first.packageName.compareTo(second.packageName)
            }
            .toList()
    }

    fun hasUsageAccess(): Boolean =
        context.getSystemService(AppOpsManager::class.java).checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ownPackage
        ) == AppOpsManager.MODE_ALLOWED

    private fun recentApps(): Map<String, Long> {
        if (!hasUsageAccess()) return emptyMap()
        val now = System.currentTimeMillis()
        val events = try {
            context.getSystemService(UsageStatsManager::class.java)
                .queryEvents(now - TimeUnit.DAYS.toMillis(7), now)
        } catch (_: SecurityException) {
            null
        } ?: return emptyMap()
        val recent = mutableMapOf<String, Long>()
        val event = UsageEvents.Event()
        while (events.hasNextEvent() && events.getNextEvent(event)) {
            // MOVE_TO_FOREGROUND and ACTIVITY_RESUMED have the same event value.
            if (event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND) {
                event.packageName?.let { recent[it] = event.timeStamp }
            }
        }
        return recent
    }

    fun find(packageName: String): PlaybackApp? {
        val info = try {
            packages.getPackageInfo(packageName, 0)
        } catch (_: PackageManager.NameNotFoundException) {
            return null
        }
        val app = info.applicationInfo?.takeIf { it.enabled } ?: return null
        return PlaybackApp(
            packageName,
            app.loadLabel(packages).toString(),
            app.loadIcon(packages),
            app.uid,
            info.sharedUserId != null || (packages.getPackagesForUid(app.uid)?.size ?: 0) > 1
        )
    }
}
