package com.w7w.gaming

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.graphics.Point
import android.view.KeyEvent
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent

class KeymapAccessibilityService : AccessibilityService() {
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
        val mapping=KeymapRepository.all(this).firstOrNull { it.keyCode==event.keyCode } ?: return false
        if(event.action==KeyEvent.ACTION_DOWN && event.repeatCount==0) {
            val size=Point()
            @Suppress("DEPRECATION")
            (getSystemService(WINDOW_SERVICE) as WindowManager).defaultDisplay.getRealSize(size)
            val x=(mapping.x*size.x).coerceIn(0f,(size.x-1).toFloat())
            val y=(mapping.y*size.y).coerceIn(0f,(size.y-1).toFloat())
            ShizukuInputBridge.injectTap(x,y)
        }
        return true
    }
    override fun onAccessibilityEvent(event:AccessibilityEvent?) {}
    override fun onInterrupt() {}
}
