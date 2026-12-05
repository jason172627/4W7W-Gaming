package com.w7w.gaming

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.DashPathEffect
import android.graphics.RectF
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

/** Feature-only radial menu modeled on the GG Game Space panel. */
class FloatingMenuPanel(context: Context, actions: Actions) : FrameLayout(context) {
    data class Actions(
        val home: () -> Unit,
        val settings: () -> Unit,
        val close: () -> Unit,
        val editKeymap: () -> Unit,
        val keymapSettings: () -> Unit,
        val macro: () -> Unit,
        val crosshair: () -> Unit,
        val soundEffect: () -> Unit,
        val toggleKeymap: () -> Unit
    )

    private val scale = resources.displayMetrics.heightPixels / 720f
    private fun dp(v: Int) = (v * scale).toInt()

    init {
        addView(MenuBackdrop(context), LayoutParams(-1, -1))

        addView(topButton("⌂", "Home", actions.home),
            LayoutParams(dp(58), dp(58), Gravity.TOP or Gravity.START).apply {
                leftMargin = dp(36); topMargin = dp(34)
            })
        addView(topButton("⚙", "Settings", actions.settings),
            LayoutParams(dp(58), dp(58), Gravity.TOP or Gravity.START).apply {
                leftMargin = dp(216); topMargin = dp(34)
            })
        addView(topButton("×", "Close menu", actions.close),
            LayoutParams(dp(42), dp(42), Gravity.TOP or Gravity.END).apply {
                rightMargin = dp(18); topMargin = dp(18)
            })

        val rows = listOf(
            listOf(Triple("Edit keymap", "⌖", actions.editKeymap), Triple("Keymap Settings", "⚙", actions.keymapSettings)),
            listOf(Triple("Macro", "≋", actions.macro), Triple("Virtual Crosshair", "⊕", actions.crosshair)),
            listOf(Triple("Sound effect", "♫", actions.soundEffect), Triple("Start / Stop Keymap", "▶", actions.toggleKeymap))
        )
        val grid = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            clipChildren = false
            clipToPadding = false
        }
        rows.forEach { row ->
            val line = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            row.forEach { item ->
                line.addView(featureTile(item.first, item.second, item.third),
                    LinearLayout.LayoutParams(dp(170), dp(166)))
            }
            grid.addView(line, LinearLayout.LayoutParams(-2, dp(166)))
        }
        addView(grid, LayoutParams(-2, -2, Gravity.TOP or Gravity.START).apply {
            leftMargin = dp(22)
            topMargin = dp(145)
        })
    }

    private fun topButton(symbol: String, description: String, action: () -> Unit): View =
        TextView(context).apply {
            text = symbol
            textSize = 31f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            contentDescription = description
            background = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.OVAL
                setColor(0x99201812.toInt())
                setStroke(dp(1), 0x44ffffff)
            }
            setOnClickListener { action() }
        }

    private fun featureTile(label: String, symbol: String, action: () -> Unit): View =
        LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            setOnClickListener { action() }
            addView(HexIcon(context, symbol), LinearLayout.LayoutParams(dp(86), dp(92)))
            addView(TextView(context).apply {
                text = label
                textSize = 13f
                gravity = Gravity.CENTER
                setTextColor(Color.WHITE)
                setPadding(dp(2), dp(5), dp(2), 0)
            }, LinearLayout.LayoutParams(-1, dp(38)))
        }

    private inner class MenuBackdrop(context: Context) : View(context) {
        private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = dp(5).toFloat()
            color = 0xfff3dfcf.toInt()
            pathEffect = DashPathEffect(floatArrayOf(dp(5).toFloat(), dp(7).toFloat()), 0f)
        }
        private val accent = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = dp(5).toFloat()
            color = 0xffff7518.toInt()
        }
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val h = height.toFloat()
            val radius = h * 1.02f
            val cx = dp(8).toFloat()
            val cy = h / 2f
            fill.shader = RadialGradient(
                cx + radius * .40f, cy, radius * 1.05f,
                intArrayOf(0xffa65313.toInt(), 0xff4b260f.toInt(), 0xff090a0d.toInt()),
                floatArrayOf(0f, .62f, 1f), Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, width.toFloat(), h, fill)
            fill.shader = null
            val oval = RectF(cx-radius, cy-radius, cx+radius, cy+radius)
            canvas.drawArc(oval, -74f, 148f, false, ring)
            canvas.drawArc(oval, -62f, 124f, false, accent)
            val inner = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = dp(1).toFloat()
                color = 0x33ffffff
            }
            canvas.drawArc(RectF(oval.left+dp(18), oval.top+dp(18), oval.right-dp(18), oval.bottom-dp(18)),
                -72f, 144f, false, inner)
        }
    }

    private inner class HexIcon(context: Context, private val symbol: String) : View(context) {
        private val shape = Paint(Paint.ANTI_ALIAS_FLAG)
        private val glyph = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            textSize = dp(35).toFloat()
            typeface = Typeface.DEFAULT
        }
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            val path = Path().apply {
                moveTo(w*.5f, h*.04f)
                lineTo(w*.91f, h*.27f)
                lineTo(w*.91f, h*.73f)
                lineTo(w*.5f, h*.96f)
                lineTo(w*.09f, h*.73f)
                lineTo(w*.09f, h*.27f)
                close()
            }
            shape.style = Paint.Style.FILL
            shape.color = 0xff17191d.toInt()
            canvas.drawPath(path, shape)
            shape.style = Paint.Style.STROKE
            shape.strokeWidth = dp(2).toFloat()
            shape.color = 0xfff08a25.toInt()
            canvas.drawPath(path, shape)
            shape.color = 0x99ffffff.toInt()
            shape.strokeWidth = dp(1).toFloat()
            canvas.drawLine(w*.5f,h*.04f,w*.91f,h*.27f,shape)
            canvas.drawLine(w*.5f,h*.04f,w*.09f,h*.27f,shape)
            glyph.textSize = dp(34).toFloat()
            canvas.drawText(symbol, w/2f, h*.62f, glyph)
        }
    }
}
