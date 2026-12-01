package com.example.applocker

import android.graphics.drawable.Drawable

data class AppInfo(
    val packageName: String,
    val label: String,
    val icon: Drawable,
    var locked: Boolean,
    /** Bu uygulamanın simgesine basınca yerine hangi uygulamanın açılacağı (null = yönlendirme yok, PIN kilidi geçerli). */
    var redirectTargetPackage: String? = null,
    var redirectTargetLabel: String? = null
)
