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
 * Gerçek locker paneli: yüklü uygulamaları listeler, her biri için:
 *  - kilit aç/kapat switch'i,
 *  - "yönlendirme hedefi" seçimi (bu uygulamanın simgesine basınca PIN
 *    sormadan hangi uygulamanın açılacağı),
 *  - gerçek uygulamayı doğrudan açma (buradan, panelden, zaten
 *    yetkilendirilmiş sayıldığın için),
 *  - önbellek temizleme kısayolu
 * sunar.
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

    override fun onResume() {
        super.onResume()
        // Dashboard'a her dönüşte listeyi tazele (yönlendirme ataması değişmiş olabilir).
        if (::adapter.isInitialized) loadApps()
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
        val redirectMap = prefs.getRedirectMap()

        val launcherIntent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = pm.queryIntentActivities(launcherIntent, PackageManager.MATCH_DEFAULT_ONLY)

        val labelsByPackage = resolved.associate {
            it.activityInfo.packageName to it.loadLabel(pm).toString()
        }

        val apps = resolved
            .filter { it.activityInfo.packageName != packageName } // kendi uygulamamızı listeleme
            .distinctBy { it.activityInfo.packageName }
            .map { resolveInfo ->
                val pkg = resolveInfo.activityInfo.packageName
                val redirectPkg = redirectMap[pkg]
                AppInfo(
                    packageName = pkg,
                    label = resolveInfo.loadLabel(pm).toString(),
                    icon = resolveInfo.loadIcon(pm),
                    locked = pkg in lockedSet,
                    redirectTargetPackage = redirectPkg,
                    redirectTargetLabel = redirectPkg?.let { labelsByPackage[it] ?: it }
                )
            }
            .sortedBy { it.label.lowercase() }
            .toMutableList()

        adapter = AppListAdapter(
            apps = apps,
            onToggle = { app, locked -> prefs.toggleLock(app.packageName, locked) },
            onRedirectClick = { app -> onRedirectClicked(app) },
            onOpenRealClick = { app -> openRealApp(app) },
            onClearCacheClick = { app -> openAppStorageSettings(app) }
        )
        binding.recyclerApps.adapter = adapter
    }

    /**
     * "Bu uygulamaya basınca yerine hangi uygulama açılsın?" seçimi.
     * Listede, kendisi ve App Locker hariç tüm yüklü uygulamalar gösterilir;
     * en üstte "Yönlendirme yok (PIN sor)" seçeneği vardır.
     */
    private fun onRedirectClicked(app: AppInfo) {
        val pm = packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
        val candidates = pm.queryIntentActivities(launcherIntent, PackageManager.MATCH_DEFAULT_ONLY)
            .filter { it.activityInfo.packageName != packageName && it.activityInfo.packageName != app.packageName }
            .distinctBy { it.activityInfo.packageName }
            .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
            .sortedBy { it.second.lowercase() }

        val noneOption = getString(R.string.redirect_option_none)
        val labels = (listOf(noneOption) + candidates.map { it.second }).toTypedArray()

        AlertDialog.Builder(this)
            .setTitle(getString(R.string.pick_redirect_title_format, app.label))
            .setItems(labels) { _, which ->
                if (which == 0) {
                    prefs.setRedirectFor(app.packageName, null)
                    Toast.makeText(this, getString(R.string.redirect_cleared), Toast.LENGTH_SHORT).show()
                } else {
                    val (chosenPkg, chosenLabel) = candidates[which - 1]
                    prefs.setRedirectFor(app.packageName, chosenPkg)
                    Toast.makeText(
                        this,
                        getString(R.string.redirect_set_format, app.label, chosenLabel),
                        Toast.LENGTH_SHORT
                    ).show()
                }
                loadApps()
            }
            .show()
    }

    /** Panelden doğrudan gerçek uygulamayı aç (yönlendirme/PIN'i bu seferlik atla). */
    private fun openRealApp(app: AppInfo) {
        prefs.markUnlockedFor(app.packageName, durationMs = 8000L)
        val launchIntent = packageManager.getLaunchIntentForPackage(app.packageName)
        if (launchIntent != null) {
            startActivity(launchIntent)
        } else {
            Toast.makeText(this, getString(R.string.target_app_not_found), Toast.LENGTH_SHORT).show()
        }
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
}
