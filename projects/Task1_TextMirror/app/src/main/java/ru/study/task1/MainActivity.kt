package ru.study.task1

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.content.res.ColorStateList
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.View
import android.widget.*

class MainActivity : Activity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        screen("Текстовое зеркало", "Введите текст, и он сразу появится выше поля.")
        val output =
            label("", 26).apply {
                background = panel(ink, 28)
                setTextColor(mint)
                setPadding(dp(22), dp(24), dp(22), dp(24))
                gravity = android.view.Gravity.CENTER_VERTICAL
                hint = "Ваш текст"
                setHintTextColor(Color.rgb(159, 182, 199))
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(24) }
                minHeight = dp(164)
            }
        val input = field("Введите текст")
        input.addTextChangedListener(
            object : TextWatcher {
                override fun beforeTextChanged(
                    s: CharSequence?,
                    start: Int,
                    count: Int,
                    after: Int,
                ) {}

                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    output.text = s
                }

                override fun afterTextChanged(s: Editable?) {}
            }
        )
        input.setText(state?.getString("text") ?: "")
        mirrorInput = input
    }

    private lateinit var mirrorInput: EditText

    override fun onSaveInstanceState(out: Bundle) {
        out.putString("text", mirrorInput.text.toString())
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
            setPadding(dp(22), dp(30), dp(22), dp(22))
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

    private fun field(hintText: String, type: Int = InputType.TYPE_CLASS_TEXT): EditText =
        EditText(this).apply {
            hint = hintText
            inputType = type
            textSize = 17f
            setSingleLine(true)
            setTextColor(ink)
            setHintTextColor(muted)
            background = panel(paper, 16)
            setOnFocusChangeListener { _, focused ->
                background = panel(paper, 16).apply {
                    if (focused) setStroke(dp(2), Color.rgb(20, 163, 132))
                }
            }
            setPadding(dp(18), dp(12), dp(18), dp(12))
            minHeight = dp(58)
            root.addView(this, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })
        }
}
