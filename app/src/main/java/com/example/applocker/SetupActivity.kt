package com.example.applocker

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.applocker.databinding.ActivitySetupBinding

/**
 * İlk kurulum ekranı: kullanıcı iki şey belirler:
 *  1) PIN  -> kilitli uygulamaları açmak için kullanılır (LockScreenActivity).
 *  2) Gizli kod -> hesap makinesi ekranında yazılıp "=" ile locker paneline girmek için.
 * İkisi aynı olabilir ama farklı tutulması (örn. gizli kod 4 hane, PIN 6 hane) önerilir.
 */
class SetupActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySetupBinding
    private lateinit var prefs: PrefsManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySetupBinding.inflate(layoutInflater)
        setContentView(binding.root)
        prefs = PrefsManager(this)

        binding.btnSave.setOnClickListener { saveSetup() }
    }

    private fun saveSetup() {
        val pin = binding.inputPin.text.toString()
        val pinConfirm = binding.inputPinConfirm.text.toString()
        val secretCode = binding.inputSecretCode.text.toString()

        if (pin.length < 4) {
            toast(getString(R.string.error_pin_too_short)); return
        }
        if (pin != pinConfirm) {
            toast(getString(R.string.error_pin_mismatch)); return
        }
        if (secretCode.length < 3 || !secretCode.all { it.isDigit() }) {
            toast(getString(R.string.error_secret_invalid)); return
        }
        if (secretCode == pin) {
            toast(getString(R.string.error_secret_equals_pin)); return
        }

        prefs.setPin(pin)
        prefs.setSecretCode(secretCode)
        prefs.isSetupComplete = true

        toast(getString(R.string.setup_complete))
        startActivity(Intent(this, DashboardActivity::class.java))
        finish()
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}
