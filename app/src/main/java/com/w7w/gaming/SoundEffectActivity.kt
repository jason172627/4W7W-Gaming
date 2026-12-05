package com.w7w.gaming

import android.app.Activity
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView

class SoundEffectActivity:Activity() {
    private val bg=Color.rgb(12,13,16)
    private val panel=Color.rgb(25,27,32)
    private val red=Color.rgb(205,45,55)
    private val muted=0xFFB7BAC2.toInt()
    private lateinit var body:LinearLayout
    private lateinit var status:TextView
    private lateinit var power:Switch

    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor=bg;window.navigationBarColor=bg
        val page=LinearLayout(this).apply{orientation=1;setBackgroundColor(bg);setPadding(dp(18),dp(24),dp(18),dp(20))}
        page.addView(TextView(this).apply{text="SOUND EFFECT";textSize=22f;setTextColor(Color.WHITE);typeface=android.graphics.Typeface.DEFAULT_BOLD})
        page.addView(TextView(this).apply{text="System output equalizer • changes only while enabled";textSize=12f;setTextColor(muted);setPadding(0,dp(5),0,dp(16))})
        status=TextView(this).apply{textSize=12f;setTextColor(muted);setPadding(0,dp(4),0,dp(10))};page.addView(status)
        power=Switch(this).apply{
            text="Enable sound effect";setTextColor(Color.WHITE);isChecked=SoundEffectController.isEnabled(this@SoundEffectActivity)
            setOnCheckedChangeListener{_,checked->
                val ok=SoundEffectController.setEnabled(this@SoundEffectActivity,checked)
                if(!ok){isChecked=false;status.text="This device does not expose a compatible output equalizer."}
                else{status.text=if(checked)"Equalizer enabled" else "Equalizer disabled";renderBands()}
            }
        }
        page.addView(power)
        val presets=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL}
        presets.addView(button("Flat"){applyPreset(0)})
        presets.addView(button("Bass"){applyPreset(1)})
        presets.addView(button("Vocal"){applyPreset(2)})
        page.addView(presets)
        val scroll=ScrollView(this)
        body=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
        scroll.addView(body)
        page.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        page.addView(button("Done"){finish()})
        setContentView(page)
        renderBands()
    }

    private fun renderBands() {
        body.removeAllViews()
        if(!power.isChecked) {
            status.text="Equalizer is off. Enable it to adjust the available bands."
            return
        }
        val count=SoundEffectController.bandCount(this)
        if(count<=0) {status.text="No compatible equalizer is available on this device.";return}
        val range=SoundEffectController.range(this)
        val gains=SoundEffectController.gains(this)
        status.text=count.toString()+" frequency bands • range "+range[0]+" to "+range[1]+" mB"
        for(i in 0 until count) {
            val hz=SoundEffectController.centerFrequency(this,i)
            val freq=frequencyLabel(hz)
            val row=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(12),dp(8),dp(12),dp(8));background=card()}
            val value=TextView(this).apply{text=freq+"  •  "+gains.getOrElse(i){0}+" mB";textSize=12f;setTextColor(Color.WHITE)}
            row.addView(value)
            row.addView(SeekBar(this).apply{
                max=range[1]-range[0]
                progress=(gains.getOrElse(i){0}-range[0]).coerceIn(0,max)
                setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                    override fun onProgressChanged(seek:SeekBar?,p:Int,fromUser:Boolean){
                        if(fromUser){val v=p+range[0];value.text=freq+"  •  "+v+" mB";SoundEffectController.setBandGain(this@SoundEffectActivity,i,v)}
                    }
                    override fun onStartTrackingTouch(seek:SeekBar?){}
                    override fun onStopTrackingTouch(seek:SeekBar?){}
                })
            })
            body.addView(row,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(7)})
        }
    }

    private fun frequencyLabel(hz:Int):String = if(hz>=1000) String.format("%.1f kHz",hz/1000f) else hz.toString()+" Hz"
    private fun applyPreset(preset:Int) {
        if(!power.isChecked) power.isChecked=true
        if(SoundEffectController.setPreset(this,preset)) renderBands() else status.text="Preset could not be applied on this device."
    }
    private fun button(label:String,action:()->Unit)=Button(this).apply{
        text=label;isAllCaps=false;textSize=11f;setTextColor(Color.WHITE)
        background=GradientDrawable().apply{cornerRadius=dp(8).toFloat();setColor(red)}
        setOnClickListener{action()}
    }
    private fun card()=GradientDrawable().apply{cornerRadius=dp(10).toFloat();setColor(panel)}
    private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
}
