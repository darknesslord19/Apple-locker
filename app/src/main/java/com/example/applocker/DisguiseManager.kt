package com.example.applocker

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/**
 * Not Defteri gizli simgesini ana ekranda gösterip gizlemekten sorumlu.
 *
 * Android, çalışma zamanında rastgele yeni bir launcher ikonu "oluşturmana"
 * izin vermez; bunun yerine manifest'te tanımlı bir <activity-alias> bileşenini
 * aç/kapat yapabilirsin (setComponentEnabledSetting). Bu yüzden "Not Defteri"
 * simgesi manifestte NotesDisguiseAlias olarak önceden tanımlı, başlangıçta
 * kapalı (disabled) durumda; kullanıcı bir uygulamaya bu simgeyi atadığında
 * burada etkinleştiriyoruz.
 */
object DisguiseManager {

    private fun notesAliasComponent(context: Context) =
        ComponentName(context.packageName, "com.example.applocker.NotesDisguiseAlias")

    fun enableNotesDisguise(context: Context, targetPackage: String) {
        PrefsManager(context).setNotesDisguiseTarget(targetPackage)
        setAliasEnabled(context, notesAliasComponent(context), enabled = true)
    }

    fun disableNotesDisguise(context: Context) {
        PrefsManager(context).setNotesDisguiseTarget(null)
        setAliasEnabled(context, notesAliasComponent(context), enabled = false)
    }

    fun isNotesDisguiseEnabled(context: Context): Boolean =
        PrefsManager(context).getNotesDisguiseTarget() != null

    private fun setAliasEnabled(context: Context, component: ComponentName, enabled: Boolean) {
        val newState = if (enabled) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        } else {
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        }
        context.packageManager.setComponentEnabledSetting(
            component,
            newState,
            PackageManager.DONT_KILL_APP
        )
    }
}
