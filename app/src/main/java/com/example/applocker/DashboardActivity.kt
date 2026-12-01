package com.example.applocker

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.applocker.databinding.ActivityDashboardBinding

/**
 * Gerçek locker paneli: yüklü uygulamaları listeler, her biri için kilit aç/kapat
 * switch'i gösterir ve kullanıcıyı Erişilebilirlik ayarlarına yönlendiren bir buton
 * içerir (kilit ekranı overlay'inin çalışması için Accessibility servisi gerekir).
 */
class DashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDashboardBinding
    private lateinit var prefs: PrefsManager
    private lateinit var adapter: AppListAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)
        prefs = PrefsManager(this)

        binding.recyclerApps.layoutManager = LinearLayoutManager(this)
        loadApps()

        binding.btnAccessibility.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            Toast.makeText(
                this,
                getString(R.string.accessibility_instructions),
                Toast.LENGTH_LONG
            ).show()
        }

        // Android, başka bir uygulamanın önbelleğini kullanıcı onayı olmadan
        // silmemize izin vermez (root veya kurumsal "Device Owner" olmadıkça).
        // Bu yüzden kendi önbelleğimizi gerçekten otomatik temizleyebiliyoruz;
        // diğer uygulamalar için en hızlı yasal yol, doğrudan o uygulamanın
        // Depolama ayarlarını açmaktır (aşağıda, her satırdaki buton).
        binding.btnClearOwnCache.setOnClickListener {
            val sizeBefore = folderSize(cacheDir)
            cacheDir.deleteRecursively()
            externalCacheDir?.deleteRecursively()
            Toast.makeText(
                this,
                getString(R.string.own_cache_cleared_format, formatBytes(sizeBefore)),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun folderSize(dir: java.io.File?): Long {
        if (dir == null || !dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    private fun formatBytes(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024) return "%.1f KB".format(kb)
        val mb = kb / 1024.0
        return "%.1f MB".format(mb)
    }

    private fun loadApps() {
        val pm = packageManager
        val lockedSet = prefs.getLockedPackages()
        val disguiseTarget = prefs.getNotesDisguiseTarget()

        val launcherIntent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = pm.queryIntentActivities(launcherIntent, PackageManager.MATCH_DEFAULT_ONLY)

        val apps = resolved
            .filter { it.activityInfo.packageName != packageName } // kendi uygulamamızı listeleme
            .distinctBy { it.activityInfo.packageName }
            .map { resolveInfo ->
                val pkg = resolveInfo.activityInfo.packageName
                AppInfo(
                    packageName = pkg,
                    label = resolveInfo.loadLabel(pm).toString(),
                    icon = resolveInfo.loadIcon(pm),
                    locked = pkg in lockedSet,
                    hasNotesDisguise = pkg == disguiseTarget
                )
            }
            .sortedBy { it.label.lowercase() }
            .toMutableList()

        adapter = AppListAdapter(
            apps = apps,
            onToggle = { app, locked -> prefs.toggleLock(app.packageName, locked) },
            onDisguiseClick = { app -> onDisguiseClicked(app) },
            onClearCacheClick = { app -> openAppStorageSettings(app) }
        )
        binding.recyclerApps.adapter = adapter
    }

    /**
     * Android üçüncü parti bir uygulamanın başka bir uygulamanın önbelleğini
     * sessizce/otomatik silmesine izin vermez (CLEAR_APP_CACHE sistem imzalı
     * bir izindir). En hızlı yasal yol: o uygulamanın Ayarlar > Depolama
     * ekranını açmak; kullanıcı orada tek dokunuşla "Önbelleği temizle"ye basar.
     */
    private fun openAppStorageSettings(app: AppInfo) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", app.packageName, null)
        }
        startActivity(intent)
        Toast.makeText(this, getString(R.string.clear_cache_instructions), Toast.LENGTH_SHORT).show()
    }

    private fun onDisguiseClicked(app: AppInfo) {
        val currentTarget = prefs.getNotesDisguiseTarget()

        if (app.hasNotesDisguise) {
            // Bu uygulamadan simgeyi kaldır.
            DisguiseManager.disableNotesDisguise(this)
            Toast.makeText(this, getString(R.string.disguise_removed), Toast.LENGTH_SHORT).show()
            adapter.refreshDisguiseFlags(null)
            return
        }

        if (currentTarget != null) {
            // Simge başka bir uygulamaya atanmış; kullanıcıya sor.
            val currentLabel = runCatching {
                packageManager.getApplicationLabel(packageManager.getApplicationInfo(currentTarget, 0))
            }.getOrNull()?.toString() ?: currentTarget

            AlertDialog.Builder(this)
                .setMessage(getString(R.string.disguise_already_assigned_format, currentLabel))
                .setPositiveButton(R.string.yes) { _, _ -> assignDisguise(app) }
                .setNegativeButton(R.string.no, null)
                .show()
            return
        }

        assignDisguise(app)
    }

    private fun assignDisguise(app: AppInfo) {
        DisguiseManager.enableNotesDisguise(this, app.packageName)
        Toast.makeText(
            this,
            getString(R.string.disguise_assigned_format, app.label),
            Toast.LENGTH_SHORT
        ).show()
        adapter.refreshDisguiseFlags(app.packageName)
    }
}
