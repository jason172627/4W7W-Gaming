package com.w7w.gaming

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import android.widget.Toast
import android.content.pm.PackageManager
import rikka.shizuku.Shizuku

/**
 * Feature-only trigger overlay. It listens only inside configured trigger areas
 * and injects the matching touch at the configured Tap Location through Shizuku.
 */
class TriggerOverlayService:Service(){
    private val handler=Handler(Looper.getMainLooper())
    private var wm:WindowManager?=null
    private val overlays=mutableListOf<Pair<View,WindowManager.LayoutParams>>()
    private data class Held(val component:TouchComponent,val downTime:Long)
    private val active=mutableMapOf<String,Held>()
    private val repeats=mutableMapOf<String,Runnable>()
    private val pendingTaps=mutableSetOf<Runnable>()
    private val delayedStarts=mutableSetOf<Runnable>()
    private val permissionListener=Shizuku.OnRequestPermissionResultListener { requestCode,result ->
        if(requestCode==SHIZUKU_REQUEST){
            if(result==PackageManager.PERMISSION_GRANTED)ShizukuInputBridge.bind(this){}
            else Toast.makeText(this,"Shizuku permission is required for touch injection",Toast.LENGTH_LONG).show()
        }
    }
    override fun onCreate(){
        super.onCreate()
        if(Build.VERSION.SDK_INT>=26){
            val channel=NotificationChannel(CHANNEL,"Keymap trigger areas",NotificationManager.IMPORTANCE_LOW)
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(channel)
            startForeground(NOTIFICATION_ID,Notification.Builder(this,CHANNEL).setSmallIcon(android.R.drawable.ic_menu_compass).setContentTitle("4W7W keymap").setContentText("Touch trigger areas are active").setOngoing(true).build())
        }
        wm=getSystemService(WINDOW_SERVICE) as WindowManager
        Shizuku.addRequestPermissionResultListener(permissionListener)
        if(Shizuku.pingBinder()){
            if(Shizuku.checkSelfPermission()==PackageManager.PERMISSION_GRANTED)ShizukuInputBridge.bind(this){}
            else Shizuku.requestPermission(SHIZUKU_REQUEST)
        }else Toast.makeText(this,"Start Shizuku before enabling keymap",Toast.LENGTH_LONG).show()
        rebuild()
    }
    override fun onStartCommand(intent:Intent?,flags:Int,startId:Int):Int{
        if(intent?.action==ACTION_STOP){removeAll();stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();return START_NOT_STICKY}
        rebuild();return START_STICKY
    }
    private fun rebuild(){
        removeAll()
        if(!getSharedPreferences("4w7w_settings",MODE_PRIVATE).getBoolean("keymap_enabled",true))return
        val dm=resources.displayMetrics
        KeymapRepository.all(this).forEach{component->
            val radius=(component.triggerRadius*dm.widthPixels).toInt().coerceAtLeast(32)
            val diameter=radius*2
            val prefs=getSharedPreferences("4w7w_settings",MODE_PRIVATE)
            val palette=intArrayOf(Color.WHITE,Color.BLACK,0xffff3030.toInt(),0xff20c45a.toInt(),0xffaa65ed.toInt(),0xffffdf76.toInt(),0xffff6b16.toInt(),0xff00d9df.toInt())
            val color=palette[prefs.getInt("keymap_indicator_color",0).coerceIn(0,7)]
            val alpha=prefs.getInt("keymap_indicator_alpha",90).coerceIn(0,100)
            val view=TextView(this).apply{
                text=""
                background=if(prefs.getBoolean("keymap_show_indicator",true)) GradientDrawable().apply{shape=GradientDrawable.OVAL;setColor(color);this.alpha=alpha*255/100} else null
                setOnTouchListener{_,event->
                    when(event.actionMasked){
                        MotionEvent.ACTION_DOWN->{triggerDown(component);true}
                        MotionEvent.ACTION_UP,MotionEvent.ACTION_CANCEL->{triggerUp(component);true}
                        else->true
                    }
                }
            }
            val lp=WindowManager.LayoutParams(diameter,diameter,
                if(Build.VERSION.SDK_INT>=26)WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT).apply{
                gravity=Gravity.TOP or Gravity.START
                x=(component.triggerX*dm.widthPixels).toInt()-radius
                y=(component.triggerY*dm.heightPixels).toInt()-radius
            }
            try{wm?.addView(view,lp);overlays.add(view to lp)}catch(_:Throwable){}
        }
        if(getSharedPreferences("4w7w_settings",MODE_PRIVATE).getBoolean("quick_enable_panel",true))addQuickEnablePanel(dm)
    }

    private fun addQuickEnablePanel(dm:android.util.DisplayMetrics){
        val profiles=KeymapRepository.profiles(this)
        if(profiles.size<2)return
        val active=KeymapRepository.activeProfile(this)
        val button=TextView(this).apply{
            text="‹  "+active.name+"  ›"
            textSize=12f;setTextColor(Color.WHITE);gravity=Gravity.CENTER
            setPadding(18,8,18,8)
            background=GradientDrawable().apply{cornerRadius=18f;setColor(0xdd202020.toInt());setStroke(2,0xffff7518.toInt())}
            setOnClickListener{
                val list=KeymapRepository.profiles(this@TriggerOverlayService)
                val current=KeymapRepository.activeProfile(this@TriggerOverlayService)
                val index=list.indexOfFirst{it.id==current.id}.coerceAtLeast(0)
                val next=list[(index+1)%list.size]
                KeymapRepository.selectProfile(this@TriggerOverlayService,next.id)
                Toast.makeText(this@TriggerOverlayService,next.name,Toast.LENGTH_SHORT).show()
                rebuild()
            }
        }
        val type=if(Build.VERSION.SDK_INT>=26)WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
        val lp=WindowManager.LayoutParams(
            (dm.widthPixels*.42f).toInt(),(38*dm.density).toInt(),type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply{gravity=Gravity.TOP or Gravity.CENTER_HORIZONTAL;y=(8*dm.density).toInt()}
        try{wm?.addView(button,lp);overlays.add(button to lp)}catch(_:Throwable){}
    }

    private fun target(c:TouchComponent):Pair<Float,Float>{
        val dm=resources.displayMetrics
        return (c.targetX*dm.widthPixels).coerceIn(0f,(dm.widthPixels-1).toFloat()) to (c.targetY*dm.heightPixels).coerceIn(0f,(dm.heightPixels-1).toFloat())
    }
    private fun triggerDown(c:TouchComponent){
        if(c.macroId!=null){
            val macro=MacroRepository.get(this,c.macroId)
            if(macro!=null && macro.triggerMode!="Key up") {
                val i=Intent(this,MacroEngineService::class.java).setAction(MacroEngineService.ACTION_PLAY).putExtra(MacroEngineService.EXTRA_ID,macro.id)
                try{if(Build.VERSION.SDK_INT>=26)startForegroundService(i) else startService(i)}catch(_:Throwable){}
            }
            return
        }
        if(!ShizukuInputBridge.isReady())return
        val (x,y)=target(c);val key=c.id.hashCode();val now=SystemClock.uptimeMillis()
        when(c.trigger){
            TouchTrigger.PRESS->{if(ShizukuInputBridge.injectDown(key,x,y,now))active[c.id]=Held(c,now)}
            TouchTrigger.TAP->{tap(c,key,x,y)}
            TouchTrigger.TWICE_TAP->{
                tap(c,key,x,y)
                lateinit var second:Runnable
                second=Runnable{tap(c,key+1,x,y);delayedStarts.remove(second)}
                delayedStarts.add(second);handler.postDelayed(second,(c.tapDurationMs+c.tapIntervalMs).toLong())
            }
            TouchTrigger.CRAZY_TAP->{tap(c,key,x,y);val task=object:Runnable{override fun run(){if(!active.containsKey(c.id))return;tap(c,key+1,x,y);handler.postDelayed(this,(c.tapDurationMs+c.tapIntervalMs).toLong())}};active[c.id]=Held(c,now);repeats[c.id]=task;handler.postDelayed(task,(c.tapDurationMs+c.tapIntervalMs).toLong())}
            TouchTrigger.RELEASE_TAP->{active[c.id]=Held(c,now)}
        }
    }
    private fun triggerUp(c:TouchComponent){
        if(c.macroId!=null){
            val macro=MacroRepository.get(this,c.macroId)
            if(macro!=null){
                if(macro.triggerMode=="Key up" || macro.triggerMode=="Down/up"){
                    val i=Intent(this,MacroEngineService::class.java).setAction(MacroEngineService.ACTION_PLAY).putExtra(MacroEngineService.EXTRA_ID,macro.id).putExtra(MacroEngineService.EXTRA_LOOP,macro.triggerMode=="Loop while held")
                    try{if(Build.VERSION.SDK_INT>=26)startForegroundService(i) else startService(i)}catch(_:Throwable){}
                }else if(macro.triggerMode=="Loop while held"){
                    try{startService(Intent(this,MacroEngineService::class.java).setAction(MacroEngineService.ACTION_STOP))}catch(_:Throwable){}
                }
            }
            return
        }
        val (x,y)=target(c);val key=c.id.hashCode();val held=active.remove(c.id)
        when(c.trigger){
            TouchTrigger.PRESS->{if(held!=null)ShizukuInputBridge.injectUp(key,x,y,held.downTime)}
            TouchTrigger.RELEASE_TAP->{tap(c,key,x,y)}
            TouchTrigger.CRAZY_TAP->{repeats.remove(c.id)?.let{handler.removeCallbacks(it)}}
            else->{}
        }
    }
    private fun tap(c:TouchComponent,key:Int,x:Float,y:Float){
        val down=SystemClock.uptimeMillis()
        if(ShizukuInputBridge.injectDown(key,x,y,down)){
            lateinit var task:Runnable
            task=Runnable{ShizukuInputBridge.injectUp(key,x,y,down);pendingTaps.remove(task)}
            pendingTaps.add(task);handler.postDelayed(task,c.tapDurationMs.toLong())
        }
    }
    private fun removeAll(){
        active.values.filter{it.component.trigger==TouchTrigger.PRESS}.forEach{held->
            val (x,y)=target(held.component);ShizukuInputBridge.injectUp(held.component.id.hashCode(),x,y,held.downTime)
        }
        repeats.values.forEach{handler.removeCallbacks(it)};repeats.clear()
        delayedStarts.forEach{handler.removeCallbacks(it)};delayedStarts.clear()
        active.clear()
        overlays.forEach{(v,_)->try{wm?.removeView(v)}catch(_:Throwable){}}
        overlays.clear()
    }
    override fun onDestroy(){Shizuku.removeRequestPermissionResultListener(permissionListener);removeAll();super.onDestroy()}
    override fun onBind(intent:Intent?):IBinder?=null
    companion object{
        const val ACTION_STOP="com.w7w.gaming.STOP_KEYMAP_TRIGGERS"
        private const val CHANNEL="keymap_triggers"
        private const val NOTIFICATION_ID=4110
        private const val SHIZUKU_REQUEST=410
    }
}
