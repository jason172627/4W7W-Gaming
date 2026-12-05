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

object KeymapRepository {
    private const val PREFS="4w7w_settings"
    private const val KEY="touch_components"
    fun all(context:Context):List<TouchComponent> {
        val raw=context.getSharedPreferences(PREFS,Context.MODE_PRIVATE).getString(KEY,"[]") ?: "[]"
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
        context.getSharedPreferences(PREFS,Context.MODE_PRIVATE).edit().putString(KEY,a.toString()).apply()
    }
    fun exportJson(context:Context):String =
        context.getSharedPreferences(PREFS,Context.MODE_PRIVATE).getString(KEY,"[]") ?: "[]"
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
