package com.w7w.gaming

import android.app.Activity
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView

class SoundEffectActivity:Activity() {
    private val orange=0xffff7015.toInt()
    private val white=Color.WHITE
    private val muted=0xffffe0ca.toInt()
    private lateinit var body:LinearLayout
    private lateinit var status:TextView
    private lateinit var power:Switch

    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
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
            text="Sound effect settings";textSize=19f;gravity=Gravity.CENTER
            setTextColor(white);setPadding(0,0,0,dp(12))
        })
        power=Switch(this).apply{
            text="Enable sound effect (might not work for some games such as Freefire)"
            textSize=13f;setTextColor(white)
            isChecked=SoundEffectController.isEnabled(this@SoundEffectActivity)
            thumbTintList=android.content.res.ColorStateList.valueOf(white)
            trackTintList=android.content.res.ColorStateList.valueOf(0xffa94b12.toInt())
            setPadding(0,dp(8),0,dp(8))
            setOnCheckedChangeListener{_,checked->setEffectEnabled(checked)}
        }
        panel.addView(power,LinearLayout.LayoutParams(-1,dp(62)))
        status=TextView(this).apply{
            textSize=12f;setTextColor(muted);setPadding(0,dp(4),0,dp(8))
        }
        panel.addView(status)
        val scroll=ScrollView(this)
        body=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
        scroll.addView(body)
        panel.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        panel.addView(Button(this).apply{
            text="CLOSE";isAllCaps=false;textSize=14f;setTextColor(orange)
            background=GradientDrawable().apply{cornerRadius=dp(8).toFloat();setColor(white)}
            setOnClickListener{finish()}
        },LinearLayout.LayoutParams(dp(150),dp(46)).apply{gravity=Gravity.END;topMargin=dp(12)})
        root.addView(panel,FrameLayout.LayoutParams((resources.displayMetrics.widthPixels*.575f).toInt(),-1,Gravity.END))
        setContentView(root)
        if(power.isChecked)SoundEffectController.setEnabled(this,true)
        renderBands()
    }

    private fun setEffectEnabled(enabled:Boolean){
        val ok=SoundEffectController.setEnabled(this,enabled)
        if(!ok){
            power.setOnCheckedChangeListener(null)
            power.isChecked=false
            power.setOnCheckedChangeListener{_,v->setEffectEnabled(v)}
            status.text="Device not support audio effect"
        }else{
            status.text=if(enabled)"Sound effect enabled" else "Sound effect disabled"
            renderBands()
        }
    }

    private fun renderBands() {
        body.removeAllViews()
        val count=SoundEffectController.bandCount(this)
        if(count<=0){
            status.text="Device not support audio effect"
            return
        }
        val range=SoundEffectController.range(this)
        val gains=SoundEffectController.gains(this)
        if(power.isChecked)status.text="$count frequency bands • ${range[0]} to ${range[1]} mB"
        else status.text="Sound effect is off"
        for(i in 0 until count) {
            val hz=SoundEffectController.centerFrequency(this,i)
            val label=if(hz>=1000)String.format("%.1f kHz",hz/1000f) else "$hz Hz"
            val row=LinearLayout(this).apply{
                orientation=LinearLayout.VERTICAL
                setPadding(dp(10),dp(5),dp(10),dp(5))
                background=GradientDrawable().apply{
                    cornerRadius=dp(5).toFloat()
                    setColor(0x22ffffff)
                    setStroke(dp(1),0x55ffffff)
                }
            }
            val value=TextView(this).apply{
                text="$label     ${gains.getOrElse(i){0}} mB"
                textSize=12f;setTextColor(white)
            }
            row.addView(value)
            row.addView(SeekBar(this).apply{
                max=range[1]-range[0]
                progress=(gains.getOrElse(i){0}-range[0]).coerceIn(0,max)
                isEnabled=power.isChecked
                progressTintList=android.content.res.ColorStateList.valueOf(white)
                thumbTintList=android.content.res.ColorStateList.valueOf(0xffffeadb.toInt())
                setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                    override fun onProgressChanged(seek:SeekBar?,p:Int,fromUser:Boolean){
                        if(fromUser){
                            val gain=p+range[0]
                            value.text="$label     $gain mB"
                            SoundEffectController.setBandGain(this@SoundEffectActivity,i,gain)
                        }
                    }
                    override fun onStartTrackingTouch(seek:SeekBar?){}
                    override fun onStopTrackingTouch(seek:SeekBar?){}
                })
            })
            body.addView(row,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(6)})
        }
    }
    private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
}