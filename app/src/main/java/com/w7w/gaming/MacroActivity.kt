package com.w7w.gaming

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MacroActivity:Activity(){
    private val orange=0xffff7518.toInt()
    private lateinit var list:LinearLayout
    private var selectedId:String?=null
    private var loopBox:CheckBox?=null
    private lateinit var modeButton:TextView

    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState)
        window.statusBarColor=Color.BLACK
        window.navigationBarColor=Color.BLACK
        val root=LinearLayout(this).apply{orientation=1;setBackgroundColor(Color.BLACK);setPadding(dp(14),dp(12),dp(14),dp(12))}
        root.addView(TextView(this).apply{text="Macro";textSize=22f;setTextColor(Color.WHITE);gravity=Gravity.CENTER;setPadding(0,0,0,dp(12))})
        root.addView(TextView(this).apply{
            text="Record real touch gestures, save them, then replay or loop a selected macro."
            textSize=12f;setTextColor(0xffbdbdbd.toInt());gravity=Gravity.CENTER
        })
        val actions=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER}
        actions.addView(actionButton("＋ Record"){startRecording()},LinearLayout.LayoutParams(0,dp(48),1f).apply{rightMargin=dp(5)})
        actions.addView(actionButton("Stop recording"){stopRecording()},LinearLayout.LayoutParams(0,dp(48),1f).apply{leftMargin=dp(3);rightMargin=dp(3)})
        actions.addView(actionButton("Stop playback"){stopPlayback()},LinearLayout.LayoutParams(0,dp(48),1f).apply{leftMargin=dp(3)})
        root.addView(actions,LinearLayout.LayoutParams(-1,-2).apply{topMargin=dp(14)})
        loopBox=CheckBox(this).apply{text="Loop while playing";setTextColor(Color.WHITE);buttonTintList=android.content.res.ColorStateList.valueOf(orange)}
        root.addView(loopBox)
        modeButton=TextView(this).apply{
            text="Trigger mode: Key down";textSize=13f;setTextColor(Color.WHITE);gravity=Gravity.CENTER
            setPadding(dp(8),dp(10),dp(8),dp(10))
            setOnClickListener{chooseTriggerMode()}
        }
        root.addView(modeButton)
        val tools=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER}
        tools.addView(actionButton("Bind to trigger"){bindSelected()},LinearLayout.LayoutParams(0,dp(42),1f).apply{rightMargin=dp(3)})
        tools.addView(actionButton("Share"){shareSelected()},LinearLayout.LayoutParams(0,dp(42),1f).apply{leftMargin=dp(3);rightMargin=dp(3)})
        tools.addView(actionButton("Import"){importMacro()},LinearLayout.LayoutParams(0,dp(42),1f).apply{leftMargin=dp(3)})
        root.addView(tools)
        root.addView(TextView(this).apply{text="Macro library";textSize=16f;setTextColor(Color.WHITE);setPadding(0,dp(10),0,dp(8))})
        val scroll=ScrollView(this)
        list=LinearLayout(this).apply{orientation=1}
        scroll.addView(list)
        root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        val bottom=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER}
        bottom.addView(actionButton("Play"){playSelected()},LinearLayout.LayoutParams(0,dp(46),1f).apply{rightMargin=dp(4)})
        bottom.addView(actionButton("Edit Macro"){editSelected()},LinearLayout.LayoutParams(0,dp(46),1f).apply{leftMargin=dp(4);rightMargin=dp(4)})
        bottom.addView(actionButton("Delete"){deleteSelected()},LinearLayout.LayoutParams(0,dp(46),1f).apply{leftMargin=dp(4)})
        root.addView(bottom,LinearLayout.LayoutParams(-1,-2).apply{topMargin=dp(10)})
        setContentView(root)
        refresh()
    }

    override fun onResume(){super.onResume();refresh()}
    override fun onWindowFocusChanged(hasFocus:Boolean){super.onWindowFocusChanged(hasFocus);if(hasFocus && ::list.isInitialized)refresh()}

    private fun refresh(){
        list.removeAllViews()
        val macros=MacroRepository.all(this)
        if(macros.isEmpty()){
            list.addView(TextView(this).apply{text="No macros yet. Tap Record to capture a gesture sequence.";textSize=13f;setTextColor(0xffaaaaaa.toInt());gravity=Gravity.CENTER;setPadding(dp(12),dp(28),dp(12),dp(28))})
            selectedId=null
            return
        }
        if(macros.none{it.id==selectedId})selectedId=macros.first().id
        val selectedMacro=macros.firstOrNull{it.id==selectedId}
        modeButton.text="Trigger mode: "+(selectedMacro?.triggerMode ?: "Key down")
        loopBox?.isChecked=selectedMacro?.loop==true
        macros.forEach{macro->
            val selected=macro.id==selectedId
            val card=LinearLayout(this).apply{
                orientation=1;setPadding(dp(12),dp(10),dp(12),dp(10))
                background=GradientDrawable().apply{cornerRadius=dp(8).toFloat();setColor(if(selected)0xff382113.toInt() else 0xff191919.toInt());setStroke(dp(1),if(selected)orange else 0xff454545.toInt())}
                setOnClickListener{selectedId=macro.id;refresh()}
            }
            card.addView(TextView(this).apply{text=macro.name;textSize=15f;setTextColor(Color.WHITE)})
            card.addView(TextView(this).apply{text=macro.events.size.toString()+" actions  •  "+macro.durationMs+" ms";textSize=11f;setTextColor(0xffbdbdbd.toInt());setPadding(0,dp(4),0,0)})
            list.addView(card,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(7)})
        }
    }

    private fun startRecording(){
        val edit=EditText(this).apply{hint="Macro name";setText("Macro "+(MacroRepository.all(this@MacroActivity).size+1))}
        AlertDialog.Builder(this).setTitle("New macro").setView(edit)
            .setNegativeButton("Cancel",null).setPositiveButton("Record"){_,_->
                val i=Intent(this,MacroEngineService::class.java).setAction(MacroEngineService.ACTION_RECORD).putExtra(MacroEngineService.EXTRA_NAME,edit.text.toString())
                try{if(android.os.Build.VERSION.SDK_INT>=26)startForegroundService(i) else startService(i)
                    Toast.makeText(this,"Recording starts over the game. Stop it from the 4W7W notification.",Toast.LENGTH_LONG).show()
                }catch(_:Throwable){Toast.makeText(this,"Could not start macro recorder",Toast.LENGTH_LONG).show()}
            }.show()
    }

    private fun stopRecording(){
        val i=Intent(this,MacroEngineService::class.java).setAction(MacroEngineService.ACTION_STOP_RECORD)
        try{startService(i)}catch(_:Throwable){}
        Toast.makeText(this,"Stopping and saving recording…",Toast.LENGTH_SHORT).show()
        window.decorView.postDelayed({refresh()},500)
    }

    private fun stopPlayback(){
        try{startService(Intent(this,MacroEngineService::class.java).setAction(MacroEngineService.ACTION_STOP_PLAYBACK))}catch(_:Throwable){}
        toast("Macro playback stopped")
    }

    private fun playSelected(){
        val id=selectedId ?: return toast("Select a macro first")
        val macro=MacroRepository.get(this,id) ?: return toast("Macro not found")
        val updated=macro.copy(loop=loopBox?.isChecked==true)
        MacroRepository.save(this,updated)
        val i=Intent(this,MacroEngineService::class.java).setAction(MacroEngineService.ACTION_PLAY).putExtra(MacroEngineService.EXTRA_ID,id).putExtra(MacroEngineService.EXTRA_LOOP,updated.loop)
        try{if(android.os.Build.VERSION.SDK_INT>=26)startForegroundService(i) else startService(i);toast(if(updated.loop)"Macro loop started" else "Macro playback started")}
        catch(_:Throwable){toast("Could not start macro playback")}
    }


    private fun editSelected(){
        val id=selectedId ?: return toast("Select a macro first")
        val original=MacroRepository.get(this,id) ?: return
        val name=EditText(this).apply{setText(original.name);setSelection(text.length);hint="Macro name"}
        val working=original.events.toMutableList()
        val content=LinearLayout(this).apply{orientation=1;setPadding(dp(12),dp(8),dp(12),dp(8))}
        content.addView(name)
        val timeline=LinearLayout(this).apply{orientation=1}
        val scroll=ScrollView(this).apply{addView(timeline)}
        content.addView(scroll,LinearLayout.LayoutParams(-1,dp(260)))
        fun render(){
            timeline.removeAllViews()
            working.forEachIndexed{index,event->
                val row=TextView(this).apply{
                    text=index.toString()+" • "+event.type.name+" • "+event.timeMs+" ms • P"+event.pointer+" • "+(event.x*100).toInt()+","+(event.y*100).toInt()+"%"
                    textSize=11f;setTextColor(Color.WHITE);setPadding(dp(8),dp(8),dp(8),dp(8))
                    setBackgroundColor(if(index%2==0)0xff292929.toInt() else 0xff1c1c1c.toInt())
                    setOnClickListener{
                        val fields=LinearLayout(this@MacroActivity).apply{orientation=1;setPadding(dp(16),dp(6),dp(16),0)}
                        val time=EditText(this@MacroActivity).apply{hint="Time (ms)";inputType=android.text.InputType.TYPE_CLASS_NUMBER;setText(event.timeMs.toString())}
                        val x=EditText(this@MacroActivity).apply{hint="X position (%)";inputType=android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL;setText((event.x*100).toInt().toString())}
                        val y=EditText(this@MacroActivity).apply{hint="Y position (%)";inputType=android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL;setText((event.y*100).toInt().toString())}
                        fields.addView(time);fields.addView(x);fields.addView(y)
                        AlertDialog.Builder(this@MacroActivity).setTitle("Edit macro event").setView(fields)
                            .setNegativeButton("Cancel",null).setNeutralButton("Delete"){_,_->working.removeAt(index);render()}
                            .setPositiveButton("Save"){_,_->
                                working[index]=event.copy(
                                    timeMs=(time.text.toString().toLongOrNull() ?: event.timeMs).coerceAtLeast(0),
                                    x=((x.text.toString().toFloatOrNull() ?: event.x*100f)/100f).coerceIn(0f,1f),
                                    y=((y.text.toString().toFloatOrNull() ?: event.y*100f)/100f).coerceIn(0f,1f)
                                )
                                working.sortBy{it.timeMs};render()
                            }.show()
                    }
                }
                timeline.addView(row,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(2)})
            }
        }
        render()
        val add=LinearLayout(this).apply{orientation=0}
        add.addView(actionButton("Add Tap"){addOperation(working,"tap");render()},LinearLayout.LayoutParams(0,dp(42),1f).apply{rightMargin=dp(3)})
        add.addView(actionButton("Add Swipe"){addOperation(working,"swipe");render()},LinearLayout.LayoutParams(0,dp(42),1f).apply{leftMargin=dp(3)})
        add.addView(actionButton("Crazy Tap"){addOperation(working,"crazy");render()},LinearLayout.LayoutParams(0,dp(42),1f).apply{leftMargin=dp(3)})
        content.addView(add)
        val multi=LinearLayout(this).apply{orientation=0}
        multi.addView(actionButton("Finger Add"){addOperation(working,"finger");render()},LinearLayout.LayoutParams(0,dp(42),1f).apply{rightMargin=dp(3)})
        multi.addView(actionButton("Multi-move"){addOperation(working,"multi");render()},LinearLayout.LayoutParams(0,dp(42),1f).apply{leftMargin=dp(3)})
        content.addView(multi)
        AlertDialog.Builder(this).setTitle("Macro timeline").setView(content)
            .setNegativeButton("Cancel",null).setPositiveButton("Save"){_,_->
                MacroRepository.save(this,original.copy(name=name.text.toString().trim().ifBlank{original.name},events=working.sortedBy{it.timeMs}))
                refresh()
            }.show()
    }

    private fun addOperation(events:MutableList<MacroEvent>,kind:String){
        val x=.5f;val y=.5f
        val start=(events.maxOfOrNull{it.timeMs} ?: 0L)+100L
        when(kind){
            "tap"->{events.add(MacroEvent(start,MacroEventType.DOWN,0,x,y));events.add(MacroEvent(start+60,MacroEventType.UP,0,x,y))}
            "swipe"->{events.add(MacroEvent(start,MacroEventType.DOWN,0,.35f,.5f));events.add(MacroEvent(start+180,MacroEventType.MOVE,0,.65f,.5f));events.add(MacroEvent(start+220,MacroEventType.UP,0,.65f,.5f))}
            "finger"->{
                events.add(MacroEvent(start,MacroEventType.DOWN,0,.42f,.5f))
                events.add(MacroEvent(start+100,MacroEventType.DOWN,1,.58f,.5f))
                events.add(MacroEvent(start+240,MacroEventType.UP,1,.58f,.5f))
                events.add(MacroEvent(start+280,MacroEventType.UP,0,.42f,.5f))
            }
            "multi"->{
                events.add(MacroEvent(start,MacroEventType.DOWN,0,.30f,.5f))
                events.add(MacroEvent(start+30,MacroEventType.DOWN,1,.70f,.5f))
                events.add(MacroEvent(start+150,MacroEventType.MOVE,0,.40f,.40f))
                events.add(MacroEvent(start+150,MacroEventType.MOVE,1,.60f,.60f))
                events.add(MacroEvent(start+220,MacroEventType.UP,1,.60f,.60f))
                events.add(MacroEvent(start+250,MacroEventType.UP,0,.40f,.40f))
            }
            else->{for(n in 0..4){val t=start+n*140L;events.add(MacroEvent(t,MacroEventType.DOWN,0,x,y));events.add(MacroEvent(t+45,MacroEventType.UP,0,x,y))}}
        }
    }

    private fun renameSelected(){
        val id=selectedId ?: return toast("Select a macro first")
        val macro=MacroRepository.get(this,id) ?: return
        val edit=EditText(this).apply{setText(macro.name);setSelection(text.length)}
        AlertDialog.Builder(this).setTitle("Rename macro").setView(edit)
            .setNegativeButton("Cancel",null).setPositiveButton("Save"){_,_->MacroRepository.rename(this,id,edit.text.toString());refresh()}.show()
    }

    private fun deleteSelected(){
        val id=selectedId ?: return toast("Select a macro first")
        AlertDialog.Builder(this).setTitle("Delete macro?").setMessage("This removes the selected macro from this device.")
            .setNegativeButton("Cancel",null).setPositiveButton("Delete"){_,_->MacroRepository.delete(this,id);selectedId=null;refresh()}.show()
    }


    private fun chooseTriggerMode(){
        val id=selectedId ?: return toast("Select a macro first")
        val macro=MacroRepository.get(this,id) ?: return
        val modes=arrayOf("Key down","Key up","Loop while held","Down/up")
        AlertDialog.Builder(this).setTitle("Macro trigger mode").setItems(modes){_,which->
            val mode=modes[which]
            MacroRepository.save(this,macro.copy(triggerMode=mode,loop=mode=="Loop while held"))
            loopBox?.isChecked=mode=="Loop while held"
            refresh()
        }.show()
    }

    private fun bindSelected(){
        val id=selectedId ?: return toast("Select a macro first")
        val components=KeymapRepository.all(this)
        if(components.isEmpty())return toast("Create a keymap trigger first")
        val labels=components.mapIndexed{i,c->"Trigger "+(i+1)+(if(c.macroId==id)" • bound" else "")}.toTypedArray()
        AlertDialog.Builder(this).setTitle("Bind macro to trigger").setItems(labels){_,index->
            val updated=components.toMutableList()
            updated[index]=updated[index].copy(macroId=id)
            KeymapRepository.save(this,updated)
            toast("Macro bound to Trigger "+(index+1))
        }.setNegativeButton("Cancel",null).show()
    }

    private fun shareSelected(){
        val id=selectedId ?: return toast("Select a macro first")
        val send=Intent(Intent.ACTION_SEND).apply{
            type="text/plain";putExtra(Intent.EXTRA_SUBJECT,"4W7W Macro");putExtra(Intent.EXTRA_TEXT,MacroRepository.export(this@MacroActivity,id))
        }
        startActivity(Intent.createChooser(send,"Share macro"))
    }

    private fun importMacro(){
        val edit=EditText(this).apply{hint="Paste a shared 4W7W macro JSON"}
        AlertDialog.Builder(this).setTitle("Import macro").setView(edit)
            .setNegativeButton("Cancel",null).setPositiveButton("Import"){_,_->
                if(MacroRepository.import(this,edit.text.toString())){refresh();toast("Macro imported")}
                else toast("Invalid macro data")
            }.show()
    }

    private fun actionButton(label:String,action:()->Unit)=Button(this).apply{
        text=label;isAllCaps=false;textSize=12f;setTextColor(Color.WHITE)
        background=GradientDrawable().apply{cornerRadius=dp(7).toFloat();setColor(orange)}
        setOnClickListener{action()}
    }
    private fun toast(s:String)=Toast.makeText(this,s,Toast.LENGTH_SHORT).show()
    private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
}