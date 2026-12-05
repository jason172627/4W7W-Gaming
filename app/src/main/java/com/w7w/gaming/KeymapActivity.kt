package com.w7w.gaming

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import kotlin.math.hypot

class KeymapActivity:Activity() {
    private val items=mutableListOf<TouchComponent>()
    private var selected=0
    private var placement=""
    private lateinit var stage:EditorStage
    private lateinit var panel:LinearLayout
    private val orange=0xfff47716.toInt()
    private val IMPORT_REQUEST=420
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        items.addAll(KeymapRepository.all(this))
        window.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility=(View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION)
        val root=FrameLayout(this).apply{setBackgroundColor(0x55000000)}
        stage=EditorStage()
        root.addView(stage,FrameLayout.LayoutParams(-1,-1))
        val toolbar=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setBackgroundColor(orange);elevation=dp(8).toFloat()}
        val topRow=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER}
        topRow.addView(tool("Exit"){save();val i=Intent(this,TriggerOverlayService::class.java);try{if(android.os.Build.VERSION.SDK_INT>=26)startForegroundService(i) else startService(i);getSharedPreferences("4w7w_settings",MODE_PRIVATE).edit().putBoolean("keymap_running",true).apply()}catch(_:Throwable){Toast.makeText(this,"Could not start keymap overlay",Toast.LENGTH_LONG).show()};finish()})
        topRow.addView(tool("Add component"){addComponent()})
        topRow.addView(tool("Save"){save();Toast.makeText(this@KeymapActivity,"Keymap saved",Toast.LENGTH_SHORT).show()})
        val bottomRow=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER}
        bottomRow.addView(tool("Share"){shareConfig()})
        bottomRow.addView(tool("Import"){importConfig()})
        toolbar.addView(topRow,LinearLayout.LayoutParams(-1,dp(52)))
        toolbar.addView(bottomRow,LinearLayout.LayoutParams(-1,dp(38)))
        toolbar.background=GradientDrawable().apply{cornerRadius=dp(10).toFloat();setColor(orange)}
        val toolbarWidth=minOf(dp(420),(resources.displayMetrics.widthPixels*.4f).toInt())
        root.addView(toolbar,FrameLayout.LayoutParams(toolbarWidth,dp(90),Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply{topMargin=dp(14)})
        setContentView(root)
    }
    private fun tool(label:String,action:()->Unit)=TextView(this).apply{
        text=label;textSize=13f;gravity=Gravity.CENTER;setTextColor(Color.WHITE);setPadding(dp(10),0,dp(10),0)
        setOnClickListener{action()}
        layoutParams=LinearLayout.LayoutParams(0,-1,1f)
    }
    private fun addComponent(){
        AlertDialog.Builder(this).setTitle("Add component")
            .setItems(arrayOf("Tap Location","Trigger Area")){_,which->
                items.add(TouchComponent())
                selected=items.lastIndex
                placement=if(which==0)"target" else "trigger"
                stage.invalidate()
                Toast.makeText(this,if(which==0)"Touch the game screen to place Tap Location" else "Touch the game screen to place Trigger Area",Toast.LENGTH_LONG).show()
            }.show()
    }

    private fun shareConfig(){
        save()
        val send=Intent(Intent.ACTION_SEND).apply{type="application/json";putExtra(Intent.EXTRA_SUBJECT,"4W7W Keymap");putExtra(Intent.EXTRA_TEXT,KeymapRepository.exportJson(this@KeymapActivity))}
        startActivity(Intent.createChooser(send,"Share keymap"))
    }
    private fun importConfig(){
        val pick=Intent(Intent.ACTION_OPEN_DOCUMENT).apply{addCategory(Intent.CATEGORY_OPENABLE);type="application/json"}
        try{startActivityForResult(pick,IMPORT_REQUEST)}catch(_:Throwable){Toast.makeText(this,"No file picker available",Toast.LENGTH_LONG).show()}
    }
    @Deprecated("Deprecated in Android API; retained for API 26 compatibility")
    override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){
        super.onActivityResult(requestCode,resultCode,data)
        if(requestCode==IMPORT_REQUEST&&resultCode==RESULT_OK){
            val uri=data?.data?:return
            try{
                val raw=contentResolver.openInputStream(uri)?.bufferedReader()?.use{it.readText()} ?: ""
                if(KeymapRepository.importJson(this,raw)){
                    items.clear();items.addAll(KeymapRepository.all(this));selected=0;stage.invalidate()
                    Toast.makeText(this,"Keymap imported",Toast.LENGTH_SHORT).show()
                }else Toast.makeText(this,"Invalid keymap file",Toast.LENGTH_LONG).show()
            }catch(_:Throwable){Toast.makeText(this,"Could not read keymap file",Toast.LENGTH_LONG).show()}
        }
    }
    private fun save(){KeymapRepository.save(this,items)}
    private fun settings(){
        if(items.isEmpty())return
        val current=items[selected]
        val dialog=android.app.Dialog(this)
        val content=LinearLayout(this).apply{orientation=1;setPadding(dp(20),dp(12),dp(20),dp(12));setBackgroundColor(orange)}
        content.addView(TextView(this).apply{text="Configuration";textSize=18f;gravity=Gravity.CENTER;setTextColor(Color.WHITE);setPadding(0,0,0,dp(10))})
        content.addView(TextView(this).apply{text="Introduction";textSize=13f;setTextColor(Color.WHITE);setPadding(0,dp(8),0,dp(4))})
        content.addView(TextView(this).apply{text="Simulates screen touching with different types to choose from";textSize=11f;setTextColor(Color.WHITE)})
        content.addView(TextView(this).apply{text="Types";textSize=12f;setTextColor(Color.WHITE);setPadding(0,dp(14),0,dp(6))})
        val labels=listOf("Press","Tap","Crazy Tap","Twice Tap","Release Tap")
        var intervalBlock:View?=null
        val choices=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER}
        val choiceViews=mutableListOf<TextView>()
        var chosen=current.trigger
        fun refreshChoices(){
            choiceViews.forEachIndexed{index,v->
                val active=TouchTrigger.values()[index]==chosen
                v.setTextColor(if(active)orange else Color.WHITE)
                v.background=GradientDrawable().apply{cornerRadius=dp(3).toFloat();setColor(if(active)Color.WHITE else Color.TRANSPARENT);setStroke(dp(1),Color.WHITE)}
            }
        }
        labels.forEachIndexed{index,label->
            val v=TextView(this).apply{text=label;textSize=10f;gravity=Gravity.CENTER;setPadding(dp(4),dp(7),dp(4),dp(7));setOnClickListener{chosen=TouchTrigger.values()[index];refreshChoices();intervalBlock?.visibility=if(chosen==TouchTrigger.CRAZY_TAP)View.VISIBLE else View.GONE}}
            choiceViews.add(v);choices.addView(v,LinearLayout.LayoutParams(0,dp(34),1f))
        }
        content.addView(choices);refreshChoices()
        fun addHelpRow(title:String,initial:Int):Pair<LinearLayout,SeekBar>{
            val block=LinearLayout(this).apply{orientation=1}
            val line=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER_VERTICAL}
            val value=TextView(this).apply{text=title+"   "+initial.toFloat();textSize=12f;setTextColor(Color.WHITE)}
            line.addView(value,LinearLayout.LayoutParams(0,dp(26),1f))
            line.addView(TextView(this).apply{text="?";textSize=12f;gravity=Gravity.CENTER;setTextColor(orange);background=GradientDrawable().apply{shape=GradientDrawable.OVAL;setColor(Color.WHITE)};setOnClickListener{android.widget.Toast.makeText(this@KeymapActivity,if(title.startsWith("Tap Duration"))"How long the simulated touch is held." else "Time between repeated simulated touches.",Toast.LENGTH_LONG).show()}},LinearLayout.LayoutParams(dp(22),dp(22)))
            block.addView(line)
            val controls=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER_VERTICAL}
            val seek=SeekBar(this).apply{max=1999;progress=initial.coerceIn(1,2000)-1;progressTintList=android.content.res.ColorStateList.valueOf(Color.WHITE);thumbTintList=android.content.res.ColorStateList.valueOf(Color.WHITE)}
            val minus=TextView(this).apply{text="−";textSize=22f;gravity=Gravity.CENTER;setTextColor(Color.WHITE);setOnClickListener{seek.progress=(seek.progress-10).coerceAtLeast(0)}}
            val plus=TextView(this).apply{text="+";textSize=20f;gravity=Gravity.CENTER;setTextColor(Color.WHITE);setOnClickListener{seek.progress=(seek.progress+10).coerceAtMost(seek.max)}}
            controls.addView(minus,LinearLayout.LayoutParams(dp(30),dp(38)))
            controls.addView(seek,LinearLayout.LayoutParams(0,dp(38),1f))
            controls.addView(plus,LinearLayout.LayoutParams(dp(30),dp(38)))
            block.addView(controls)
            seek.setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                override fun onProgressChanged(s:SeekBar?,p:Int,from:Boolean){value.text=title+"   "+(p+1).toFloat()}
                override fun onStartTrackingTouch(s:SeekBar?){}
                override fun onStopTrackingTouch(s:SeekBar?){}
            })
            return block to seek
        }
        val (durationBlock,durationSeek)=addHelpRow("Tap Duration(ms)",current.tapDurationMs)
        content.addView(durationBlock)
        val (interval,intervalSeek)=addHelpRow("Tap Interval(ms)",current.tapIntervalMs)
        intervalBlock=interval
        content.addView(interval)
        interval.visibility=if(chosen==TouchTrigger.CRAZY_TAP)View.VISIBLE else View.GONE
        content.addView(View(this),LinearLayout.LayoutParams(-1,0,1f))
        val close=TextView(this).apply{text="CLOSE";textSize=13f;gravity=Gravity.CENTER;setTextColor(orange);background=GradientDrawable().apply{cornerRadius=dp(8).toFloat();setColor(Color.WHITE)};setPadding(dp(18),dp(10),dp(18),dp(10));setOnClickListener{
            items[selected]=current.copy(trigger=chosen,tapDurationMs=durationSeek.progress+1,tapIntervalMs=intervalSeek.progress+1)
            save();stage.invalidate();dialog.dismiss()
        }}
        content.addView(close,LinearLayout.LayoutParams(dp(112),dp(44)).apply{gravity=Gravity.END;topMargin=dp(14)})
        dialog.setContentView(content)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.window?.setLayout((resources.displayMetrics.widthPixels*.59f).toInt(),-1)
        dialog.window?.setGravity(Gravity.END)
        dialog.show()
        dialog.window?.setLayout((resources.displayMetrics.widthPixels*.5f).toInt(),-1)
        dialog.window?.setGravity(Gravity.END)
    }
    private fun settingSlider(parent:LinearLayout,title:String,min:Int,max:Int,value:Int):SeekBar{
        parent.addView(TextView(this).apply{text=title+"   "+value.toFloat();textSize=12f;setTextColor(Color.WHITE);setPadding(0,dp(12),0,0)})
        return SeekBar(this).apply{this.max=max-min;progress=(value-min).coerceIn(0,this.max);progressTintList=android.content.res.ColorStateList.valueOf(Color.WHITE);thumbTintList=android.content.res.ColorStateList.valueOf(Color.WHITE);parent.addView(this)}
    }
    private inner class EditorStage:View(this){
        private val p=Paint(3)
        private var dragMode=""
        private var downX=0f
        private var downY=0f
        private var startRadius=.075f
        private var startComponent:TouchComponent?=null
        private fun dist(x:Float,y:Float,a:Float,b:Float)=hypot(x-a,y-b)
        override fun onDraw(canvas:Canvas){
            super.onDraw(canvas)
            val w=width.toFloat();val h=height.toFloat()
            items.forEachIndexed{index,c->
                val tx=c.targetX*w;val ty=c.targetY*h;val gx=c.triggerX*w;val gy=c.triggerY*h;val radius=c.triggerRadius*w
                p.style=Paint.Style.STROKE;p.strokeWidth=dp(2).toFloat();p.color=0xffff8b2b.toInt()
                if(index==selected){p.alpha=175;canvas.drawLine(0f,ty,w,ty,p);canvas.drawLine(tx,0f,tx,h,p);p.alpha=255}
                canvas.drawCircle(tx,ty,dp(17).toFloat(),p)
                p.style=Paint.Style.FILL;p.textSize=dp(10).toFloat();canvas.drawText("Tap",tx-dp(12),ty-dp(22),p)
                p.color=orange;p.alpha=165;canvas.drawCircle(gx,gy,radius,p);p.alpha=255
                p.color=0xff416eff.toInt()
                for(a in 0..3){val angle=a*Math.PI/2;canvas.drawCircle(gx+(kotlin.math.cos(angle)*radius).toFloat(),gy+(kotlin.math.sin(angle)*radius).toFloat(),dp(6).toFloat(),p)}
                p.color=Color.WHITE;p.textSize=dp(12).toFloat();canvas.drawText("Trigger Area",gx-dp(32),gy+dp(4),p)
                drawControl(canvas,gx+radius+dp(20),gy-radius-dp(14),"⚙",orange)
                drawControl(canvas,gx-radius-dp(20),gy-radius-dp(14),"×",0xffef3340.toInt())
                drawControl(canvas,tx+dp(38),ty-dp(12),"⚙",orange)
                if(index==selected){p.color=orange;p.style=Paint.Style.STROKE;p.strokeWidth=dp(2).toFloat();canvas.drawCircle(tx,ty,dp(22).toFloat(),p)}
            }
            if(placement.isNotEmpty()){
                p.color=Color.WHITE;p.textSize=dp(13).toFloat();canvas.drawText(if(placement=="target")"Place Tap Location" else "Place Trigger Area",dp(18).toFloat(),height-dp(24).toFloat(),p)
            }
        }
        private fun drawControl(canvas:Canvas,x:Float,y:Float,label:String,color:Int){
            p.style=Paint.Style.FILL;p.color=color;canvas.drawCircle(x,y,dp(15).toFloat(),p)
            p.color=Color.WHITE;p.textSize=dp(18).toFloat();p.textAlign=Paint.Align.CENTER
            canvas.drawText(label,x,y+dp(6),p);p.textAlign=Paint.Align.LEFT
        }
        override fun onTouchEvent(e:MotionEvent):Boolean{
            if(items.isEmpty())return true
            val c=items[selected]
            val tx=c.targetX*width;val ty=c.targetY*height;val gx=c.triggerX*width;val gy=c.triggerY*height;val radius=c.triggerRadius*width
            when(e.actionMasked){
                MotionEvent.ACTION_DOWN->{
                    downX=e.x;downY=e.y;startComponent=c;startRadius=c.triggerRadius
                    dragMode=when{
                        dist(e.x,e.y,gx+radius,gy)<dp(14)->"resizeRight"
                        dist(e.x,e.y,gx-radius,gy)<dp(14)->"resizeLeft"
                        dist(e.x,e.y,gx,gy+radius)<dp(14)->"resizeBottom"
                        dist(e.x,e.y,gx,gy-radius)<dp(14)->"resizeTop"
                        dist(e.x,e.y,tx+dp(38),ty-dp(12))<dp(20)->"targetGear"
                        dist(e.x,e.y,gx+radius+dp(20),gy-radius-dp(14))<dp(20)->"gear"
                        dist(e.x,e.y,gx-radius-dp(20),gy-radius-dp(14))<dp(20)->"delete"
                        dist(e.x,e.y,tx,ty)<dp(28)->"moveTarget"
                        dist(e.x,e.y,gx,gy)<radius+dp(10)->"moveTrigger"
                        else->""
                    }
                    return true
                }
                MotionEvent.ACTION_MOVE->{
                    val old=startComponent ?: c
                    when(dragMode){
                        "resizeRight","resizeLeft","resizeBottom","resizeTop"->{
                            val newR=when(dragMode){"resizeRight"->dist(e.x,gy,gx,gy);"resizeLeft"->dist(e.x,gy,gx,gy);"resizeBottom"->dist(gx,e.y,gx,gy);else->dist(gx,e.y,gx,gy)}
                            items[selected]=old.copy(triggerRadius=(newR/width).coerceIn(.025f,.25f))
                        }
                        "moveTarget"->items[selected]=old.copy(targetX=(old.targetX+(e.x-downX)/width).coerceIn(0f,1f),targetY=(old.targetY+(e.y-downY)/height).coerceIn(0f,1f))
                        "moveTrigger"->items[selected]=old.copy(triggerX=(old.triggerX+(e.x-downX)/width).coerceIn(0f,1f),triggerY=(old.triggerY+(e.y-downY)/height).coerceIn(0f,1f))
                    }
                    if(dragMode.startsWith("move")){downX=e.x;downY=e.y;startComponent=items[selected]}
                    invalidate();return true
                }
                MotionEvent.ACTION_UP->{
                    if(placement.isNotEmpty()){
                        items[selected]=if(placement=="target")c.copy(targetX=e.x/width,targetY=e.y/height) else c.copy(triggerX=e.x/width,triggerY=e.y/height)
                        placement="";invalidate();return true
                    }
                    when(dragMode){
                        "gear","targetGear"->settings()
                        "delete"->{items.removeAt(selected);selected=(selected-1).coerceAtLeast(0);save()}
                    }
                    dragMode="";invalidate();return true
                }
            }
            return true
        }
    }
    private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
}
