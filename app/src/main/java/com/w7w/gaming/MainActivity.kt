package com.w7w.gaming

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import rikka.shizuku.Shizuku

class MainActivity : Activity() {
    private val bg=Color.rgb(12,13,16); private val panel=Color.rgb(25,27,32)
    private val red=Color.rgb(205,45,55); private val muted=Color.rgb(165,169,178)
    private val styleNames=listOf("Circle","Circle Cross","Cross","Square Cross","Dot","Dot Only")
    private val colors=intArrayOf(Color.WHITE,Color.BLACK,0xFFBB86FC.toInt(),0xFF34C759.toInt(),0xFFFF3B30.toInt(),0xFFFFE08A.toInt(),0xFFFFA500.toInt(),0xFF00FFFF.toInt())
    private val colorNames=listOf("White","Black","Purple","Green","Red","Yellow","Orange","Cyan")
    private val prefs by lazy { getSharedPreferences("4w7w_settings",MODE_PRIVATE) }
    private var style=1; private var color=0; private var size=50; private var offsetX=0; private var offsetY=0
    private var pendingBallStart=false
    private var pendingCrosshairStart=false
    private lateinit var status:TextView
    private lateinit var shizukuStatus:TextView
    private lateinit var floatingStatus:TextView
    private lateinit var choices:List<Button>
    private lateinit var colorButtons:List<Button>
    private val shizukuListener=Shizuku.OnRequestPermissionResultListener { code,result ->
        if(code==SHIZUKU_REQUEST) {
            if(result==PackageManager.PERMISSION_GRANTED) ShizukuInputBridge.bind(this) { ready -> if(::shizukuStatus.isInitialized) shizukuStatus.text=if(ready) "Connected • input bridge ready" else "Connected • input bridge unavailable" }
            updateShizukuStatus(result==PackageManager.PERMISSION_GRANTED)
        }
    }

    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        style=prefs.getInt("crosshair_style",1).coerceIn(1,6)
        color=prefs.getInt("crosshair_color",0).coerceIn(0,colors.lastIndex)
        size=prefs.getInt("crosshair_size",50).coerceIn(5,500)
        offsetX=prefs.getInt("crosshair_x",0).coerceIn(-100,100)
        offsetY=prefs.getInt("crosshair_y",0).coerceIn(-100,100)
        Shizuku.addRequestPermissionResultListener(shizukuListener)
        window.statusBarColor=bg;window.navigationBarColor=bg
        setContentView(screen());refresh()
    }
    override fun onResume(){
        super.onResume()
        if(::status.isInitialized)updateStatus()
        if(::shizukuStatus.isInitialized)updateShizukuStatus()
        if(Settings.canDrawOverlays(this) && pendingBallStart) startFloatingBall()
        if(Settings.canDrawOverlays(this) && pendingCrosshairStart) { pendingCrosshairStart=false;show() }
    }
    override fun onDestroy(){Shizuku.removeRequestPermissionResultListener(shizukuListener);super.onDestroy()}

    private fun screen():View {
        val page=LinearLayout(this).apply{orientation=1;setBackgroundColor(bg);setPadding(dp(20),dp(28),dp(20),dp(24))}
        val scroll=ScrollView(this);val body=LinearLayout(this).apply{orientation=1};scroll.addView(body)
        body.addView(TextView(this).apply{text="4W7W";textSize=30f;letterSpacing=.12f;setTextColor(Color.WHITE)})
        body.addView(TextView(this).apply{text="GAMING SPACE";textSize=12f;letterSpacing=.22f;setTextColor(red);setPadding(0,0,0,dp(18))})
        section(body,"VIRTUAL CROSSHAIR","Settings recovered from the reference: style, color, size and horizontal/vertical position.")
        status=TextView(this).apply{textSize=12f;setTextColor(muted);setPadding(0,dp(8),0,dp(10))};body.addView(status)

        label(body,"CROSSHAIR STYLE")
        val grid=LinearLayout(this).apply{orientation=1}
        choices=styleNames.mapIndexed{index,name->Button(this).apply{
            text=name.uppercase();isAllCaps=false;textSize=11f
            setOnClickListener{style=index+1;prefs.edit().putInt("crosshair_style",style).apply();refresh();if(isRunning())show()}
        }}
        for(r in 0..2){val row=LinearLayout(this).apply{orientation=0}
            for(c in 0..1)row.addView(choices[r*2+c],LinearLayout.LayoutParams(0,dp(48),1f).apply{if(c==0)rightMargin=dp(6)else leftMargin=dp(6)})
            grid.addView(row)
        }
        body.addView(grid)

        label(body,"COLOR")
        val colorGrid=LinearLayout(this).apply{orientation=1}
        colorButtons=colors.mapIndexed{index,c->Button(this).apply{
            text="●";textSize=22f;isAllCaps=false;setTextColor(c);setBackgroundColor(panel);contentDescription=colorNames[index]
            setOnClickListener{color=index;prefs.edit().putInt("crosshair_color",index).apply();refresh();if(isRunning())show()}
        }}
        for(r in 0..1){val row=LinearLayout(this).apply{orientation=0}
            for(c in 0..3)row.addView(colorButtons[r*4+c],LinearLayout.LayoutParams(0,dp(44),1f).apply{if(c<3)rightMargin=dp(5)})
            colorGrid.addView(row)
        }
        body.addView(colorGrid)
        body.addView(slider(body,"Size",5,500,size){size=it;prefs.edit().putInt("crosshair_size",it).apply()})
        body.addView(slider(body,"Horizontal Offset",-100,100,offsetX){offsetX=it;prefs.edit().putInt("crosshair_x",it).apply()})
        body.addView(slider(body,"Vertical Offset",-100,100,offsetY){offsetY=it;prefs.edit().putInt("crosshair_y",it).apply()})
        body.addView(button("Enable crosshair",red){enable()})
        body.addView(button("Disable crosshair",panel){disable()})

        section(body,"FLOATING GAME BALL","A small draggable shortcut that opens the game controls without covering the full screen.")
        floatingStatus=TextView(this).apply{textSize=12f;setTextColor(muted);setPadding(0,dp(4),0,dp(8))};body.addView(floatingStatus)
        body.addView(button("Show floating ball",red){startFloatingBall()})
        body.addView(button("Hide floating ball",panel){stopFloatingBall()})

        section(body,"KEYMAP EDITOR","Place tap points over the game screen and bind each point to a physical keyboard key.")
        body.addView(button("Open keymap editor",red){startActivity(Intent(this,KeymapActivity::class.java))})
        body.addView(button("Enable keyboard input service",panel){startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))})
        body.addView(button("Keymap settings",panel){startActivity(Intent(this,KeymapSettingsActivity::class.java))})

        section(body,"SOUND / EQUALIZER","Device output equalizer with band controls and presets.")
        body.addView(button("Open sound settings",red){startActivity(Intent(this,SoundEffectActivity::class.java))})

        section(body,"SHIZUKU ACCESS","Used only for the touch injection required by keymap controls. No GG activation routine or device-tuning commands are used.")
        shizukuStatus=TextView(this).apply{textSize=12f;setTextColor(muted);setPadding(0,dp(4),0,dp(8))};body.addView(shizukuStatus)
        body.addView(button("Connect / request Shizuku permission",panel){connectShizuku()})
        section(body,"OTHER FEATURES","Still under development; not presented as working yet.")
        feature(body,"KEYMAP EDITOR","Tap-point keyboard mappings with selectable trigger types.")
        feature(body,"KEYMAP SETTINGS","Target game package, indicator visibility, color and opacity.")
        feature(body,"MACRO","Recorder and timeline editor are still under development.")
        feature(body,"SOUND / EQUALIZER","Device output equalizer with band sliders and presets.")
        section(body,"NO PERFORMANCE TWEAKS","No RAM cleaner, CPU/GPU booster, game accelerator, network optimizer, task killer, display-size, DPI or refresh-rate changes.")
        page.addView(scroll,LinearLayout.LayoutParams(-1,0,1f));return page
    }

    private fun slider(parent:LinearLayout,title:String,min:Int,max:Int,initial:Int,onValue:(Int)->Unit):View {
        val block=LinearLayout(this).apply{orientation=1;setPadding(0,dp(8),0,dp(4))}
        val value=TextView(this).apply{text="$title: $initial";textSize=12f;setTextColor(Color.WHITE)}
        block.addView(value)
        val bar=SeekBar(this).apply{
            this.max=max-min;progress=(initial-min).coerceIn(0,this.max)
            setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                override fun onProgressChanged(seek:SeekBar?,p:Int,fromUser:Boolean){val v=p+min;value.text="$title: $v";if(fromUser)onValue(v)}
                override fun onStartTrackingTouch(seek:SeekBar?){}
                override fun onStopTrackingTouch(seek:SeekBar?){if(isRunning())show()}
            })
        }
        block.addView(bar,LinearLayout.LayoutParams(-1,-2));return block
    }
    private fun section(p:LinearLayout,t:String,d:String){
        p.addView(TextView(this).apply{text=t;textSize=11f;letterSpacing=.15f;setTextColor(red);setPadding(0,dp(17),0,dp(5))})
        p.addView(TextView(this).apply{text=d;textSize=12f;setTextColor(muted);setPadding(0,0,0,dp(8))})
    }
    private fun label(p:LinearLayout,t:String){p.addView(TextView(this).apply{text=t;textSize=11f;letterSpacing=.1f;setTextColor(muted);setPadding(0,dp(10),0,dp(4))})}
    private fun feature(p:LinearLayout,t:String,d:String){
        p.addView(LinearLayout(this).apply{orientation=1;setBackgroundColor(panel);setPadding(dp(14),dp(12),dp(14),dp(12))
            addView(TextView(context).apply{text=t;textSize=13f;setTextColor(Color.WHITE)})
            addView(TextView(context).apply{text=d;textSize=11f;setTextColor(muted);setPadding(0,dp(4),0,0)})
        },LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(8)})
    }
    private fun button(t:String,c:Int,action:()->Unit)=Button(this).apply{text=t;isAllCaps=false;setTextColor(Color.WHITE);setBackgroundColor(c);setOnClickListener{action()}}
    private fun enable(){
        if(!Settings.canDrawOverlays(this)){pendingCrosshairStart=true;startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:$packageName")));return}
        show()
    }
    private fun show(){
        val i=Intent(this,CrosshairOverlayService::class.java).apply{
            action=CrosshairOverlayService.SHOW
            putExtra(CrosshairOverlayService.STYLE,style)
            putExtra(CrosshairOverlayService.COLOR,colors[color])
            putExtra(CrosshairOverlayService.SIZE,size)
            putExtra(CrosshairOverlayService.OFFSET_X,offsetX)
            putExtra(CrosshairOverlayService.OFFSET_Y,offsetY)
        }
        if(Build.VERSION.SDK_INT>=26)startForegroundService(i)else startService(i)
        prefs.edit().putBoolean("crosshair_running",true).apply();updateStatus()
    }
    private fun disable(){stopService(Intent(this,CrosshairOverlayService::class.java));prefs.edit().putBoolean("crosshair_running",false).apply();updateStatus()}
    private fun startFloatingBall(){
        if(!Settings.canDrawOverlays(this)){pendingBallStart=true;startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:$packageName")));return}
        pendingBallStart=false
        val i=Intent(this,FloatingBallService::class.java)
        try{if(Build.VERSION.SDK_INT>=26)startForegroundService(i)else startService(i);if(::floatingStatus.isInitialized)floatingStatus.text="Floating ball active"}catch(e:Exception){if(::floatingStatus.isInitialized)floatingStatus.text="Could not start floating ball: ${e.javaClass.simpleName}"}
    }
    private fun stopFloatingBall(){stopService(Intent(this,FloatingBallService::class.java));if(::floatingStatus.isInitialized)floatingStatus.text="Floating ball stopped"}
    private fun isRunning()=prefs.getBoolean("crosshair_running",false)
    private fun connectShizuku(){
        try{
            if(!Shizuku.pingBinder()){
                val launch=packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")
                if(launch!=null)startActivity(launch)else startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://shizuku.rikka.app/download/")))
                shizukuStatus.text="Open Shizuku and start its service, then return here.";return
            }
            if(Shizuku.isPreV11()){shizukuStatus.text="This Shizuku version is too old. Update Shizuku.";return}
            if(Shizuku.checkSelfPermission()==PackageManager.PERMISSION_GRANTED) {
                ShizukuInputBridge.bind(this) { ready -> shizukuStatus.text=if(ready) "Connected • input bridge ready" else "Connected • permission granted; input bridge unavailable" }
                updateShizukuStatus(true)
            } else Shizuku.requestPermission(SHIZUKU_REQUEST)
        }catch(e:Exception){shizukuStatus.text="Shizuku is not ready: ${e.javaClass.simpleName}"}
    }
    private fun updateShizukuStatus(granted:Boolean?=null){
        if(!::shizukuStatus.isInitialized)return
        try{shizukuStatus.text=when{
            !Shizuku.pingBinder()->"Shizuku service not connected"
            granted==true||Shizuku.checkSelfPermission()==PackageManager.PERMISSION_GRANTED->"Connected • permission granted"
            else->"Connected • permission not granted"
        }}catch(_:Exception){shizukuStatus.text="Shizuku service not connected"}
    }
    private fun refresh(){
        if(::choices.isInitialized)choices.forEachIndexed{n,b->b.setTextColor(if(n+1==style)Color.WHITE else muted);b.setBackgroundColor(if(n+1==style)red else panel)}
        if(::colorButtons.isInitialized)colorButtons.forEachIndexed{n,b->b.setBackgroundColor(if(n==color)red else panel)}
        updateStatus()
    }
    private fun updateStatus(){if(!::status.isInitialized)return;status.text=if(!Settings.canDrawOverlays(this))"Overlay permission required"else if(isRunning())"Crosshair active • ${styleNames[style-1]}"else"Crosshair off • ${styleNames[style-1]} selected"}
    private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
    companion object{private const val SHIZUKU_REQUEST=4108}
}