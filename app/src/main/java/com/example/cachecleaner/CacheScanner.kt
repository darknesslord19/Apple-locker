package com.example.cachecleaner

import android.app.AppOpsManager
import android.app.usage.StorageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.os.storage.StorageManager

/**
 * Yüklü uygulamaları ve (izin verilmişse) önbellek boyutlarını okur.
 *
 * Önbellek boyutunu okumak (sadece OKUMAK, silmek değil) bile Android'de
 * özel bir izin ister: PACKAGE_USAGE_STATS. Bu normal bir kurulum-anı izni
 * değildir; kullanıcı Ayarlar > Özel uygulama erişimi > "Kullanım verilerine
 * erişim" ekranından bu uygulamaya elle izin vermelidir
 * (ACTION_USAGE_ACCESS_SETTINGS). İzin yoksa boyutlar "—" gösterilir ama
 * liste ve temizleme kısayolları yine de çalışır.
 */
object CacheScanner {

    fun hasUsageAccess(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun usageAccessSettingsIntent(): Intent =
        Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)

    fun getAppCacheInfos(context: Context): List<AppCacheInfo> {
        val pm = context.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = pm.queryIntentActivities(launcherIntent, PackageManager.MATCH_DEFAULT_ONLY)

        val granted = hasUsageAccess(context)
        val storageStatsManager = if (granted) {
            context.getSystemService(Context.STORAGE_STATS_SERVICE) as? StorageStatsManager
        } else {
            null
        }

        return resolved
            .filter { it.activityInfo.packageName != context.packageName }
            .distinctBy { it.activityInfo.packageName }
            .mapNotNull { resolveInfo ->
                // Bazı uygulamaların ikon/isim kaynakları bozuk olabilir
                // (özellikle sistem uygulamaları ya da bazı OEM paketleri).
                // Tek bir bozuk uygulama yüzünden TÜM listenin patlamaması
                // için her satırı kendi try/catch'i içinde okuyoruz; sorunlu
                // olanı sessizce atlıyoruz.
                try {
                    val pkg = resolveInfo.activityInfo.packageName

                    val cacheBytes = if (storageStatsManager != null) {
                        try {
                            val stats = storageStatsManager.queryStatsForPackage(
                                StorageManager.UUID_DEFAULT,
                                pkg,
                                Process.myUserHandle()
                            )
                            stats.cacheBytes
                        } catch (e: Exception) {
                            null
                        }
                    } else {
                        null
                    }

                    val label = try {
                        resolveInfo.loadLabel(pm).toString()
                    } catch (e: Exception) {
                        pkg
                    }

                    val icon = try {
                        resolveInfo.loadIcon(pm)
                    } catch (e: Exception) {
                        null
                    } ?: pm.defaultActivityIcon

                    AppCacheInfo(
                        packageName = pkg,
                        label = label,
                        icon = icon,
                        cacheBytes = cacheBytes
                    )
                } catch (e: Exception) {
                    null
                }
            }
            .sortedWith(
                compareByDescending<AppCacheInfo> { it.cacheBytes ?: -1L }
                    .thenBy { it.label.lowercase() }
            )
    }

    fun formatBytes(bytes: Long?): String {
        if (bytes == null) return "—"
        if (bytes < 1024) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024) return "%.0f KB".format(kb)
        val mb = kb / 1024.0
        if (mb < 1024) return "%.1f MB".format(mb)
        val gb = mb / 1024.0
        return "%.2f GB".format(gb)
    }
}

// Settings sabitleri için küçük bir alias (import çakışmasını önlemek için).
private typealias Settings = android.provider.Settings
