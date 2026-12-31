package com.truco30.app

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.widget.*
import android.text.InputType

class MainActivity : Activity() {
    private val green = Color.rgb(18, 60, 44)
    private val panel = Color.rgb(28, 82, 59)
    private val gold = Color.rgb(232, 199, 123)
    private val cream = Color.rgb(244, 239, 222)
    private var scoreA = 0
    private var scoreB = 0
    private var target = 30
    private val history = mutableListOf<Triple<Int, Int, Int>>()
    private lateinit var scoreTextA: TextView
    private lateinit var scoreTextB: TextView
    private lateinit var nameA: EditText
    private lateinit var nameB: EditText
    private lateinit var status: TextView
    private lateinit var barA: ProgressBar
    private lateinit var barB: ProgressBar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = green
        window.navigationBarColor = green
        render()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun label(s: String, size: Float, color: Int, bold: Boolean = false): TextView =
        TextView(this).apply {
            text = s; textSize = size; setTextColor(color)
            if (bold) setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
        }

    private fun button(s: String, onClick: () -> Unit): Button =
        Button(this).apply {
            text = s; textSize = 14f; isAllCaps = false
            setTextColor(Color.WHITE); setBackgroundColor(Color.rgb(48, 105, 77))
            setOnClickListener { onClick() }
        }

    private fun render() {
        val scroll = ScrollView(this)
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(18))
            setBackgroundColor(green)
        }
        scroll.addView(page)
        setContentView(scroll)

        page.addView(label("♠  TRUCO 30  ♥", 25f, gold, true), LinearLayout.LayoutParams(-1, dp(55)))
        page.addView(label("MARCADOR DIGITAL", 12f, cream), LinearLayout.LayoutParams(-1, dp(24)))

        val cards = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        page.addView(cards, LinearLayout.LayoutParams(-1, dp(230)))
        cards.addView(makeTeamCard("Nosotros", true), LinearLayout.LayoutParams(0, -1, 1f).apply { marginEnd = dp(5) })
        cards.addView(makeTeamCard("Ellos", false), LinearLayout.LayoutParams(0, -1, 1f).apply { marginStart = dp(5) })

        status = label("PARTIDA A 30 PUNTOS", 14f, gold, true)
        page.addView(status, LinearLayout.LayoutParams(-1, dp(48)))
        page.addView(label("SUMAR PUNTOS", 14f, cream, true), LinearLayout.LayoutParams(-1, dp(38)))

        val controls = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        page.addView(controls)
        controls.addView(scoreControls(true), LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(5) })
        controls.addView(scoreControls(false), LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(5) })

        val undoReset = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        page.addView(undoReset, LinearLayout.LayoutParams(-1, dp(60)))
        undoReset.addView(button("↶  DESHACER") { undo() }, LinearLayout.LayoutParams(0, dp(52), 1f).apply { marginEnd = dp(5) })
        undoReset.addView(button("NUEVA PARTIDA") { reset() }, LinearLayout.LayoutParams(0, dp(52), 1f).apply { marginStart = dp(5) })

        val targetRow = LinearLayout(this).apply { gravity = Gravity.CENTER; orientation = LinearLayout.HORIZONTAL }
        page.addView(targetRow, LinearLayout.LayoutParams(-1, dp(55)))
        targetRow.addView(label("JUGAR A:  ", 14f, cream, true))
        targetRow.addView(button("15") { target = 15; reset() })
        targetRow.addView(button("30") { target = 30; reset() })
        refresh()
    }

    private fun makeTeamCard(defaultName: String, first: Boolean): LinearLayout {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            setPadding(dp(8), dp(8), dp(8), dp(8)); setBackgroundColor(panel)
        }
        val name = EditText(this).apply {
            setText(defaultName); setTextColor(Color.WHITE); textSize = 16f
            gravity = Gravity.CENTER; setSingleLine(true)
            setBackgroundColor(Color.TRANSPARENT)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        }
        if (first) nameA = name else nameB = name
        box.addView(name, LinearLayout.LayoutParams(-1, dp(48)))
        val score = label("0", 54f, Color.WHITE, true)
        if (first) scoreTextA = score else scoreTextB = score
        box.addView(score, LinearLayout.LayoutParams(-1, dp(82)))
        val bar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = target; progress = 0
            progressTintList = android.content.res.ColorStateList.valueOf(gold)
        }
        if (first) barA = bar else barB = bar
        box.addView(bar, LinearLayout.LayoutParams(-1, dp(12)))
        box.addView(label("PUNTOS", 11f, cream), LinearLayout.LayoutParams(-1, dp(28)))
        return box
    }

    private fun scoreControls(first: Boolean): LinearLayout {
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(panel)
            setPadding(dp(6), dp(6), dp(6), dp(6))
        }
        col.addView(label(if (first) "NOSOTROS" else "ELLOS", 13f, gold, true), LinearLayout.LayoutParams(-1, dp(36)))
        listOf(1, 2, 3, 4, 5, 6).chunked(3).forEach { values ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            col.addView(row, LinearLayout.LayoutParams(-1, dp(53)))
            values.forEach { n ->
                row.addView(button("+$n") { add(first, n) }, LinearLayout.LayoutParams(0, dp(48), 1f).apply { setMargins(dp(2), dp(2), dp(2), dp(2)) })
            }
        }
        return col
    }

    private fun add(first: Boolean, points: Int) {
        if (scoreA >= target || scoreB >= target) return
        history.add(Triple(scoreA, scoreB, target))
        if (first) scoreA = (scoreA + points).coerceAtMost(target)
        else scoreB = (scoreB + points).coerceAtMost(target)
        refresh()
    }

    private fun undo() {
        if (history.isNotEmpty()) {
            val last = history.removeAt(history.lastIndex)
            scoreA = last.first; scoreB = last.second; target = last.third
            refresh()
        }
    }

    private fun reset() {
        scoreA = 0; scoreB = 0; history.clear()
        refresh()
    }

    private fun refresh() {
        scoreTextA.text = scoreA.toString()
        scoreTextB.text = scoreB.toString()
        barA.max = target; barB.max = target
        barA.progress = scoreA; barB.progress = scoreB
        val a = nameA.text.toString().ifBlank { "Nosotros" }
        val b = nameB.text.toString().ifBlank { "Ellos" }
        status.text = when {
            scoreA >= target -> "🏆 ¡$a GANÓ!"
            scoreB >= target -> "🏆 ¡$b GANÓ!"
            else -> "PARTIDA A $target PUNTOS"
        }
    }
}
