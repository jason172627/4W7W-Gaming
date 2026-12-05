package com.w7w.gaming

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.graphics.Canvas
import android.graphics.Paint
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import android.content.pm.PackageManager
import rikka.shizuku.Shizuku

/** Records and replays touch gestures using only the feature-only Shizuku input bridge. */
class MacroEngineService:Service() {
    private val handler=Handler(Looper.getMainLooper())
    private val events=mutableListOf<MacroEvent>()
    private val downTimes=mutableMapOf<Int,Long>()
    private var wm:WindowManager?=null
    private var captureView:View?=null
    private var recording=false
    private var startedAt=0L
    private var macroName="Macro"
    private var playing=false
    private var loop=false
    private var pendingPlayId:String?=null
    private var pendingPlayLoop=false
    private var playbackTasks=mutableListOf<Runnable>()
    private val activePlayback=mutableMapOf<Int,Long>()
    private val permissionListener=Shizuku.OnRequestPermissionResultListener{request,result->
        if(request==REQUEST && result==PackageManager.PERMISSION_GRANTED)ShizukuInputBridge.bind(this){ready->
            if(ready && recording)showCaptureOverlay()
            val pending=pendingPlayId
            if(ready && pending!=null){pendingPlayId=null;play(pending,pendingPlayLoop)}
        } else if(request==REQUEST){pendingPlayId=null}
    }

    override fun onCreate() {
        super.onCreate()
        wm=getSystemService(WINDOW_SERVICE) as WindowManager
        if(Build.VERSION.SDK_INT>=26){
            val channel=NotificationChannel(CHANNEL,"4W7W Macro",NotificationManager.IMPORTANCE_LOW)
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(channel)
            val stopIntent=PendingIntent.getBroadcast(this,REQUEST,Intent(this,MacroStopReceiver::class.java),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val notification=Notification.Builder(this,CHANNEL).setSmallIcon(android.R.drawable.ic_media_play).setContentTitle("4W7W Macro").setContentText("Macro feature active").addAction(android.R.drawable.ic_media_pause,"Stop recording",stopIntent).setOngoing(true).build()
            startForeground(ID,notification)
        }
        Shizuku.addRequestPermissionResultListener(permissionListener)
    }

    override fun onStartCommand(intent:Intent?,flags:Int,startId:Int):Int {
        when(intent?.action){
            ACTION_RECORD->beginRecording(intent.getStringExtra(EXTRA_NAME) ?: "Macro")
            ACTION_STOP_RECORD->finishRecording()
            ACTION_STOP_PLAYBACK->stopPlaybackAndService()
            ACTION_PLAY->play(intent.getStringExtra(EXTRA_ID) ?: "",intent.getBooleanExtra(EXTRA_LOOP,false))
            ACTION_STOP->stopEverything()
        }
        return START_NOT_STICKY
    }

    private fun ensureBridge(onReady:()->Unit) {
        if(ShizukuInputBridge.isReady()){onReady();return}
        if(!Shizuku.pingBinder()){
            Toast.makeText(this,"Start Shizuku before using Macro",Toast.LENGTH_LONG).show()
            stopSelf();return
        }
        if(Shizuku.checkSelfPermission()==PackageManager.PERMISSION_GRANTED){
            ShizukuInputBridge.bind(this){if(it)onReady() else Toast.makeText(this,"Could not connect to Shizuku",Toast.LENGTH_LONG).show()}
        }else Shizuku.requestPermission(REQUEST)
    }

    private fun beginRecording(name:String) {
        stopPlayback()
        events.clear();downTimes.clear()
        macroName=name.trim().ifBlank{"Macro"}
        recording=true
        ensureBridge{showCaptureOverlay()}
    }

    private fun showCaptureOverlay() {
        if(!recording || captureView!=null)return
        val dm=resources.displayMetrics
        val view=object:View(this){
            private val banner=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=0xdd111111.toInt()}
            private val textPaint=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=android.graphics.Color.WHITE;textSize=dp(14).toFloat();typeface=android.graphics.Typeface.DEFAULT_BOLD}
            private val stopPaint=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=0xffc62828.toInt()}
            private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
            override fun onDraw(canvas:Canvas){
                super.onDraw(canvas)
                canvas.drawRect(0f,0f,width.toFloat(),dp(54).toFloat(),banner)
                canvas.drawText("4W7W  •  RECORDING",dp(14).toFloat(),dp(33).toFloat(),textPaint)
                val left=(width-dp(104)).toFloat()
                canvas.drawRoundRect(left,dp(8).toFloat(),(width-dp(8)).toFloat(),dp(46).toFloat(),dp(7).toFloat(),dp(7).toFloat(),stopPaint)
                canvas.drawText("STOP",left+dp(28),dp(33).toFloat(),textPaint)
            }
            override fun onTouchEvent(event:MotionEvent):Boolean {
                if(event.actionMasked==MotionEvent.ACTION_DOWN && event.y<dp(54) && event.x>width-dp(112)){
                    finishRecording()
                    return true
                }
                val now=SystemClock.uptimeMillis()
                val action=event.actionMasked
                val index=event.actionIndex.coerceIn(0,event.pointerCount-1)
                when(action){
                    MotionEvent.ACTION_DOWN,MotionEvent.ACTION_POINTER_DOWN->{
                        if(events.isEmpty())startedAt=now
                        val id=event.getPointerId(index)
                        val x=event.getX(index).coerceIn(0f,dm.widthPixels-1f)
                        val y=event.getY(index).coerceIn(0f,dm.heightPixels-1f)
                        val key=KEY_BASE+id
                        val down=SystemClock.uptimeMillis()
                        if(ShizukuInputBridge.injectDown(key,x,y,down)){
                            downTimes[id]=down
                            addEvent(MacroEventType.DOWN,id,x,y,now)
                        }
                    }
                    MotionEvent.ACTION_MOVE->{
                        for(i in 0 until event.pointerCount){
                            val id=event.getPointerId(i);val x=event.getX(i);val y=event.getY(i)
                            if(downTimes.containsKey(id)){
                                ShizukuInputBridge.injectMove(KEY_BASE+id,x,y)
                                addEvent(MacroEventType.MOVE,id,x,y,now)
                            }
                        }
                    }
                    MotionEvent.ACTION_POINTER_UP,MotionEvent.ACTION_UP->{
                        val id=event.getPointerId(index);val x=event.getX(index);val y=event.getY(index)
                        val down=downTimes.remove(id)
                        if(down!=null){
                            ShizukuInputBridge.injectUp(KEY_BASE+id,x,y,down)
                            addEvent(MacroEventType.UP,id,x,y,now)
                        }
                    }
                    MotionEvent.ACTION_CANCEL->{
                        downTimes.toMap().forEach{(id,down)->
                            ShizukuInputBridge.injectUp(KEY_BASE+id,0f,0f,down)
                            addEvent(MacroEventType.UP,id,0f,0f,now)
                        }
                        downTimes.clear()
                    }
                }
                return true
            }
        }
        val lp=WindowManager.LayoutParams(
            -1,-1,
            if(Build.VERSION.SDK_INT>=26)WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply{gravity=Gravity.TOP or Gravity.START}
        try{
            wm?.addView(view,lp)
            captureView=view
            Toast.makeText(this,"Recording macro. Tap the STOP button at the top or use the notification action.",Toast.LENGTH_LONG).show()
        }catch(_:Throwable){
            recording=false
            Toast.makeText(this,"Allow display-over-other-apps permission to record",Toast.LENGTH_LONG).show()
            stopSelf()
        }
    }

    private fun addEvent(type:MacroEventType,pointer:Int,x:Float,y:Float,now:Long){
        val dm=resources.displayMetrics
        events.add(MacroEvent((now-startedAt).coerceAtLeast(0),type,pointer,
            (x/dm.widthPixels).coerceIn(0f,1f),(y/dm.heightPixels).coerceIn(0f,1f)))
    }

    private fun finishRecording(){
        if(!recording){stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();return}
        recording=false
        downTimes.toMap().forEach{(id,down)->ShizukuInputBridge.injectUp(KEY_BASE+id,0f,0f,down)}
        downTimes.clear()
        captureView?.let{try{wm?.removeView(it)}catch(_:Throwable){}}
        captureView=null
        if(events.isNotEmpty()){
            val macro=MacroRepository.appendRecording(this,macroName,events.toList())
            Toast.makeText(this,"Saved " + macro.name + " • " + macro.events.size + " actions",Toast.LENGTH_LONG).show()
            sendBroadcast(Intent(ACTION_SAVED).setPackage(packageName).putExtra(EXTRA_ID,macro.id))
        }else Toast.makeText(this,"No touch actions were recorded",Toast.LENGTH_SHORT).show()
        if(!playing)stopSelf()
    }

    private fun play(id:String,forceLoop:Boolean) {
        if(!ShizukuInputBridge.isReady()){
            pendingPlayId=id
            pendingPlayLoop=forceLoop
            ensureBridge{
                val pending=pendingPlayId
                if(pending!=null){pendingPlayId=null;play(pending,pendingPlayLoop)}
            }
            return
        }
        val macro=MacroRepository.get(this,id)
        if(macro==null || macro.events.isEmpty()){
            Toast.makeText(this,"Macro is empty or missing",Toast.LENGTH_SHORT).show();return
        }
        ensureBridge{
            stopPlayback()
            loop=forceLoop
            playing=true
            runPlayback(macro)
        }
    }

    private fun runPlayback(macro:GameMacro) {
        if(!playing)return
        val dm=resources.displayMetrics
        macro.events.forEach{event->
            val task=Runnable{
                if(!playing)return@Runnable
                val key=KEY_BASE+event.pointer
                val x=event.x*dm.widthPixels
                val y=event.y*dm.heightPixels
                when(event.type){
                    MacroEventType.DOWN->{val t=SystemClock.uptimeMillis();if(ShizukuInputBridge.injectDown(key,x,y,t))activePlayback[event.pointer]=t}
                    MacroEventType.MOVE->ShizukuInputBridge.injectMove(key,x,y)
                    MacroEventType.UP->{val t=activePlayback.remove(event.pointer);if(t!=null)ShizukuInputBridge.injectUp(key,x,y,t)}
                }
            }
            playbackTasks.add(task)
            handler.postDelayed(task,event.timeMs)
        }
        val end=Runnable{
            if(!playing)return@Runnable
            activePlayback.toMap().forEach{(pointer,time)->ShizukuInputBridge.injectUp(KEY_BASE+pointer,0f,0f,time)}
            activePlayback.clear()
            if(loop){playbackTasks.clear();runPlayback(macro)} else {playing=false;stopSelf()}
        }
        playbackTasks.add(end)
        handler.postDelayed(end,macro.durationMs+40L)
    }

    private fun stopPlayback(){
        playbackTasks.forEach{handler.removeCallbacks(it)}
        playbackTasks.clear()
        activePlayback.toMap().forEach{(pointer,time)->ShizukuInputBridge.injectUp(KEY_BASE+pointer,0f,0f,time)}
        activePlayback.clear()
        playing=false
        pendingPlayId=null
    }

    private fun stopPlaybackAndService(){
        stopPlayback()
        if(!recording){stopForeground(STOP_FOREGROUND_REMOVE);stopSelf()}
    }

    private fun stopEverything(){
        recording=false
        captureView?.let{try{wm?.removeView(it)}catch(_:Throwable){}}
        captureView=null
        downTimes.toMap().forEach{(id,time)->ShizukuInputBridge.injectUp(KEY_BASE+id,0f,0f,time)}
        downTimes.clear()
        stopPlayback()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy(){
        Shizuku.removeRequestPermissionResultListener(permissionListener)
        captureView?.let{try{wm?.removeView(it)}catch(_:Throwable){}}
        stopPlayback()
        super.onDestroy()
    }
    override fun onBind(intent:Intent?):IBinder?=null

    companion object{
        const val ACTION_RECORD="com.w7w.gaming.MACRO_RECORD"
        const val ACTION_STOP_RECORD="com.w7w.gaming.MACRO_STOP_RECORD"
        const val ACTION_STOP_PLAYBACK="com.w7w.gaming.MACRO_STOP_PLAYBACK"
        const val ACTION_PLAY="com.w7w.gaming.MACRO_PLAY"
        const val ACTION_STOP="com.w7w.gaming.MACRO_STOP"
        const val ACTION_SAVED="com.w7w.gaming.MACRO_SAVED"
        const val EXTRA_NAME="macro_name"
        const val EXTRA_ID="macro_id"
        const val EXTRA_LOOP="macro_loop"
        private const val CHANNEL="macro_engine"
        private const val ID=4112
        private const val REQUEST=412
        private const val KEY_BASE=10000
    }
}