package com.w7w.gaming

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView

class CrosshairSettingsActivity:Activity(){
    private val prefs by lazy{getSharedPreferences("4w7w_settings",MODE_PRIVATE)}
    private val names=listOf("Circle","Circle Cross","Cross","Square Cross","Dot","Dot Only")
    private val colors=intArrayOf(Color.WHITE,Color.BLACK,0xffbb86fc.toInt(),0xff34c759.toInt(),0xffff3b30.toInt(),0xffffe08a.toInt(),0xffffa500.toInt(),0xff00ffff.toInt())
    private var style=1;private var color=0;private var size=50;private var x=0;private var y=0
    private lateinit var preview:FramePreview
    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState)
        style=prefs.getInt("crosshair_style",1).coerceIn(1,6);color=prefs.getInt("crosshair_color",0).coerceIn(0,7)
        size=prefs.getInt("crosshair_size",50).coerceIn(5,500);x=prefs.getInt("crosshair_x",0);y=prefs.getInt("crosshair_y",0)
        val page=LinearLayout(this).apply{orientation=1;setPadding(dp(18),dp(18),dp(18),dp(18));setBackgroundColor(0xff0c0d10.toInt())}
        page.addView(TextView(this).apply{text="VIRTUAL CROSSHAIR";textSize=19f;setTextColor(Color.WHITE)})
        preview=FramePreview()
        page.addView(preview,LinearLayout.LayoutParams(-1,dp(150)).apply{topMargin=dp(12);bottomMargin=dp(12)})
        names.forEachIndexed{index,name->page.addView(action(name){style=index+1;save();preview.invalidate();if(running())showCrosshair()})}
        page.addView(TextView(this).apply{text="COLOR";textSize=12f;setTextColor(0xffb7bac2.toInt());setPadding(0,dp(10),0,dp(4))})
        val colorRow=LinearLayout(this).apply{orientation=0}
        colors.forEachIndexed{index,c->colorRow.addView(Button(this).apply{text="●";textSize=18f;setTextColor(c);setOnClickListener{color=index;save();preview.invalidate();if(running())showCrosshair()}},LinearLayout.LayoutParams(0,dp(42),1f))}
        page.addView(colorRow)
        page.addView(slider("Size",5,500,size){size=it;save();preview.invalidate()})
        page.addView(slider("Horizontal Offset",-100,100,x){x=it;save()})
        page.addView(slider("Vertical Offset",-100,100,y){y=it;save()})
        page.addView(action("Enable crosshair"){showCrosshair()})
        page.addView(action("Disable crosshair"){stopCrosshair()})
        setContentView(page)
    }
    private inner class FramePreview:android.view.View(this){
        override fun onDraw(canvas:android.graphics.Canvas){super.onDraw(canvas);val v=CrosshairView(this@CrosshairSettingsActivity,style,colors[color]);v.measure(android.view.View.MeasureSpec.makeMeasureSpec(dp(140),android.view.View.MeasureSpec.EXACTLY),android.view.View.MeasureSpec.makeMeasureSpec(dp(140),android.view.View.MeasureSpec.EXACTLY));v.layout(0,0,dp(140),dp(140));canvas.save();canvas.translate((width-dp(140))/2f,(height-dp(140))/2f);v.draw(canvas);canvas.restore()}
    }
    private fun slider(label:String,min:Int,max:Int,value:Int,onChange:(Int)->Unit):android.view.View{
        val box=LinearLayout(this).apply{orientation=1}
        val text=TextView(this).apply{text="$label: $value";textSize=12f;setTextColor(Color.WHITE)}
        box.addView(text)
        box.addView(SeekBar(this).apply{this.max=max-min;progress=(value-min).coerceIn(0,this.max);setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
            override fun onProgressChanged(s:SeekBar?,p:Int,from:Boolean){val v=p+min;text.text="$label: $v";if(from)onChange(v)}
            override fun onStartTrackingTouch(s:SeekBar?){}
            override fun onStopTrackingTouch(s:SeekBar?){if(running())showCrosshair()}
        })})
        return box
    }
    private fun action(label:String,run:()->Unit)=Button(this).apply{text=label;isAllCaps=false;setTextColor(Color.WHITE);setOnClickListener{run()}}
    private fun save(){prefs.edit().putInt("crosshair_style",style).putInt("crosshair_color",color).putInt("crosshair_size",size).putInt("crosshair_x",x).putInt("crosshair_y",y).apply()}
    private fun running()=prefs.getBoolean("crosshair_running",false)
    private fun showCrosshair(){
        save();val intent=Intent(this,CrosshairOverlayService::class.java).apply{action=CrosshairOverlayService.SHOW;putExtra(CrosshairOverlayService.STYLE,style);putExtra(CrosshairOverlayService.COLOR,colors[color]);putExtra(CrosshairOverlayService.SIZE,size);putExtra(CrosshairOverlayService.OFFSET_X,x);putExtra(CrosshairOverlayService.OFFSET_Y,y)}
        try{if(Build.VERSION.SDK_INT>=26)startForegroundService(intent) else startService(intent);prefs.edit().putBoolean("crosshair_running",true).apply()}catch(_:Throwable){}
    }
    private fun stopCrosshair(){stopService(Intent(this,CrosshairOverlayService::class.java).setAction(CrosshairOverlayService.STOP));prefs.edit().putBoolean("crosshair_running",false).apply()}
    private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
}
