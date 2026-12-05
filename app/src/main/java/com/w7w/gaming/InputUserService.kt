package com.w7w.gaming

import android.os.SystemClock
import android.os.Parcel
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
        if (!x.isFinite() || !y.isFinite() || x < 0f || y < 0f) return@synchronized false
        val down = SystemClock.uptimeMillis()
        val downEvent = MotionEvent.obtain(down, down, MotionEvent.ACTION_DOWN, x, y, 0).apply {
            source = InputDevice.SOURCE_TOUCHSCREEN
        }
        val upTime = down + 42L
        val upEvent = MotionEvent.obtain(down, upTime, MotionEvent.ACTION_UP, x, y, 0).apply {
            source = InputDevice.SOURCE_TOUCHSCREEN
        }
        try {
            val downOk = injectMethod.invoke(manager, downEvent, INJECT_WAIT) as? Boolean ?: false
            val upOk = injectMethod.invoke(manager, upEvent, INJECT_WAIT) as? Boolean ?: false
            downOk && upOk
        } catch (_: Throwable) {
            false
        } finally {
            downEvent.recycle()
            upEvent.recycle()
        }
    }

    override fun onTransact(code:Int, data:Parcel?, reply:Parcel?, flags:Int):Boolean {
        if(code==16777115) { System.exit(0); return true }
        return super.onTransact(code,data,reply,flags)
    }

    companion object {
        private const val INJECT_WAIT = 2
    }
}
