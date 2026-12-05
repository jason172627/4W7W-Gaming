package com.w7w.gaming

import android.app.Activity
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView

class KeymapSettingsActivity:Activity(){
    private val orange=0xfff47716.toInt()
    private val colors=intArrayOf(Color.WHITE,Color.BLACK,0xffff3030.toInt(),0xff20c45a.toInt(),0xffaa65ed.toInt(),0xffffdf76.toInt(),0xffff6b16.toInt(),0xff00d9df.toInt())
    private val prefs by lazy{getSharedPreferences("4w7w_settings",MODE_PRIVATE)}
    private lateinit var preview:TextView
    private lateinit var alphaLabel:TextView
    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState)
        val root=LinearLayout(this).apply{orientation=1;setPadding(dp(18),dp(12),dp(18),dp(16));setBackgroundColor(orange)}
        root.addView(TextView(this).apply{text="Keymap Settings";textSize=19f;gravity=Gravity.CENTER;setTextColor(Color.WHITE);setPadding(0,0,0,dp(12))})
        root.addView(toggle("Show Quick Enable Panel","quick_enable_panel",true))
        root.addView(toggle("Show Indicator","keymap_show_indicator",true))
        root.addView(TextView(this).apply{text="Indicator Color";textSize=13f;setTextColor(Color.WHITE);setPadding(0,dp(12),0,dp(8))})
        val row=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER}
        colors.forEachIndexed{index,color->
            val swatch=TextView(this).apply{text=" ";setBackgroundColor(color);setOnClickListener{prefs.edit().putInt("keymap_indicator_color",index).apply();updatePreview()}}
            row.addView(swatch,LinearLayout.LayoutParams(0,dp(38),1f).apply{setMargins(dp(3),0,dp(3),0)})
        }
        root.addView(row)
        alphaLabel=TextView(this).apply{textSize=13f;setTextColor(Color.WHITE);gravity=Gravity.CENTER;setPadding(0,dp(12),0,dp(2))}
        root.addView(alphaLabel)
        val alphaRow=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER_VERTICAL}
        alphaRow.addView(button("−") { setAlpha((prefs.getInt("keymap_indicator_alpha",90)-5).coerceAtLeast(0)) })
        alphaRow.addView(SeekBar(this).apply{max=100;progress=prefs.getInt("keymap_indicator_alpha",90).coerceIn(0,100);setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
            override fun onProgressChanged(s:SeekBar?,v:Int,from:Boolean){if(from)setAlpha(v)}
            override fun onStartTrackingTouch(s:SeekBar?){}
            override fun onStopTrackingTouch(s:SeekBar?){}
        })},LinearLayout.LayoutParams(0,dp(42),1f))
        alphaRow.addView(button("+"){setAlpha((prefs.getInt("keymap_indicator_alpha",90)+5).coerceAtMost(100))})
        root.addView(alphaRow)
        root.addView(TextView(this).apply{text="Indicator example";textSize=13f;setTextColor(Color.WHITE);setPadding(0,dp(12),0,dp(8))})
        preview=TextView(this).apply{text="Trigger Area";gravity=Gravity.CENTER;textSize=13f;setTextColor(Color.WHITE);background=GradientDrawable().apply{shape=GradientDrawable.OVAL;setColor(0xff999999.toInt());setStroke(dp(3),Color.WHITE,dp(3).toFloat(),dp(2).toFloat())}}
        val previewRow=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER}
        previewRow.addView(preview,LinearLayout.LayoutParams(dp(140),dp(110)).apply{rightMargin=dp(12)})
        previewRow.addView(TextView(this).apply{text="Trigger Area";gravity=Gravity.CENTER;textSize=13f;setTextColor(Color.WHITE);background=GradientDrawable().apply{shape=GradientDrawable.OVAL;setColor(0xff3d3d3d.toInt());setStroke(dp(3),Color.WHITE,dp(3).toFloat(),dp(2).toFloat())}},LinearLayout.LayoutParams(dp(140),dp(110)))
        root.addView(previewRow)
        root.addView(Button(this).apply{text="CLOSE";isAllCaps=true;setTextColor(orange);background=GradientDrawable().apply{cornerRadius=dp(8).toFloat();setColor(Color.WHITE)};setOnClickListener{finish()}})
        setContentView(root);updatePreview()
    }
    private fun toggle(title:String,key:String,default:Boolean)=Switch(this).apply{text=title;textSize=14f;setTextColor(Color.WHITE);isChecked=prefs.getBoolean(key,default);setPadding(0,dp(8),0,dp(8));setOnCheckedChangeListener{_,v->prefs.edit().putBoolean(key,v).apply()}}
    private fun button(t:String,action:()->Unit)=Button(this).apply{text=t;isAllCaps=false;setTextColor(Color.WHITE);textSize=18f;setOnClickListener{action()}}
    private fun setAlpha(v:Int){prefs.edit().putInt("keymap_indicator_alpha",v).apply();updatePreview()}
    private fun updatePreview(){val v=prefs.getInt("keymap_indicator_alpha",90).coerceIn(0,100);alphaLabel.text="Indicator Alpha    $v.0";preview.alpha=v/100f}
    private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
}
