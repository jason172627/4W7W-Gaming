package com.w7w.gaming

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView

class CrosshairSettingsActivity:Activity(){
    private val prefs by lazy{getSharedPreferences("4w7w_settings",MODE_PRIVATE)}
    private val orange=0xffff7015.toInt()
    private val names=listOf("Circle","Circle Cross","Cross","Square Cross","Dot","Dot Only")
    // GG selector order: white, black, purple, green, red, yellow, orange, cyan.
    private val colors=intArrayOf(Color.WHITE,Color.BLACK,0xffbb86fc.toInt(),0xff34c759.toInt(),0xffff3030.toInt(),0xffffdf76.toInt(),0xffffa500.toInt(),0xff00ffff.toInt())
    private var style=1
    private var color=0
    private var size=30
    private var x=0
    private var y=0
    private val white=Color.WHITE

    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState)
        style=prefs.getInt("crosshair_style",1).coerceIn(1,6)
        color=prefs.getInt("crosshair_color",0).coerceIn(0,7)
        size=prefs.getInt("crosshair_size",30).coerceIn(5,500)
        x=prefs.getInt("crosshair_x",0).coerceIn(-100,100)
        y=prefs.getInt("crosshair_y",0).coerceIn(-100,100)

        window.setBackgroundDrawableResource(android.R.color.transparent)
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_FULLSCREEN or android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        window.setDimAmount(.58f)
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility=(View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN)

        val root=FrameLayout(this)
        val panel=LinearLayout(this).apply{
            orientation=LinearLayout.VERTICAL
            setPadding(dp(18),dp(12),dp(18),dp(16))
            setBackgroundColor(orange)
        }
        panel.addView(TextView(this).apply{
            text="Virtual crosshair settings";textSize=19f;gravity=Gravity.CENTER
            setTextColor(white);setPadding(0,0,0,dp(12))
        })
        val enabled=Switch(this).apply{
            text="Show Crosshair";textSize=14f;setTextColor(white)
            isChecked=prefs.getBoolean("crosshair_running",false)
            thumbTintList=android.content.res.ColorStateList.valueOf(Color.WHITE)
            trackTintList=android.content.res.ColorStateList.valueOf(0xffa94b12.toInt())
            setPadding(0,dp(8),0,dp(8))
            setOnCheckedChangeListener{_,checked->if(checked)showCrosshair() else stopCrosshair()}
        }
        panel.addView(enabled,LinearLayout.LayoutParams(-1,dp(56)))

        panel.addView(sectionLabel("Crosshair Style"))
        val styleScroll=HorizontalScrollView(this).apply{isHorizontalScrollBarEnabled=false}
        val styleRow=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL}
        val styleButtons=mutableListOf<TextView>()
        fun refreshStyles(){
            styleButtons.forEachIndexed{index,v->
                val selected=style==index+1
                v.setTextColor(if(selected)orange else 0xff666bd5.toInt())
                v.background=GradientDrawable().apply{
                    cornerRadius=dp(3).toFloat()
                    setColor(if(selected)0xffffeadb.toInt() else 0xfffff4e8.toInt())
                }
            }
        }
        names.forEachIndexed{index,label->
            val v=TextView(this).apply{
                text=label;textSize=12f;gravity=Gravity.CENTER
                setPadding(dp(12),dp(10),dp(12),dp(10))
                setOnClickListener{style=index+1;save();refreshStyles();if(isRunning())showCrosshair()}
            }
            styleButtons.add(v)
            styleRow.addView(v,LinearLayout.LayoutParams(-2,dp(48)))
            if(index<names.lastIndex)styleRow.addView(View(this).apply{setBackgroundColor(0xffd2bcae.toInt())},LinearLayout.LayoutParams(dp(1),dp(26)).apply{gravity=Gravity.CENTER_VERTICAL})
        }
        styleScroll.addView(styleRow)
        panel.addView(styleScroll,LinearLayout.LayoutParams(-1,dp(58)))
        refreshStyles()

        panel.addView(sectionLabel("Color"))
        val colorRow=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER}
        colors.forEachIndexed{index,c->
            val swatch=TextView(this).apply{
                text=""
                background=GradientDrawable().apply{
                    setColor(c)
                    setStroke(if(this@CrosshairSettingsActivity.color==index)dp(3) else dp(1),if(this@CrosshairSettingsActivity.color==index)0xffffd6b8.toInt() else 0x55ffffff)
                }
                setOnClickListener{color=index;save();refreshColors(colorRow);if(isRunning())showCrosshair()}
            }
            colorRow.addView(swatch,LinearLayout.LayoutParams(0,dp(42),1f).apply{setMargins(dp(3),0,dp(3),0)})
        }
        panel.addView(colorRow)
        refreshColors(colorRow)

        panel.addView(valueSlider("Size",5,500,size){size=it;save()})
        panel.addView(valueSlider("Horizontal Offset",-100,100,x){x=it;save()})
        panel.addView(valueSlider("Vertical Offset",-100,100,y){y=it;save()})
        panel.addView(View(this),LinearLayout.LayoutParams(-1,0,1f))
        panel.addView(Button(this).apply{
            text="CLOSE";isAllCaps=false;textSize=14f;setTextColor(orange)
            background=GradientDrawable().apply{cornerRadius=dp(8).toFloat();setColor(Color.WHITE)}
            setOnClickListener{finish()}
        },LinearLayout.LayoutParams(dp(150),dp(46)).apply{gravity=Gravity.END;topMargin=dp(12)})
        root.addView(panel,FrameLayout.LayoutParams((resources.displayMetrics.widthPixels*.575f).toInt(),-1,Gravity.END))
        setContentView(root)
    }

    private fun sectionLabel(label:String)=TextView(this).apply{
        text=label;textSize=13f;setTextColor(white);setPadding(0,dp(10),0,dp(6))
    }
    private fun refreshColors(row:LinearLayout){
        for(i in 0 until row.childCount){
            val v=row.getChildAt(i) as TextView
            v.background=GradientDrawable().apply{
                setColor(this@CrosshairSettingsActivity.colors[i])
                setStroke(if(this@CrosshairSettingsActivity.color==i)dp(3) else dp(1),if(this@CrosshairSettingsActivity.color==i)0xffffd6b8.toInt() else 0x55ffffff)
            }
        }
    }
    private fun valueSlider(label:String,min:Int,max:Int,value:Int,onChange:(Int)->Unit):View{
        val box=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
        val text=TextView(this).apply{text="$label     $value.0";textSize=13f;gravity=Gravity.CENTER;setTextColor(white);setPadding(0,dp(6),0,dp(2))}
        box.addView(text)
        val row=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL}
        lateinit var seek:SeekBar
        fun update(v:Int){text.text="$label     $v.0";onChange(v)}
        row.addView(valueButton("−"){seek.progress=(seek.progress-1).coerceAtLeast(0);if(isRunning())showCrosshair()},LinearLayout.LayoutParams(dp(42),dp(42)))
        seek=SeekBar(this).apply{
            this.max=max-min;progress=(value-min).coerceIn(0,this.max)
            progressTintList=android.content.res.ColorStateList.valueOf(white)
            thumbTintList=android.content.res.ColorStateList.valueOf(0xfffff1df.toInt())
            setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                override fun onProgressChanged(s:SeekBar?,p:Int,from:Boolean){text.text="$label     ${p+min}.0";onChange(p+min)}
                override fun onStartTrackingTouch(s:SeekBar?){}
                override fun onStopTrackingTouch(s:SeekBar?){if(isRunning())showCrosshair()}
            })
        }
        row.addView(seek,LinearLayout.LayoutParams(0,dp(42),1f))
        row.addView(valueButton("+"){seek.progress=(seek.progress+1).coerceAtMost(seek.max);if(isRunning())showCrosshair()},LinearLayout.LayoutParams(dp(42),dp(42)))
        box.addView(row)
        return box
    }
    private fun valueButton(label:String,action:()->Unit)=TextView(this).apply{
        text=label;textSize=22f;gravity=Gravity.CENTER;setTextColor(white)
        background=GradientDrawable().apply{shape=GradientDrawable.OVAL;setColor(Color.TRANSPARENT);setStroke(dp(2),white)}
        setOnClickListener{action()}
    }
    private fun save(){
        prefs.edit().putInt("crosshair_style",style).putInt("crosshair_color",color)
            .putInt("crosshair_size",size).putInt("crosshair_x",x).putInt("crosshair_y",y).apply()
    }
    private fun isRunning()=prefs.getBoolean("crosshair_running",false)
    private fun showCrosshair(){
        save()
        val intent=Intent(this,CrosshairOverlayService::class.java).apply{
            action=CrosshairOverlayService.SHOW
            putExtra(CrosshairOverlayService.STYLE,style);putExtra(CrosshairOverlayService.COLOR,colors[color])
            putExtra(CrosshairOverlayService.SIZE,size);putExtra(CrosshairOverlayService.OFFSET_X,x);putExtra(CrosshairOverlayService.OFFSET_Y,y)
        }
        try{
            if(Build.VERSION.SDK_INT>=26)startForegroundService(intent) else startService(intent)
            prefs.edit().putBoolean("crosshair_running",true).apply()
        }catch(_:Throwable){}
    }
    private fun stopCrosshair(){
        stopService(Intent(this,CrosshairOverlayService::class.java).setAction(CrosshairOverlayService.STOP))
        prefs.edit().putBoolean("crosshair_running",false).apply()
    }
    private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
}