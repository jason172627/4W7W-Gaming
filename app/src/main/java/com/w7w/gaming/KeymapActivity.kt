package com.w7w.gaming

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.graphics.PointF
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class KeymapActivity:Activity() {
    private val red=Color.rgb(205,45,55)
    private val white=Color.WHITE
    private val muted=0xFFD6D6D6.toInt()
    private val mappings=mutableListOf<TapKeyMapping>()
    private var pending:PointF?=null
    private lateinit var root:FrameLayout
    private lateinit var hint:TextView
    private lateinit var list:LinearLayout
    private var pendingMarker:TextView?=null
    private val savedMarkers=mutableListOf<View>()

    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        mappings.addAll(KeymapRepository.all(this))
        window.setBackgroundDrawableResource(android.R.color.transparent)
        window.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
        window.setDimAmount(0f)
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility=(View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION)
        root=FrameLayout(this).apply{setBackgroundColor(0x66000000)}
        root.setOnTouchListener { _,event ->
            if(event.action==MotionEvent.ACTION_UP && event.y>dp(92) && event.y<root.height-list.height) {
                val x=(event.x/root.width).coerceIn(0f,1f)
                val y=(event.y/root.height).coerceIn(0f,1f)
                pendingMarker?.let { root.removeView(it) }
                pending=PointF(x,y)
                hint.text="Now press a key on your physical keyboard to bind this position. Tap elsewhere to choose another position."
                showPendingMarker(event.x,event.y)
            }
            true
        }
        val top=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(14),dp(10),dp(14),dp(10));background=panelBackground()}
        top.addView(TextView(this).apply{text="4W7W • KEYMAP EDITOR";textSize=14f;setTextColor(white);typeface=android.graphics.Typeface.DEFAULT_BOLD})
        hint=TextView(this).apply{text="Tap a position on the screen, then press the physical keyboard key you want to bind.";textSize=11f;setTextColor(muted);setPadding(0,dp(5),0,0)}
        top.addView(hint)
        root.addView(top,FrameLayout.LayoutParams(-1,-2,Gravity.TOP))
        list=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(10),dp(8),dp(10),dp(8));background=panelBackground()}
        val controls=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL}
        controls.addView(action("Clear all",false){mappings.clear();KeymapRepository.save(this@KeymapActivity,mappings);refreshList();renderSavedMarkers()})
        controls.addView(action("Done",true){KeymapRepository.save(this@KeymapActivity,mappings);finish()})
        list.addView(controls)
        root.addView(list,FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM))
        setContentView(root)
        refreshList()
        root.post { renderSavedMarkers() }
        if(!ShizukuInputBridge.isReady()) Toast.makeText(this,"Connect Shizuku and enable the 4W7W keyboard accessibility service before using mappings.",Toast.LENGTH_LONG).show()
    }

    override fun onKeyDown(keyCode:Int,event:KeyEvent):Boolean {
        val point=pending ?: return super.onKeyDown(keyCode,event)
        if(keyCode==KeyEvent.KEYCODE_BACK) return super.onKeyDown(keyCode,event)
        mappings.removeAll{it.keyCode==keyCode}
        mappings.add(TapKeyMapping(keyCode,point.x,point.y))
        pendingMarker?.text=KeymapRepository.keyName(keyCode)
        pendingMarker=null
        pending=null
        KeymapRepository.save(this,mappings)
        hint.text="Bound "+KeymapRepository.keyName(keyCode)+". Tap another position to add a key."
        refreshList()
        return true
    }

    private fun renderSavedMarkers() {
        savedMarkers.forEach { root.removeView(it) }; savedMarkers.clear()
        val prefs=getSharedPreferences("4w7w_settings",MODE_PRIVATE)
        if(!prefs.getBoolean("keymap_show_indicator",true)) return
        val palette=intArrayOf(Color.WHITE,0xFFFF3B30.toInt(),0xFF34C759.toInt(),0xFF00A8FF.toInt(),0xFFFFD60A.toInt())
        val color=palette[prefs.getInt("keymap_indicator_color",0).coerceIn(0,palette.lastIndex)]
        val alpha=prefs.getInt("keymap_indicator_alpha",85).coerceIn(0,100)/100f
        mappings.forEach { mapping ->
            val marker=TextView(this).apply{text=KeymapRepository.keyName(mapping.keyCode);gravity=Gravity.CENTER;textSize=9f;setTextColor(if(color==Color.WHITE)Color.BLACK else Color.WHITE);background=markerBackground(color);this.alpha=alpha}
            root.addView(marker,1,FrameLayout.LayoutParams(dp(42),dp(30)).apply{leftMargin=(mapping.x*root.width-dp(21)).toInt();topMargin=(mapping.y*root.height-dp(15)).toInt()})
            savedMarkers.add(marker)
        }
    }

    private fun showPendingMarker(x:Float,y:Float) {
        val marker=TextView(this).apply{text="?";gravity=Gravity.CENTER;textSize=13f;setTextColor(white);background=markerBackground(red)}
        pendingMarker=marker
        root.addView(marker,FrameLayout.LayoutParams(dp(32),dp(32)).apply{leftMargin=(x-dp(16)).toInt();topMargin=(y-dp(16)).toInt()})
    }

    private fun refreshList() {
        while(list.childCount>1) list.removeViewAt(1)
        mappings.forEach { mapping ->
            val row=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL}
            row.addView(TextView(this).apply{
                text=KeymapRepository.keyName(mapping.keyCode)+"  •  "+(mapping.x*100).toInt()+"%, "+(mapping.y*100).toInt()+"%"
                textSize=11f;setTextColor(white)
            },LinearLayout.LayoutParams(0,dp(34),1f))
            row.addView(action(mapping.trigger.uppercase(),false){chooseTrigger(mapping)})
            row.addView(action("×",false){mappings.remove(mapping);KeymapRepository.save(this@KeymapActivity,mappings);refreshList();renderSavedMarkers()})
            list.addView(row)
        }
        if(mappings.isEmpty()) list.addView(TextView(this).apply{text="No keys mapped yet";textSize=11f;setTextColor(muted);setPadding(dp(4),dp(5),0,dp(5))})
    }

    private fun chooseTrigger(mapping:TapKeyMapping) {
        val labels=arrayOf("Tap","Press","Up Trigger","Down / Up","Long Press","Crazy Tap")
        val modes=arrayOf("tap","press","up","down_up","long_press","crazy_tap")
        AlertDialog.Builder(this).setTitle("Trigger type").setItems(labels){_,which->
            if(modes[which]=="crazy_tap") {
                val intervals=arrayOf("60 ms","80 ms","100 ms","150 ms","200 ms")
                val values=intArrayOf(60,80,100,150,200)
                AlertDialog.Builder(this).setTitle("Crazy Tap interval").setItems(intervals){_,i->updateMapping(mapping.copy(trigger=modes[which],intervalMs=values[i]))}.show()
            } else updateMapping(mapping.copy(trigger=modes[which]))
        }.show()
    }
    private fun updateMapping(updated:TapKeyMapping) {
        val index=mappings.indexOfFirst{it.keyCode==updated.keyCode}
        if(index>=0){mappings[index]=updated;KeymapRepository.save(this,mappings);refreshList()}
    }

    private fun action(text:String,primary:Boolean,click:()->Unit)=Button(this).apply{
        this.text=text;isAllCaps=false;textSize=11f;setTextColor(white)
        background=GradientDrawable().apply{cornerRadius=dp(8).toFloat();setColor(if(primary)red else 0xFF34373E.toInt())}
        setOnClickListener{click()}
    }
    private fun panelBackground()=GradientDrawable().apply{cornerRadius=dp(12).toFloat();setColor(0xEE17191E.toInt());setStroke(dp(1),0xFF5B5E66.toInt())}
    private fun markerBackground(color:Int)=GradientDrawable().apply{shape=GradientDrawable.OVAL;setColor(color);setStroke(dp(2),white)}
    private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
}
