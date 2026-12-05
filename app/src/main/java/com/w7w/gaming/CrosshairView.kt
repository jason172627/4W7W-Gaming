package com.w7w.gaming

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.View
import kotlin.math.min

class CrosshairView(context: Context, private val style: Int) : View(context) {
    private val d = resources.displayMetrics.density
    private val p = Paint(3).apply { color = -1; strokeWidth = 2.2f*d; style = Paint.Style.STROKE; strokeCap = Paint.Cap.SQUARE }
    private val shadow = Paint(3).apply { color = 0xCC000000.toInt(); strokeWidth = 4.5f*d; style = Paint.Style.STROKE; strokeCap = Paint.Cap.SQUARE }
    private val fill = Paint(3).apply { color = -1; style = Paint.Style.FILL }
    override fun onDraw(c: Canvas) {
        val x=width/2f; val y=height/2f; val u=min(width,height)/24f
        fun line(a:Float,b:Float,e:Float,f:Float) {
            c.drawLine(x+a*u,y+b*u,x+e*u,y+f*u,shadow); c.drawLine(x+a*u,y+b*u,x+e*u,y+f*u,p)
        }
        fun dot(r:Float) { c.drawCircle(x,y,r*u,shadow); c.drawCircle(x,y,r*u,fill) }
        when(style.coerceIn(1,6)) {
            1 -> { val r=9f; val q=5f
                line(-r,-q,-r,-r);line(-r,-r,-q,-r);line(r,-q,r,-r);line(r,-r,q,-r)
                line(-r,q,-r,r);line(-r,r,-q,r);line(r,q,r,r);line(r,r,q,r);dot(1.5f)
            }
            2 -> { val r=10f
                line(-r,-r,-6f,-r);line(-r,-r,-r,-6f);line(r,-r,6f,-r);line(r,-r,r,-6f)
                line(-r,r,-6f,r);line(-r,r,-r,6f);line(r,r,6f,r);line(r,r,r,6f)
                line(-3f,0f,-1.5f,0f);line(1.5f,0f,3f,0f);line(0f,-3f,0f,-1.5f);line(0f,1.5f,0f,3f)
            }
            3 -> { val r=9f
                line(-r,-4f,-r,-r);line(-r,-r,-4f,-r);line(r,-4f,r,-r);line(r,-r,4f,-r)
                line(-r,4f,-r,r);line(-r,r,-4f,r);line(r,4f,r,r);line(r,r,4f,r)
                line(-2.5f,0f,2.5f,0f);line(0f,-2.5f,0f,2.5f)
            }
            4 -> { c.drawCircle(x,y,10f*u,shadow);c.drawCircle(x,y,10f*u,p) }
            5 -> { val t=1.15f*u; val l=9f*u; val gap=3f*u
                c.drawRect(x-t,y-l,x+t,y-gap,fill);c.drawRect(x-t,y+gap,x+t,y+l,fill)
                c.drawRect(x-l,y-t,x-gap,y+t,fill);c.drawRect(x+gap,y-t,x+l,y+t,fill)
            }
            6 -> dot(2f)
        }
    }
}