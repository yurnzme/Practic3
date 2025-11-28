package com.example.solarcalculator

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.text.DecimalFormat
import kotlin.math.*

class MainActivity : AppCompatActivity() {

    private lateinit var etPc: EditText
    private lateinit var etSigma1: EditText
    private lateinit var etSigma2: EditText
    private lateinit var etPrice: EditText

    private lateinit var btnCalculate: Button
    private lateinit var btnReset: Button

    private lateinit var tvResults: TextView

    private val df = DecimalFormat("#,##0.0000")
    private val df2 = DecimalFormat("#,##0.00")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        initViews()
        setupListeners()
    }

    private fun initViews() {
        etPc = findViewById(R.id.etPc)
        etSigma1 = findViewById(R.id.etSigma1)
        etSigma2 = findViewById(R.id.etSigma2)
        etPrice = findViewById(R.id.etPrice)

        btnCalculate = findViewById(R.id.btnCalculate)
        btnReset = findViewById(R.id.btnReset)

        tvResults = findViewById(R.id.tvResults)
    }

    private fun setupListeners() {
        btnCalculate.setOnClickListener {
            calculateResults()
        }

        btnReset.setOnClickListener {
            resetFields()
        }

        val textWatcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                btnCalculate.isEnabled = areAllFieldsFilled()
            }
        }

        etPc.addTextChangedListener(textWatcher)
        etSigma1.addTextChangedListener(textWatcher)
        etSigma2.addTextChangedListener(textWatcher)
        etPrice.addTextChangedListener(textWatcher)
    }

    private fun areAllFieldsFilled(): Boolean {
        return etPc.text.isNotEmpty() &&
                etSigma1.text.isNotEmpty() &&
                etSigma2.text.isNotEmpty() &&
                etPrice.text.isNotEmpty()
    }

    private fun calculateResults() {
        try {
            val pc = etPc.text.toString().toDouble()
            val sigma1 = etSigma1.text.toString().toDouble()
            val sigma2 = etSigma2.text.toString().toDouble()
            val price = etPrice.text.toString().toDouble()

            val calculator = SolarCalculator()

            // Розрахунок для σ1
            val p1_1 = pc - pc * 0.05
            val p2_1 = pc + pc * 0.05
            val deltaW1 = calculator.calculateIntegral(p1_1, p2_1, pc, sigma1)

            val wp1 = pc * deltaW1 * 24 / 1000  // МВт·год -> кВт·год
            val p1 = wp1 * price

            val wsh1 = pc * (1 - deltaW1) * 24 / 1000
            val sh1 = wsh1 * price * 0.3  // Штраф 30%

            val cp1 = p1 - sh1

            // Розрахунок для σ2
            val p1_2 = pc - pc * 0.05
            val p2_2 = pc + pc * 0.05
            val deltaW2 = calculator.calculateIntegral(p1_2, p2_2, pc, sigma2)

            val wp2 = pc * deltaW2 * 24 / 1000
            val p2 = wp2 * price

            val wsh2 = pc * (1 - deltaW2) * 24 / 1000
            val sh2 = wsh2 * price * 0.3

            val cp2 = p2 - sh2

            val results = buildString {
                appendLine("ДЛЯ σ₁ = $sigma1 МВт:\n")

                appendLine("P₁ = ${df2.format(p1_1)} МВт")
                appendLine("P₂ = ${df2.format(p2_1)} МВт\n")

                appendLine("δw₁ = ${df.format(deltaW1)}")
                appendLine("(${df2.format(deltaW1 * 100)}%)\n")

                appendLine("Wп₁ = ${df2.format(wp1)} кВт·год")
                appendLine("П₁ = ${df2.format(p1)} грн\n")

                appendLine("Wш₁ = ${df2.format(wsh1)} кВт·год")
                appendLine("Ш₁ = ${df2.format(sh1)} грн\n")

                appendLine("ЧП₁ = ${df2.format(cp1)} грн")

                appendLine("ДЛЯ σ₂ = $sigma2 МВт:\n")

                appendLine("P₁ = ${df2.format(p1_2)} МВт")
                appendLine("P₂ = ${df2.format(p2_2)} МВт\n")

                appendLine("δw₂ = ${df.format(deltaW2)}")
                appendLine("(${df2.format(deltaW2 * 100)}%)\n")

                appendLine("Wп₂ = ${df2.format(wp2)} кВт·год")
                appendLine("П₂ = ${df2.format(p2)} грн\n")

                appendLine("Wш₂ = ${df2.format(wsh2)} кВт·год")
                appendLine("Ш₂ = ${df2.format(sh2)} грн\n")

                appendLine("ЧП₂ = ${df2.format(cp2)} грн")

                val diff = cp2 - cp1
                if (diff > 0) {
                    appendLine("При σ₂ прибуток більший на ${df2.format(diff)} грн")
                } else if (diff < 0) {
                    appendLine("При σ₁ прибуток більший на ${df2.format(abs(diff))} грн")
                } else {
                    appendLine("Прибуток однаковий")
                }
            }

            tvResults.text = results

        } catch (e: NumberFormatException) {
            tvResults.text = "Помилка: введіть коректні числові значення"
        }
    }

    private fun resetFields() {
        etPc.text.clear()
        etSigma1.text.clear()
        etSigma2.text.clear()
        etPrice.text.clear()

        tvResults.text = "Введіть дані та натисніть кнопку \"Розрахувати\" для отримання результатів"

        btnCalculate.isEnabled = false
    }
}

class SolarCalculator {

    private fun normalDistribution(x: Double, mean: Double, sigma: Double): Double {
        val coefficient = 1.0 / (sigma * sqrt(2 * PI))
        val exponent = -0.5 * ((x - mean) / sigma).pow(2)
        return coefficient * exp(exponent)
    }

    fun calculateIntegral(p1: Double, p2: Double, pc: Double, sigma: Double): Double {
        val n = 1000
        val h = (p2 - p1) / n

        var sum = normalDistribution(p1, pc, sigma) + normalDistribution(p2, pc, sigma)

        for (i in 1 until n) {
            val x = p1 + i * h
            sum += if (i % 2 == 0) {
                2 * normalDistribution(x, pc, sigma)
            } else {
                4 * normalDistribution(x, pc, sigma)
            }
        }

        return (h / 3) * sum
    }
}