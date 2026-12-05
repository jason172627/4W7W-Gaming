package com.w7w.gaming

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class MacroEventType { DOWN, MOVE, UP }

data class MacroEvent(
    val timeMs:Long,
    val type:MacroEventType,
    val pointer:Int,
    val x:Float,
    val y:Float
)

data class GameMacro(
    val id:String=UUID.randomUUID().toString(),
    val name:String,
    val events:List<MacroEvent>,
    val triggerMode:String="Key down",
    val loop:Boolean=false
) {
    val durationMs:Long get()=events.maxOfOrNull{it.timeMs} ?: 0L
}

object MacroRepository {
    private const val PREFS="4w7w_macros"
    private const val KEY="library"

    fun all(context:Context):List<GameMacro> = try {
        val root=JSONArray(context.getSharedPreferences(PREFS,0).getString(KEY,"[]") ?: "[]")
        (0 until root.length()).mapNotNull { i -> parse(root.optJSONObject(i)) }
    } catch (_:Throwable) { emptyList() }

    fun get(context:Context,id:String)=all(context).firstOrNull{it.id==id}

    fun save(context:Context,macro:GameMacro) {
        val list=all(context).toMutableList()
        val index=list.indexOfFirst{it.id==macro.id}
        if(index>=0)list[index]=macro else list.add(macro)
        write(context,list)
    }

    fun delete(context:Context,id:String)=write(context,all(context).filterNot{it.id==id})

    fun rename(context:Context,id:String,name:String) {
        val m=get(context,id) ?: return
        save(context,m.copy(name=name.trim().ifBlank{m.name}))
    }

    fun export(context:Context,id:String):String {
        val m=get(context,id) ?: return "{}"
        return encode(m).toString()
    }

    fun import(context:Context,raw:String):Boolean = try {
        val m=parse(JSONObject(raw)) ?: return false
        save(context,m.copy(id=UUID.randomUUID().toString()))
        true
    } catch (_:Throwable) { false }

    fun appendRecording(context:Context,name:String,events:List<MacroEvent>):GameMacro {
        val macro=GameMacro(name=name,events=events)
        save(context,macro)
        return macro
    }

    private fun write(context:Context,list:List<GameMacro>) {
        val a=JSONArray()
        list.forEach{a.put(encode(it))}
        context.getSharedPreferences(PREFS,0).edit().putString(KEY,a.toString()).apply()
    }

    private fun encode(m:GameMacro)=JSONObject().apply {
        put("id",m.id);put("name",m.name);put("triggerMode",m.triggerMode);put("loop",m.loop)
        val a=JSONArray()
        m.events.forEach{e->a.put(JSONObject().put("t",e.timeMs).put("a",e.type.name).put("p",e.pointer).put("x",e.x.toDouble()).put("y",e.y.toDouble()))}
        put("events",a)
    }

    private fun parse(o:JSONObject?):GameMacro? {
        o ?: return null
        val a=o.optJSONArray("events") ?: JSONArray()
        val events=(0 until a.length()).mapNotNull{i->
            val e=a.optJSONObject(i) ?: return@mapNotNull null
            val type=runCatching{MacroEventType.valueOf(e.optString("a"))}.getOrNull() ?: return@mapNotNull null
            MacroEvent(e.optLong("t").coerceAtLeast(0),type,e.optInt("p"),e.optDouble("x").toFloat().coerceIn(0f,1f),e.optDouble("y").toFloat().coerceIn(0f,1f))
        }.sortedBy{it.timeMs}
        return GameMacro(o.optString("id",UUID.randomUUID().toString()),o.optString("name","Macro"),events,o.optString("triggerMode","Key down"),o.optBoolean("loop",false))
    }
}