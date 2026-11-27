package ru.study.task2

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*

class MainActivity : Activity() {
    private val calculator = Calculator()
    private lateinit var display: TextView

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        calculator.restore(state?.getStringArrayList("calc"))
        screen("Калькулятор", "")
        display =
            label(calculator.display.replace('.', ','), 48).apply {
                gravity = Gravity.END or Gravity.CENTER_VERTICAL
                setAutoSizeTextTypeUniformWithConfiguration(12, 48, 1, android.util.TypedValue.COMPLEX_UNIT_SP)
                maxLines = 1
                layoutParams = LinearLayout.LayoutParams(-1, dp(114)).apply { bottomMargin = dp(14) }
                setPadding(dp(20), 0, dp(20), 0)
                background = panel(ink, 28)
                setTextColor(mint)
            }
        listOf(
                listOf("%", "CE", "C", "⌫", "÷"),
                listOf("7", "8", "9", "×"),
                listOf("4", "5", "6", "−"),
                listOf("1", "2", "3", "+"),
                listOf("±", "0", ",", "="),
            )
            .forEach { keys ->
                val row = LinearLayout(this).apply { minimumHeight = dp(62) }
                root.addView(row, LinearLayout.LayoutParams(-1, 0, 1f))
                // Keep the operator column aligned across all five rows.
                val controls = LinearLayout(this)
                row.addView(controls, LinearLayout.LayoutParams(0, -1, 3f))
                keys.forEachIndexed { index, key ->
                    val parent = if (index == keys.lastIndex) row else controls
                    parent.addView(
                        Button(this).apply {
                            text = key
                            textSize = if (keys.size == 5 && index < 4) 22f else 26f
                            maxLines = 1
                            val operator = key in listOf("÷", "×", "−", "+")
                            val fill = when {
                                key == "=" -> mint
                                operator -> ink
                                key in listOf("%", "CE", "C", "⌫") -> pale
                                else -> paper
                            }
                            style(fill)
                            setTextColor(if (operator) Color.WHITE else ink)
                            isAllCaps = false
                            setOnClickListener {
                                calculator.press(key)
                                this@MainActivity.display.text = calculator.display.replace('.', ',')
                            }
                        },
                        keyLayout(),
                    )
                }
            }
    }

    private fun keyLayout() = LinearLayout.LayoutParams(0, -1, 1f).apply {
        setMargins(dp(4), dp(4), dp(4), dp(4))
    }

    override fun onSaveInstanceState(out: Bundle) {
        out.putStringArrayList("calc", calculator.save())
        super.onSaveInstanceState(out)
    }

    private lateinit var root: LinearLayout

    private val ink = Color.rgb(10, 32, 52)
    private val mint = Color.rgb(55, 222, 179)
    private val paper = Color.rgb(244, 245, 249)
    private val pale = Color.rgb(213, 248, 238)
    private val muted = Color.rgb(84, 101, 119)

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun panel(fill: Int, radius: Int) = GradientDrawable().apply {
        setColor(fill)
        cornerRadius = dp(radius).toFloat()
    }

    private fun screen(title: String, subtitle: String) {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val inset = dp(if (resources.configuration.screenWidthDp < 360) 10 else 22)
            setPadding(inset, dp(30), inset, dp(22))
        }
        val frame = FrameLayout(this).apply {
            fitsSystemWindows = true
            setBackgroundColor(Color.WHITE)
            addView(ScrollView(context).apply {
                isFillViewport = true
                addView(root)
            })
        }
        window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        setContentView(frame)
        root.addView(View(this).apply { background = panel(mint, 4) }, dp(44), dp(7))
        label(title, 32).apply {
            setTypeface(null, Typeface.BOLD)
            setPadding(0, dp(12), 0, dp(16))
        }
        if (subtitle.isNotBlank()) label(subtitle, 16).apply {
            setTextColor(muted)
            setPadding(0, 0, 0, dp(22))
        }
    }

    private fun label(value: String, size: Int): TextView =
        TextView(this).apply {
            text = value
            textSize = size.toFloat()
            setTextColor(ink)
            root.addView(this)
        }

    private fun Button.style(fill: Int) {
        stateListAnimator = null
        background = RippleDrawable(ColorStateList.valueOf(0x33009988), panel(fill, 18), null)
        setPadding(0, 0, 0, 0)
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
}
