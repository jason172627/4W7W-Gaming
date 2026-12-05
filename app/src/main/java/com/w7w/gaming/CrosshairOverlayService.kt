package com.w7w.gaming

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager

class CrosshairOverlayService : Service() {
    private var wm: WindowManager? = null
    private var view: CrosshairView? = null

    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= 26) {
            val channel=NotificationChannel(CHANNEL,"Crosshair overlay",NotificationManager.IMPORTANCE_LOW)
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(channel)
        }
        val n=if(Build.VERSION.SDK_INT>=26) Notification.Builder(this,CHANNEL) else Notification.Builder(this)
        startForeground(4107,n.setSmallIcon(android.R.drawable.ic_menu_view).setContentTitle("4W7W Gaming").setContentText("Virtual crosshair active").setOngoing(true).build())
        wm=getSystemService(WINDOW_SERVICE) as WindowManager
    }

    override fun onStartCommand(i:Intent?,flags:Int,startId:Int):Int {
        if(i?.action==STOP) {
            remove()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }
        remove()
        val density=resources.displayMetrics.density
        val sizeDp=(i?.getIntExtra(SIZE,50)?:50).coerceIn(5,500)
        val size=(sizeDp*density).toInt().coerceAtLeast(1)
        val color=i?.getIntExtra(COLOR,0xFFFFFFFF.toInt())?:0xFFFFFFFF.toInt()
        val v=CrosshairView(this,i?.getIntExtra(STYLE,1)?:1,color)
        val type=if(Build.VERSION.SDK_INT>=26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
        val lp=WindowManager.LayoutParams(
            size,size,type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity=Gravity.CENTER
            x=((i?.getIntExtra(OFFSET_X,0)?:0)*density).toInt()
            y=((i?.getIntExtra(OFFSET_Y,0)?:0)*density).toInt()
        }
        try { wm?.addView(v,lp); view=v } catch(_:Exception) { stopSelf() }
        return START_NOT_STICKY
    }

    private fun remove() {
        view?.let { try { wm?.removeView(it) } catch(_:Exception){} }
        view=null
    }
    override fun onDestroy(){ remove();super.onDestroy() }
    override fun onBind(intent:Intent?):IBinder?=null

    companion object {
        const val SHOW="com.w7w.gaming.SHOW_CROSSHAIR"
        const val STOP="com.w7w.gaming.STOP_CROSSHAIR"
        const val STYLE="style"
        const val COLOR="color"
        const val SIZE="size"
        const val OFFSET_X="offset_x"
        const val OFFSET_Y="offset_y"
        private const val CHANNEL="crosshair_overlay"
    }
}