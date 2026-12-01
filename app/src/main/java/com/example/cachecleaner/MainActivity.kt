package com.example.cachecleaner

import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.cachecleaner.databinding.ActivityMainBinding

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
            Toast.makeText(this, getString(R.string.usage_access_hint), Toast.LENGTH_LONG).show()
        }
        binding.btnAccessibility.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            Toast.makeText(this, getString(R.string.accessibility_instructions), Toast.LENGTH_LONG).show()
        }
        binding.btnCleanAll.setOnClickListener { startCleanAll() }

        CleanupQueue.listener = this
    }

    override fun onResume() {
        super.onResume()
        if (CleanupQueue.isActive) {
            showProgress(CleanupQueue.currentTarget)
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
            Toast.makeText(this, getString(R.string.error_loading_apps), Toast.LENGTH_LONG).show()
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
            Toast.makeText(
                this,
                getString(R.string.own_cache_cleared_format, CacheScanner.formatBytes(sizeBefore)),
                Toast.LENGTH_SHORT
            ).show()
        } catch (e: Exception) {
            Toast.makeText(this, getString(R.string.error_generic), Toast.LENGTH_SHORT).show()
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
            Toast.makeText(this, getString(R.string.error_generic), Toast.LENGTH_SHORT).show()
        }
    }

    private fun startCleanAll() {
        if (!::adapter.isInitialized) return
        try {
            if (!isAccessibilityServiceEnabled()) {
                Toast.makeText(this, getString(R.string.accessibility_not_enabled), Toast.LENGTH_LONG).show()
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                return
            }

            val selectedPackages = adapter.getApps().filter { it.selected }.map { it.packageName }
            if (selectedPackages.isEmpty()) {
                Toast.makeText(this, getString(R.string.no_apps_selected), Toast.LENGTH_SHORT).show()
                return
            }

            CleanupQueue.start(this, selectedPackages)
        } catch (e: Exception) {
            Toast.makeText(this, getString(R.string.error_generic), Toast.LENGTH_SHORT).show()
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
            Toast.makeText(this, getString(R.string.cleaning_finished), Toast.LENGTH_SHORT).show()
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
