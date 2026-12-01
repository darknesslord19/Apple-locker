package com.example.cachecleaner

import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.cachecleaner.databinding.ActivityMainBinding
import com.google.android.material.snackbar.Snackbar

class MainActivity : AppCompatActivity(), CleanupQueue.Listener {

    private lateinit var binding: ActivityMainBinding
    private lateinit var adapter: AppCacheAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.versionLabel.text = "v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})"

        binding.recyclerApps.layoutManager = LinearLayoutManager(this)
        loadApps()

        binding.btnClearOwnCache.setOnClickListener { clearOwnCache() }
        binding.btnUsageAccess.setOnClickListener {
            startActivity(CacheScanner.usageAccessSettingsIntent())
            showMessage(getString(R.string.usage_access_hint))
        }
        binding.btnAccessibility.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            showMessage(getString(R.string.accessibility_instructions))
        }
        binding.btnCleanAll.setOnClickListener { startCleanAll() }
        binding.btnXiaomiHelp.setOnClickListener { showXiaomiHelpDialog() }

        CleanupQueue.listener = this
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
        if (CleanupQueue.isActive) {
            showProgress(CleanupQueue.currentTarget)
        }
    }

    /**
     * Toast, bazı OEM'lerde (özellikle MIUI) "arka planda açılır pencere" izni
     * kapalıyken sessizce hiç gösterilmez. Snackbar uygulamanın kendi
     * pencere hiyerarşisi içinde çizildiği için bu kısıtlamadan etkilenmez,
     * bu yüzden kullanıcı geri bildirimi için Toast yerine bunu kullanıyoruz.
     */
    private fun showMessage(text: String, long: Boolean = true) {
        try {
            Snackbar.make(
                binding.rootLayout,
                text,
                if (long) Snackbar.LENGTH_LONG else Snackbar.LENGTH_SHORT
            ).show()
        } catch (e: Exception) {
            // Snackbar gösterilemese bile uygulama akışı kesilmesin
        }
    }

    private fun refreshStatus() {
        try {
            val usageOk = CacheScanner.hasUsageAccess(this)
            val accessibilityOk = isAccessibilityServiceEnabled()
            binding.statusText.text = buildString {
                append(if (usageOk) getString(R.string.status_usage_granted) else getString(R.string.status_usage_denied))
                append("\n")
                append(if (accessibilityOk) getString(R.string.status_accessibility_granted) else getString(R.string.status_accessibility_denied))
            }
        } catch (e: Exception) {
            // durum metni opsiyonel bir yardımcı; hata olursa sessizce geç
        }
    }

    private fun showXiaomiHelpDialog() {
        try {
            AlertDialog.Builder(this)
                .setTitle(R.string.xiaomi_dialog_title)
                .setMessage(R.string.xiaomi_dialog_message)
                .setPositiveButton(R.string.xiaomi_dialog_open) { _, _ -> openXiaomiAppSettings() }
                .setNegativeButton(R.string.xiaomi_dialog_close, null)
                .show()
        } catch (e: Exception) {
            // dialog açılamazsa doğrudan ayarlara gitmeyi dene
            openXiaomiAppSettings()
        }
    }

    private fun openXiaomiAppSettings() {
        // Önce MIUI'ye özgü "izinleri yönet" ekranını açmayı dene; yoksa standart
        // uygulama detayları ekranına düş.
        val miuiIntent = Intent("miui.intent.action.APP_PERM_EDITOR").apply {
            setClassName(
                "com.miui.securitycenter",
                "com.miui.permcenter.permissions.PermissionsEditorActivity"
            )
            putExtra("extra_pkgname", packageName)
        }
        try {
            startActivity(miuiIntent)
            return
        } catch (e: ActivityNotFoundException) {
            // bu cihazda/MIUI sürümünde yok, standart ekrana düş
        } catch (e: Exception) {
            // beklenmeyen bir hata, yine standart ekrana düş
        }
        try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
            }
            startActivity(intent)
        } catch (e: Exception) {
            showMessage(getString(R.string.error_generic))
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (CleanupQueue.listener === this) CleanupQueue.listener = null
    }

    private fun loadApps() {
        val apps = try {
            CacheScanner.getAppCacheInfos(this).toMutableList()
        } catch (e: Exception) {
            showMessage(getString(R.string.error_loading_apps))
            mutableListOf()
        }
        adapter = AppCacheAdapter(
            apps = apps,
            onSelectedChanged = { _, _ -> /* seçim durumu AppCacheInfo içinde tutuluyor */ },
            onClearClick = { app -> openAppStorageSettings(app) }
        )
        binding.recyclerApps.adapter = adapter
    }

    private fun clearOwnCache() {
        try {
            val sizeBefore = folderSize(cacheDir) + folderSize(externalCacheDir)
            cacheDir.deleteRecursively()
            externalCacheDir?.deleteRecursively()
            showMessage(getString(R.string.own_cache_cleared_format, CacheScanner.formatBytes(sizeBefore)), long = false)
        } catch (e: Exception) {
            showMessage(getString(R.string.error_generic), long = false)
        }
    }

    private fun folderSize(dir: java.io.File?): Long {
        if (dir == null || !dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    private fun openAppStorageSettings(app: AppCacheInfo) {
        try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", app.packageName, null)
            }
            startActivity(intent)
        } catch (e: Exception) {
            showMessage(getString(R.string.error_generic), long = false)
        }
    }

    private fun startCleanAll() {
        if (!::adapter.isInitialized) return
        try {
            if (!isAccessibilityServiceEnabled()) {
                showMessage(getString(R.string.accessibility_not_enabled))
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                return
            }

            val selectedPackages = adapter.getApps().filter { it.selected }.map { it.packageName }
            if (selectedPackages.isEmpty()) {
                showMessage(getString(R.string.no_apps_selected), long = false)
                return
            }

            CleanupQueue.start(this, selectedPackages)
        } catch (e: Exception) {
            showMessage(getString(R.string.error_generic), long = false)
        }
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val expectedComponent = ComponentName(this, CacheClearAccessibilityService::class.java)
        val enabledServices = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabledServices)
        for (componentString in splitter) {
            val component = ComponentName.unflattenFromString(componentString)
            if (component != null && component == expectedComponent) return true
        }
        return false
    }

    // ---- CleanupQueue.Listener ----

    override fun onProgress(remaining: Int, total: Int, currentPackage: String?) {
        runOnUiThread { showProgress(currentPackage, remaining, total) }
    }

    override fun onFinished() {
        runOnUiThread {
            binding.progressText.visibility = android.view.View.GONE
            showMessage(getString(R.string.cleaning_finished), long = false)
            loadApps() // boyutları tazele
        }
    }

    private fun showProgress(currentPackage: String?, remaining: Int = -1, total: Int = -1) {
        if (currentPackage == null) {
            binding.progressText.visibility = android.view.View.GONE
            return
        }
        val label = runCatching {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(currentPackage, 0))
        }.getOrNull()?.toString() ?: currentPackage

        binding.progressText.visibility = android.view.View.VISIBLE
        binding.progressText.text = if (remaining >= 0 && total >= 0) {
            getString(R.string.cleaning_progress_format, remaining, total, label)
        } else {
            label
        }
    }
}
