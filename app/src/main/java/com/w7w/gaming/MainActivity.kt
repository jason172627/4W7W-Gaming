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
import android.widget.TextView
import rikka.shizuku.Shizuku

class MainActivity : Activity() {
    private val bg=Color.rgb(12,13,16); private val panel=Color.rgb(25,27,32)
    private val red=Color.rgb(205,45,55); private val muted=Color.rgb(165,169,178)
    private val prefs by lazy { getSharedPreferences("4w7w_settings",MODE_PRIVATE) }
    private var style=1
    private lateinit var status:TextView
    private lateinit var shizukuStatus:TextView
    private lateinit var choices:List<Button>
    private val shizukuListener=Shizuku.OnRequestPermissionResultListener { code, result ->
        if(code==SHIZUKU_REQUEST) updateShizukuStatus(result==PackageManager.PERMISSION_GRANTED)
    }
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState); style=prefs.getInt("crosshair_style",1).coerceIn(1,6)
        Shizuku.addRequestPermissionResultListener(shizukuListener)
        window.statusBarColor=bg; window.navigationBarColor=bg; setContentView(screen()); refresh()
    }
    override fun onResume(){ super.onResume(); if(::status.isInitialized) updateStatus(); if(::shizukuStatus.isInitialized) updateShizukuStatus() }
    override fun onDestroy(){ Shizuku.removeRequestPermissionResultListener(shizukuListener);super.onDestroy() }
    private fun screen():View {
        val page=LinearLayout(this).apply { orientation=1;setBackgroundColor(bg);setPadding(dp(20),dp(28),dp(20),dp(24)) }
        val scroll=ScrollView(this); val body=LinearLayout(this).apply { orientation=1 };scroll.addView(body)
        body.addView(TextView(this).apply { text="4W7W";textSize=30f;letterSpacing=.12f;setTextColor(Color.WHITE) })
        body.addView(TextView(this).apply { text="GAMING SPACE";textSize=12f;letterSpacing=.22f;setTextColor(red);setPadding(0,0,0,dp(18)) })
        section(body,"VIRTUAL CROSSHAIR","Six crosshair designs. The overlay is touch-through and does not change game or device settings.")
        status=TextView(this).apply { textSize=12f;setTextColor(muted);setPadding(0,dp(8),0,dp(10)) };body.addView(status)
        val grid=LinearLayout(this).apply { orientation=1 }
        choices=(1..6).map { n -> Button(this).apply {
            text="TYPE $n";isAllCaps=false;textSize=12f
            setOnClickListener { style=n;prefs.edit().putInt("crosshair_style",n).apply();refresh();if(prefs.getBoolean("crosshair_running",false)) show() }
        } }
        for(r in 0..2) { val row=LinearLayout(this).apply { orientation=0 }
            for(c in 0..1) row.addView(choices[r*2+c],LinearLayout.LayoutParams(0,dp(50),1f).apply { if(c==0) rightMargin=dp(6) else leftMargin=dp(6) })
            grid.addView(row)
        }
        body.addView(grid)
        body.addView(button("Enable crosshair",red){ enable() })
        body.addView(button("Disable crosshair",panel){ disable() })
        section(body,"SHIZUKU ACCESS","Connect only to obtain permission for feature-specific input operations. No device-tuning commands are used.")
        shizukuStatus=TextView(this).apply { textSize=12f;setTextColor(muted);setPadding(0,dp(4),0,dp(8)) };body.addView(shizukuStatus)
        body.addView(button("Connect / request Shizuku permission",panel){ connectShizuku() })
        section(body,"OTHER FEATURES","These features are not marked ready until their original behavior has been implemented and checked.")
        feature(body,"KEYMAP EDITOR","Not available in this test build")
        feature(body,"KEYMAP SETTINGS","Not available in this test build")
        feature(body,"MACRO","Not available in this test build")
        feature(body,"SOUND / EQUALIZER","Not available in this test build")
        section(body,"NO PERFORMANCE TWEAKS","No RAM cleaner, CPU/GPU booster, game accelerator, network optimizer, task killer, display-size, DPI or refresh-rate changes.")
        page.addView(scroll,LinearLayout.LayoutParams(-1,0,1f));return page
    }
    private fun section(p:LinearLayout,t:String,d:String){
        p.addView(TextView(this).apply{text=t;textSize=11f;letterSpacing=.15f;setTextColor(red);setPadding(0,dp(17),0,dp(5))})
        p.addView(TextView(this).apply{text=d;textSize=12f;setTextColor(muted);setPadding(0,0,0,dp(8))})
    }
    private fun feature(p:LinearLayout,t:String,d:String){
        p.addView(LinearLayout(this).apply { orientation=1;setBackgroundColor(panel);setPadding(dp(14),dp(12),dp(14),dp(12))
            addView(TextView(context).apply{text=t;textSize=13f;setTextColor(Color.WHITE)})
            addView(TextView(context).apply{text=d;textSize=11f;setTextColor(muted);setPadding(0,dp(4),0,0)})
        },LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(8)})
    }
    private fun button(t:String,color:Int,action:()->Unit)=Button(this).apply{text=t;isAllCaps=false;setTextColor(Color.WHITE);setBackgroundColor(color);setOnClickListener{action()}}
    private fun enable(){
        if(!Settings.canDrawOverlays(this)){startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:$packageName")));return}
        show()
    }
    private fun show(){
        val i=Intent(this,CrosshairOverlayService::class.java).apply{action=CrosshairOverlayService.SHOW;putExtra(CrosshairOverlayService.STYLE,style)}
        if(Build.VERSION.SDK_INT>=26) startForegroundService(i) else startService(i)
        prefs.edit().putBoolean("crosshair_running",true).apply();updateStatus()
    }
    private fun disable(){
        stopService(Intent(this,CrosshairOverlayService::class.java))
        prefs.edit().putBoolean("crosshair_running",false).apply();updateStatus()
    }
    private fun connectShizuku(){
        try {
            if(!Shizuku.pingBinder()) {
                val launch=packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")
                if(launch!=null) startActivity(launch) else startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://shizuku.rikka.app/download/")))
                shizukuStatus.text="Open Shizuku and start its service, then return here."
                return
            }
            if(Shizuku.isPreV11()){shizukuStatus.text="This Shizuku version is too old. Update Shizuku.";return}
            if(Shizuku.checkSelfPermission()==PackageManager.PERMISSION_GRANTED) updateShizukuStatus(true)
            else Shizuku.requestPermission(SHIZUKU_REQUEST)
        } catch(e:Exception) { shizukuStatus.text="Shizuku is not ready: ${e.javaClass.simpleName}" }
    }
    private fun updateShizukuStatus(granted:Boolean?=null){
        if(!::shizukuStatus.isInitialized)return
        try {
            shizukuStatus.text=when {
                !Shizuku.pingBinder() -> "Shizuku service not connected"
                granted==true || Shizuku.checkSelfPermission()==PackageManager.PERMISSION_GRANTED -> "Connected • permission granted"
                else -> "Connected • permission not granted"
            }
        } catch(_:Exception) { shizukuStatus.text="Shizuku service not connected" }
    }
    private fun refresh(){ if(!::choices.isInitialized)return;choices.forEachIndexed{n,b->b.setTextColor(if(n+1==style)Color.WHITE else muted);b.setBackgroundColor(if(n+1==style)red else panel)};updateStatus() }
    private fun updateStatus(){
        if(!::status.isInitialized)return
        status.text=if(!Settings.canDrawOverlays(this)) "Overlay permission required" else if(prefs.getBoolean("crosshair_running",false)) "Crosshair active • Type $style" else "Crosshair off • Type $style selected"
    }
    private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
    companion object { private const val SHIZUKU_REQUEST=4108 }
}