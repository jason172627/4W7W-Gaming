package com.w7w.gaming

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.View
import kotlin.math.min

class CrosshairView(
    context: Context,
    private val style: Int,
    color: Int,
) : View(context) {
    private val d = resources.displayMetrics.density
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.SQUARE
        strokeJoin = Paint.Join.ROUND
        strokeWidth = 2.0f * d
    }
    private val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = 0xCC000000.toInt()
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.SQUARE
        strokeJoin = Paint.Join.ROUND
        strokeWidth = 4.4f * d
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; style = Paint.Style.FILL }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val u = min(width, height) / 24f
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) {
            canvas.drawLine(cx+x1*u, cy+y1*u, cx+x2*u, cy+y2*u, outline)
            canvas.drawLine(cx+x1*u, cy+y1*u, cx+x2*u, cy+y2*u, stroke)
        }
        fun ring(radius: Float) {
            canvas.drawCircle(cx,cy,radius*u,outline)
            canvas.drawCircle(cx,cy,radius*u,stroke)
        }
        fun dot(radius: Float) { canvas.drawCircle(cx,cy,radius*u,fill) }
        // Order matches GG Game Space's selector: Dot, Square Cross,
        // Circle Cross, Circle, Cross, Dot Only.
        when (style.coerceIn(1,6)) {
            1 -> { // Dot: center dot with four corner brackets
                dot(2f)
                line(-10f,-6f,-10f,-10f); line(-10f,-10f,-6f,-10f)
                line(10f,-6f,10f,-10f); line(10f,-10f,6f,-10f)
                line(-10f,6f,-10f,10f); line(-10f,10f,-6f,10f)
                line(10f,6f,10f,10f); line(10f,10f,6f,10f)
            }
            2 -> { // Square Cross
                line(-10f,-5f,-10f,-10f); line(-10f,-10f,-5f,-10f)
                line(10f,-5f,10f,-10f); line(10f,-10f,5f,-10f)
                line(-10f,5f,-10f,10f); line(-10f,10f,-5f,10f)
                line(10f,5f,10f,10f); line(10f,10f,5f,10f)
                line(0f,-3f,0f,-1.5f); line(0f,1.5f,0f,3f)
                line(-3f,0f,-1.5f,0f); line(1.5f,0f,3f,0f)
            }
            3 -> { // Circle Cross
                ring(9f)
                line(0f,-3.2f,0f,3.2f)
                line(-3.2f,0f,3.2f,0f)
            }
            4 -> ring(9f) // Circle
            5 -> { // Cross
                line(0f,-10f,0f,-2.2f); line(0f,2.2f,0f,10f)
                line(-10f,0f,-2.2f,0f); line(2.2f,0f,10f,0f)
            }
            6 -> dot(2f) // Dot Only
        }
    }
}