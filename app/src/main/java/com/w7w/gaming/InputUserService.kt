package com.w7w.gaming

import android.os.SystemClock
import android.view.InputDevice
import android.view.InputEvent
import android.view.MotionEvent

/**
 * Runs in Shizuku's shell/user-service process.
 * It exposes only touch injection needed by keymap and macro features.
 * It does not execute shell commands or alter device settings.
 */
class InputUserService : IInputBridge.Stub() {
    private val lock = Any()
    private val manager: Any by lazy {
        val type = Class.forName("android.hardware.input.InputManager")
        val method = type.getDeclaredMethod("getInstance")
        method.isAccessible = true
        method.invoke(null)
    }
    private val injectMethod by lazy {
        val type = Class.forName("android.hardware.input.InputManager")
        type.getDeclaredMethod("injectInputEvent", InputEvent::class.java, Int::class.javaPrimitiveType!!).apply {
            isAccessible = true
        }
    }

    override fun injectTap(x: Float, y: Float): Boolean = synchronized(lock) {
        if (!valid(x,y)) return@synchronized false
        val down = SystemClock.uptimeMillis()
        injectEvent(MotionEvent.ACTION_DOWN,x,y,down,down) &&
            injectEvent(MotionEvent.ACTION_UP,x,y,down,down+42L)
    }

    override fun injectDown(x:Float,y:Float,downTime:Long):Boolean = synchronized(lock) {
        if(!valid(x,y) || downTime<=0L) return@synchronized false
        injectEvent(MotionEvent.ACTION_DOWN,x,y,downTime,SystemClock.uptimeMillis())
    }

    override fun injectUp(x:Float,y:Float,downTime:Long):Boolean = synchronized(lock) {
        if(!valid(x,y) || downTime<=0L) return@synchronized false
        injectEvent(MotionEvent.ACTION_UP,x,y,downTime,SystemClock.uptimeMillis())
    }

    private fun valid(x:Float,y:Float)=x.isFinite() && y.isFinite() && x>=0f && y>=0f

    private fun injectEvent(action:Int,x:Float,y:Float,downTime:Long,eventTime:Long):Boolean {
        val event=MotionEvent.obtain(downTime,eventTime,action,x,y,0).apply {
            source=InputDevice.SOURCE_TOUCHSCREEN
        }
        return try {
            injectMethod.invoke(manager,event,INJECT_WAIT) as? Boolean ?: false
        } catch(_:Throwable) { false } finally { event.recycle() }
    }

    override fun destroy() { System.exit(0) }

    companion object {
        private const val INJECT_WAIT = 2
    }
}
