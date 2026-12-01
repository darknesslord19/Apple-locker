package com.example.applocker

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.applocker.databinding.ActivityMainBinding

/**
 * Görünen tek ekran: gerçek, çalışan bir hesap makinesi.
 *
 * Gizli giriş: kullanıcı sadece RAKAMLARDAN oluşan (işlemsiz) gizli kodu yazıp
 * "=" tuşuna basarsa, bu normal bir hesaplama sonucu değil, locker paneline
 * giriş denemesi olarak değerlendirilir. Kod doğruysa Dashboard/Setup açılır;
 * yanlışsa hesap makinesi olduğu gibi çalışmaya devam eder (kullanıcı dışarıdan
 * hiçbir fark göremez).
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val engine = CalculatorEngine()
    private lateinit var prefs: PrefsManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        prefs = PrefsManager(this)

        setupButtons()
        updateDisplay()
    }

    private fun setupButtons() {
        val digitButtons = listOf(
            binding.btn0, binding.btn1, binding.btn2, binding.btn3, binding.btn4,
            binding.btn5, binding.btn6, binding.btn7, binding.btn8, binding.btn9
        )
        digitButtons.forEachIndexed { index, button ->
            button.setOnClickListener {
                engine.onDigit(('0' + index))
                updateDisplay()
            }
        }

        binding.btnDot.setOnClickListener { engine.onDot(); updateDisplay() }
        binding.btnPlus.setOnClickListener { engine.onOperator('+'); updateDisplay() }
        binding.btnMinus.setOnClickListener { engine.onOperator('-'); updateDisplay() }
        binding.btnMultiply.setOnClickListener { engine.onOperator('x'); updateDisplay() }
        binding.btnDivide.setOnClickListener { engine.onOperator('÷'); updateDisplay() }
        binding.btnClear.setOnClickListener { engine.onClear(); updateDisplay() }
        binding.btnBackspace.setOnClickListener { engine.onBackspace(); updateDisplay() }

        binding.btnEquals.setOnClickListener {
            val raw = engine.currentExpression()
            if (isPlainDigitSequence(raw) && tryUnlock(raw)) {
                // Gizli kod doğru: hesap makinesini sıfırla ki iz kalmasın.
                engine.onClear()
                updateDisplay()
                return@setOnClickListener
            }
            val result = engine.evaluate()
            binding.display.text = result
        }
    }

    private fun isPlainDigitSequence(text: String): Boolean =
        text.isNotEmpty() && text.all { it.isDigit() }

    /** true dönerse ilgili ekrana geçiş yapılmıştır. */
    private fun tryUnlock(code: String): Boolean {
        if (!prefs.isSetupComplete) {
            // İlk kurulum henüz yapılmadıysa herhangi bir sayı dizisi kurulumu açabilir
            // (ör. uygulamayı ilk kez açan kullanıcı). Kurulumdan sonra bu yol kapanır.
            startActivity(Intent(this, SetupActivity::class.java))
            return true
        }
        if (prefs.verifySecretCode(code)) {
            startActivity(Intent(this, DashboardActivity::class.java))
            return true
        }
        return false
    }

    private fun updateDisplay() {
        val expr = engine.currentExpression()
        binding.display.text = if (expr.isEmpty()) "0" else expr
    }
}
