package com.w7w.gaming

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity:Activity(){
    private val red=0xffc32330.toInt()
    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState)
        window.statusBarColor=Color.BLACK;window.navigationBarColor=Color.BLACK
        val page=LinearLayout(this).apply{orientation=1;gravity=Gravity.CENTER;setPadding(dp(28),dp(24),dp(28),dp(24));setBackgroundColor(Color.BLACK)}
        page.addView(TextView(this).apply{text="4W7W";textSize=38f;letterSpacing=.12f;typeface=Typeface.DEFAULT_BOLD;setTextColor(Color.WHITE);gravity=Gravity.CENTER})
        page.addView(TextView(this).apply{text="GAMING";textSize=13f;letterSpacing=.3f;setTextColor(red);gravity=Gravity.CENTER})
        page.addView(TextView(this).apply{text="Start the floating game controls";textSize=13f;setTextColor(0xffb7bac2.toInt());gravity=Gravity.CENTER;setPadding(0,dp(28),0,dp(18))})
        page.addView(Button(this).apply{text="START FLOATING BALL";isAllCaps=false;textSize=14f;setTextColor(Color.WHITE);background=GradientDrawable().apply{cornerRadius=dp(10).toFloat();setColor(red)};setOnClickListener{startBall()}})
        setContentView(page)
    }
    private fun startBall(){
        if(Build.VERSION.SDK_INT>=23&&!Settings.canDrawOverlays(this)){
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:$packageName")))
            return
        }
        val intent=Intent(this,FloatingBallService::class.java)
        if(Build.VERSION.SDK_INT>=26)startForegroundService(intent) else startService(intent)
        finish()
    }
    private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
}
