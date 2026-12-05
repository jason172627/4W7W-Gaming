package com.w7w.gaming

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class TouchTrigger { PRESS, TAP, CRAZY_TAP, TWICE_TAP, RELEASE_TAP;
    companion object { fun from(value:String?)=values().firstOrNull{it.name.equals(value,true)} ?: TAP }
}

data class TouchComponent(
    val id:String=UUID.randomUUID().toString(),
    val targetX:Float=.5f,
    val targetY:Float=.5f,
    val triggerX:Float=.5f,
    val triggerY:Float=.5f,
    val triggerRadius:Float=.075f,
    val trigger:TouchTrigger=TouchTrigger.TAP,
    val tapDurationMs:Int=150,
    val tapIntervalMs:Int=150,
    val macroId:String?=null
)

data class KeymapProfile(val id:String,val name:String)

object KeymapRepository {
    private const val PREFS="4w7w_settings"
    private const val KEY="touch_components"
    private const val PROFILES="keymap_profiles"
    private const val ACTIVE="active_keymap_profile"
    private fun profileKey(id:String)="keymap_profile_"+id

    private fun ensureProfiles(context:Context){
        val prefs=context.getSharedPreferences(PREFS,Context.MODE_PRIVATE)
        if(prefs.getString(PROFILES,null)==null){
            val legacy=prefs.getString(KEY,"[]") ?: "[]"
            val first=JSONArray().put(JSONObject().put("id","default").put("name","Default"))
            prefs.edit().putString(profileKey("default"),legacy).putString(PROFILES,first.toString()).putString(ACTIVE,"default").apply()
        }
    }

    fun profiles(context:Context):List<KeymapProfile>{
        ensureProfiles(context)
        val prefs=context.getSharedPreferences(PREFS,Context.MODE_PRIVATE)
        return try{
            val a=JSONArray(prefs.getString(PROFILES,"[]") ?: "[]")
            val parsed=(0 until a.length()).mapNotNull{i->a.optJSONObject(i)?.let{o->KeymapProfile(o.optString("id"),o.optString("name","Keymap"))}}
            if(parsed.isNotEmpty())parsed else {
                val fallback=JSONArray().put(JSONObject().put("id","default").put("name","Default"))
                prefs.edit().putString(PROFILES,fallback.toString()).putString(ACTIVE,"default").putString(profileKey("default"),"[]").apply()
                listOf(KeymapProfile("default","Default"))
            }
        }catch(_:Throwable){listOf(KeymapProfile("default","Default"))}
    }

    fun activeProfile(context:Context):KeymapProfile{
        val all=profiles(context)
        val id=context.getSharedPreferences(PREFS,Context.MODE_PRIVATE).getString(ACTIVE,"default")
        return all.firstOrNull{it.id==id} ?: all.firstOrNull() ?: KeymapProfile("default","Default")
    }

    fun selectProfile(context:Context,id:String):Boolean{
        if(profiles(context).none{it.id==id})return false
        context.getSharedPreferences(PREFS,Context.MODE_PRIVATE).edit().putString(ACTIVE,id).apply()
        return true
    }

    fun createProfile(context:Context,name:String):KeymapProfile{
        ensureProfiles(context)
        val prefs=context.getSharedPreferences(PREFS,Context.MODE_PRIVATE)
        val current=profiles(context).toMutableList()
        val profile=KeymapProfile(java.util.UUID.randomUUID().toString(),name.trim().ifBlank{"New Keymap"})
        current.add(profile)
        val a=JSONArray();current.forEach{a.put(JSONObject().put("id",it.id).put("name",it.name))}
        prefs.edit().putString(PROFILES,a.toString()).putString(profileKey(profile.id),"[]").putString(ACTIVE,profile.id).apply()
        return profile
    }

    fun renameProfile(context:Context,id:String,name:String){
        val prefs=context.getSharedPreferences(PREFS,Context.MODE_PRIVATE)
        val current=profiles(context).map{if(it.id==id)it.copy(name=name.trim().ifBlank{it.name}) else it}
        val a=JSONArray();current.forEach{a.put(JSONObject().put("id",it.id).put("name",it.name))}
        prefs.edit().putString(PROFILES,a.toString()).apply()
    }

    fun deleteProfile(context:Context,id:String){
        val prefs=context.getSharedPreferences(PREFS,Context.MODE_PRIVATE)
        val current=profiles(context).filterNot{it.id==id}
        prefs.edit().remove(profileKey(id)).apply()
        val remaining=if(current.isEmpty())listOf(KeymapProfile("default","Default")) else current
        val a=JSONArray();remaining.forEach{a.put(JSONObject().put("id",it.id).put("name",it.name))}
        val active=prefs.getString(ACTIVE,"default")
        val next=if(remaining.any{it.id==active})active else remaining.first().id
        if(remaining.size==1 && remaining[0].id=="default" && !prefs.contains(profileKey("default")))prefs.edit().putString(profileKey("default"),"[]").apply()
        prefs.edit().putString(PROFILES,a.toString()).putString(ACTIVE,next).apply()
    }

    fun all(context:Context):List<TouchComponent> {
        ensureProfiles(context)
        val prefs=context.getSharedPreferences(PREFS,Context.MODE_PRIVATE)
        val raw=prefs.getString(profileKey(activeProfile(context).id),"[]") ?: "[]"
        return try {
            val a=JSONArray(raw)
            (0 until a.length()).mapNotNull { i ->
                val o=a.optJSONObject(i) ?: return@mapNotNull null
                TouchComponent(
                    id=o.optString("id",UUID.randomUUID().toString()),
                    targetX=o.optDouble("tx",.5).toFloat().coerceIn(0f,1f),
                    targetY=o.optDouble("ty",.5).toFloat().coerceIn(0f,1f),
                    triggerX=o.optDouble("gx",.5).toFloat().coerceIn(0f,1f),
                    triggerY=o.optDouble("gy",.5).toFloat().coerceIn(0f,1f),
                    triggerRadius=o.optDouble("r",.075).toFloat().coerceIn(.025f,.25f),
                    trigger=TouchTrigger.from(o.optString("type","TAP")),
                    tapDurationMs=o.optInt("duration",150).coerceIn(1,2000),
                    tapIntervalMs=o.optInt("interval",150).coerceIn(1,2000),
                    macroId=o.optString("macroId","").ifBlank{null}
                )
            }
        } catch (_:Throwable) { emptyList() }
    }
    fun save(context:Context,items:List<TouchComponent>) {
        val a=JSONArray()
        items.forEach { c -> a.put(JSONObject()
            .put("id",c.id).put("tx",c.targetX.toDouble()).put("ty",c.targetY.toDouble())
            .put("gx",c.triggerX.toDouble()).put("gy",c.triggerY.toDouble()).put("r",c.triggerRadius.toDouble())
            .put("type",c.trigger.name).put("duration",c.tapDurationMs).put("interval",c.tapIntervalMs).put("macroId",c.macroId ?: "")) }
        ensureProfiles(context)
        context.getSharedPreferences(PREFS,Context.MODE_PRIVATE).edit().putString(profileKey(activeProfile(context).id),a.toString()).apply()
    }
    fun exportJson(context:Context):String {
        ensureProfiles(context)
        return context.getSharedPreferences(PREFS,Context.MODE_PRIVATE).getString(profileKey(activeProfile(context).id),"[]") ?: "[]"
    }
    fun importJson(context:Context,raw:String):Boolean {
        return try {
            val a=JSONArray(raw)
            val parsed=(0 until a.length()).mapNotNull { i ->
                val o=a.optJSONObject(i) ?: return@mapNotNull null
                TouchComponent(
                    id=o.optString("id",UUID.randomUUID().toString()),
                    targetX=o.optDouble("tx",.5).toFloat().coerceIn(0f,1f),
                    targetY=o.optDouble("ty",.5).toFloat().coerceIn(0f,1f),
                    triggerX=o.optDouble("gx",.5).toFloat().coerceIn(0f,1f),
                    triggerY=o.optDouble("gy",.5).toFloat().coerceIn(0f,1f),
                    triggerRadius=o.optDouble("r",.075).toFloat().coerceIn(.025f,.25f),
                    trigger=TouchTrigger.from(o.optString("type","TAP")),
                    tapDurationMs=o.optInt("duration",150).coerceIn(1,2000),
                    tapIntervalMs=o.optInt("interval",150).coerceIn(1,2000),
                    macroId=o.optString("macroId","").ifBlank{null}
                )
            }
            save(context,parsed);true
        }catch(_:Throwable){false}
    }

}
