package com.w7w.gaming

import android.app.Activity
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.text.InputType
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView

class KeymapSettingsActivity:Activity() {
    private val colors=intArrayOf(Color.WHITE,0xFFFF3B30.toInt(),0xFF34C759.toInt(),0xFF00A8FF.toInt(),0xFFFFD60A.toInt())
    private val names=listOf("White","Red","Green","Blue","Yellow")
    private val bg=Color.rgb(12,13,16)
    private val panel=Color.rgb(25,27,32)
    private val red=Color.rgb(205,45,55)
    private val prefs by lazy{getSharedPreferences("4w7w_settings",MODE_PRIVATE)}
    private lateinit var colorButtons:List<Button>
    private lateinit var alphaLabel:TextView
    private lateinit var packageField:EditText

    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        val page=LinearLayout(this).apply{orientation=1;setBackgroundColor(bg);setPadding(dp(18),dp(24),dp(18),dp(20))}
        page.addView(TextView(this).apply{text="KEYMAP SETTINGS";textSize=22f;setTextColor(Color.WHITE);typeface=android.graphics.Typeface.DEFAULT_BOLD})
        page.addView(TextView(this).apply{text="Indicator display preferences";textSize=12f;setTextColor(0xFFB7BAC2.toInt());setPadding(0,dp(5),0,dp(18))})
        page.addView(TextView(this).apply{text="Target game package";textSize=12f;setTextColor(Color.WHITE);setPadding(0,dp(18),0,dp(5))})
        packageField=EditText(this).apply{setSingleLine(true);inputType=InputType.TYPE_CLASS_TEXT;setText(prefs.getString("target_game_package","com.tencent.ig"));setTextColor(Color.WHITE);setHintTextColor(0xFF777B84.toInt());hint="e.g. com.tencent.ig";setPadding(dp(10),dp(8),dp(10),dp(8));setBackgroundColor(panel)}
        page.addView(packageField)
        page.addView(Switch(this).apply{
            text="Show key indicators";setTextColor(Color.WHITE)
            isChecked=prefs.getBoolean("keymap_show_indicator",true)
            setOnCheckedChangeListener{_,checked->prefs.edit().putBoolean("keymap_show_indicator",checked).apply()}
        })
        page.addView(TextView(this).apply{text="Indicator color";textSize=12f;setTextColor(Color.WHITE);setPadding(0,dp(18),0,dp(6))})
        val current=prefs.getInt("keymap_indicator_color",0)
        colorButtons=colors.mapIndexed{index,color->Button(this).apply{
            text=names[index];isAllCaps=false;textSize=10f;setTextColor(if(color==Color.WHITE)Color.BLACK else Color.WHITE)
            setBackgroundColor(if(index==current)red else panel)
            setOnClickListener{prefs.edit().putInt("keymap_indicator_color",index).apply();refreshColors()}
        }}
        val row=LinearLayout(this).apply{orientation=0}
        colorButtons.forEach{row.addView(it,LinearLayout.LayoutParams(0,dp(44),1f).apply{rightMargin=dp(3)})}
        page.addView(row)
        alphaLabel=TextView(this).apply{textSize=12f;setTextColor(Color.WHITE);setPadding(0,dp(18),0,dp(4))}
        page.addView(alphaLabel)
        page.addView(SeekBar(this).apply{
            max=100;progress=prefs.getInt("keymap_indicator_alpha",85).coerceIn(0,100)
            updateAlpha(progress)
            setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                override fun onProgressChanged(seek:SeekBar?,value:Int,fromUser:Boolean){updateAlpha(value);if(fromUser)prefs.edit().putInt("keymap_indicator_alpha",value).apply()}
                override fun onStartTrackingTouch(seek:SeekBar?){}
                override fun onStopTrackingTouch(seek:SeekBar?){}
            })
        })
        page.addView(Button(this).apply{text="Done";isAllCaps=false;setTextColor(Color.WHITE);background=GradientDrawable().apply{cornerRadius=dp(8).toFloat();setColor(red)};setOnClickListener{val pkg=packageField.text.toString().trim();if(pkg.isNotEmpty())prefs.edit().putString("target_game_package",pkg).apply();finish()}})
        setContentView(page)
    }
    private fun refreshColors(){val selected=prefs.getInt("keymap_indicator_color",0);colorButtons.forEachIndexed{index,b->b.setBackgroundColor(if(index==selected)red else panel)}}
    private fun updateAlpha(value:Int){alphaLabel.text="Indicator opacity: "+value+"%"}
    private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
}
