package com.w7w.gaming

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.graphics.Point
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.KeyEvent
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent

class KeymapAccessibilityService : AccessibilityService() {
    private data class ActiveKey(val mapping:TapKeyMapping,val downTime:Long)
    private val active=mutableMapOf<Int,ActiveKey>()
    private val repeaters=mutableMapOf<Int,Runnable>()
    private val handler=Handler(Looper.getMainLooper())

    override fun onServiceConnected() {
        super.onServiceConnected()
        serviceInfo = serviceInfo.apply { flags = flags or AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS }
        ShizukuInputBridge.bind(this) { }
    }

    override fun onKeyEvent(event:KeyEvent):Boolean {
        val prefs=getSharedPreferences("4w7w_settings",MODE_PRIVATE)
        if(!prefs.getBoolean("keymap_enabled",true)) return false
        val target=prefs.getString("target_game_package","com.tencent.ig") ?: "com.tencent.ig"
        if(rootInActiveWindow?.packageName?.toString()!=target) return false
        if(!ShizukuInputBridge.isReady()) return false

        if(event.action==KeyEvent.ACTION_DOWN) {
            val existing=active[event.keyCode]
            if(existing!=null) return true
            if(event.repeatCount>0) return false
            val mapping=KeymapRepository.all(this).firstOrNull{it.keyCode==event.keyCode} ?: return false
            val point=screenPoint(mapping)
            val downTime=SystemClock.uptimeMillis()
            when(mapping.trigger) {
                "press","long_press" -> {
                    if(!ShizukuInputBridge.injectDown(event.keyCode,point.x,point.y,downTime)) return false
                    active[event.keyCode]=ActiveKey(mapping,downTime)
                }
                "up" -> active[event.keyCode]=ActiveKey(mapping,downTime)
                "down_up" -> {
                    if(!ShizukuInputBridge.injectTap(point.x,point.y)) return false
                    active[event.keyCode]=ActiveKey(mapping,downTime)
                }
                "crazy_tap" -> {
                    if(!ShizukuInputBridge.injectTap(point.x,point.y)) return false
                    active[event.keyCode]=ActiveKey(mapping,downTime)
                    startRepeater(event.keyCode,mapping)
                }
                else -> {
                    return ShizukuInputBridge.injectTap(point.x,point.y)
                }
            }
            return true
        }

        if(event.action==KeyEvent.ACTION_UP) {
            val held=active.remove(event.keyCode) ?: return false
            val point=screenPoint(held.mapping)
            when(held.mapping.trigger) {
                "press","long_press" -> ShizukuInputBridge.injectUp(event.keyCode,point.x,point.y,held.downTime)
                "up","down_up" -> ShizukuInputBridge.injectTap(point.x,point.y)
                "crazy_tap" -> stopRepeater(event.keyCode)
            }
            return true
        }
        return false
    }

    private fun screenPoint(mapping:TapKeyMapping):PointF {
        val size=Point()
        @Suppress("DEPRECATION")
        (getSystemService(WINDOW_SERVICE) as WindowManager).defaultDisplay.getRealSize(size)
        return PointF(
            (mapping.x*size.x).coerceIn(0f,(size.x-1).toFloat()),
            (mapping.y*size.y).coerceIn(0f,(size.y-1).toFloat())
        )
    }

    private fun startRepeater(keyCode:Int,mapping:TapKeyMapping) {
        val repeat=object:Runnable {
            override fun run() {
                if(!active.containsKey(keyCode)) return
                val p=screenPoint(mapping)
                ShizukuInputBridge.injectTap(p.x,p.y)
                handler.postDelayed(this,mapping.intervalMs.toLong())
            }
        }
        repeaters[keyCode]=repeat
        handler.postDelayed(repeat,mapping.intervalMs.toLong())
    }

    private fun stopRepeater(keyCode:Int) {
        repeaters.remove(keyCode)?.let{handler.removeCallbacks(it)}
    }

    override fun onAccessibilityEvent(event:AccessibilityEvent?) {
        if(event?.eventType==AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val target=getSharedPreferences("4w7w_settings",MODE_PRIVATE).getString("target_game_package","com.tencent.ig")
            if(event.packageName?.toString()!=target) releaseAll()
        }
    }
    override fun onInterrupt() { releaseAll() }

    private fun releaseAll() {
        active.forEach { (_,held) ->
            if(held.mapping.trigger=="press" || held.mapping.trigger=="long_press") {
                val p=screenPoint(held.mapping)
                ShizukuInputBridge.injectUp(held.mapping.keyCode,p.x,p.y,held.downTime)
            }
        }
        repeaters.values.forEach{handler.removeCallbacks(it)}
        repeaters.clear()
        active.clear()
    }

    override fun onDestroy() {
        onInterrupt()
        super.onDestroy()
    }

    private data class PointF(val x:Float,val y:Float)
}
