package com.example.cachecleaner

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

/**
 * "Hepsini Otomatik Temizle" sırasında hangi uygulamaların kuyrukta olduğunu
 * tutan, süreç genelinde PAYLAŞILAN tek bir durum (MainActivity ve
 * CacheClearAccessibilityService aynı anda bu nesneye bakar).
 */
object CleanupQueue {

    interface Listener {
        fun onProgress(remaining: Int, total: Int, currentPackage: String?)
        fun onFinished()
    }

    var listener: Listener? = null

    private val queue = mutableListOf<String>()
    private var total = 0
    private var startedAtMs = 0L

    var clicksForCurrent = 0
        private set

    val isActive: Boolean get() = queue.isNotEmpty()
    val currentTarget: String? get() = queue.firstOrNull()

    fun start(context: Context, packages: List<String>) {
        queue.clear()
        queue.addAll(packages)
        total = queue.size
        clicksForCurrent = 0
        startedAtMs = System.currentTimeMillis()
        listener?.onProgress(queue.size, total, queue.firstOrNull())
        launchCurrent(context)
    }

    fun registerClick() {
        clicksForCurrent++
    }

    fun elapsedMsForCurrent(): Long = System.currentTimeMillis() - startedAtMs

    /** Sıradaki uygulamaya geç (ya da kuyruk bittiyse bitir). */
    fun advance(context: Context) {
        if (queue.isNotEmpty()) queue.removeAt(0)
        clicksForCurrent = 0
        startedAtMs = System.currentTimeMillis()
        listener?.onProgress(queue.size, total, queue.firstOrNull())

        if (queue.isEmpty()) {
            listener?.onFinished()
            return
        }
        launchCurrent(context)
    }

    fun cancel() {
        queue.clear()
    }

    private fun launchCurrent(context: Context) {
        val pkg = queue.firstOrNull() ?: return
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", pkg, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
