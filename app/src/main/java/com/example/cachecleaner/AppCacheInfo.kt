package com.example.cachecleaner

import android.graphics.drawable.Drawable

data class AppCacheInfo(
    val packageName: String,
    val label: String,
    val icon: Drawable,
    /** null = boyut okunamadı (ör. "Kullanım erişimi" izni verilmemiş). */
    val cacheBytes: Long?,
    var selected: Boolean = true
)
