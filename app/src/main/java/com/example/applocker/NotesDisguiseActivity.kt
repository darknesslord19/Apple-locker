package com.example.applocker

import android.content.SharedPreferences
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.applocker.databinding.ActivityNotesDisguiseBinding

/**
 * "Not Defteri" olarak görünen simgenin açtığı ekran.
 *
 * Gerçekten çalışan bir not defteridir: yazdığın metin cihazda saklanır,
 * tekrar açtığında aynen karşına çıkar. Gizli giriş aynı mantıkla çalışır:
 * eğer not alanına SADECE PIN'i yazıp "Kaydet"e basarsan, bu normal bir not
 * kaydetme işlemi olarak değil, bu simgeye atanmış uygulamayı (ör. WhatsApp)
 * açma isteği olarak değerlendirilir. PIN yanlışsa (veya not PIN formatında
 * değilse) normal şekilde not olarak kaydedilir; dışarıdan hiçbir fark
 * görünmez.
 */
class NotesDisguiseActivity : AppCompatActivity() {

    private lateinit var binding: ActivityNotesDisguiseBinding
    private lateinit var prefs: PrefsManager
    private lateinit var notePrefs: SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityNotesDisguiseBinding.inflate(layoutInflater)
        setContentView(binding.root)
        prefs = PrefsManager(this)
        // Not içeriği hassas olmadığı için normal (şifresiz) SharedPreferences yeterli.
        notePrefs = getSharedPreferences("fake_notes_content", MODE_PRIVATE)

        binding.noteText.setText(notePrefs.getString(KEY_NOTE_TEXT, ""))

        binding.btnSave.setOnClickListener { onSaveClicked() }
    }

    private fun onSaveClicked() {
        val text = binding.noteText.text.toString()

        val targetPackage = prefs.getNotesDisguiseTarget()
        if (targetPackage != null && isPlainDigitSequence(text) && prefs.verifyPin(text)) {
            unlockAndLaunch(targetPackage)
            return
        }

        // Normal davranış: gerçekten not olarak kaydet.
        notePrefs.edit().putString(KEY_NOTE_TEXT, text).apply()
        Toast.makeText(this, getString(R.string.note_saved), Toast.LENGTH_SHORT).show()
    }

    private fun isPlainDigitSequence(text: String): Boolean =
        text.isNotEmpty() && text.all { it.isDigit() }

    private fun unlockAndLaunch(targetPackage: String) {
        prefs.markUnlockedFor(targetPackage, durationMs = 5000L)
        val launchIntent = packageManager.getLaunchIntentForPackage(targetPackage)
        if (launchIntent != null) {
            // Not alanını temizleyelim ki PIN ekranda iz bırakmasın.
            binding.noteText.text?.clear()
            startActivity(launchIntent)
        } else {
            Toast.makeText(this, getString(R.string.target_app_not_found), Toast.LENGTH_SHORT).show()
        }
        finish()
    }

    companion object {
        private const val KEY_NOTE_TEXT = "note_text"
    }
}
