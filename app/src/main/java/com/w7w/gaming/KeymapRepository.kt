package com.w7w.gaming

import android.content.Context
import android.view.KeyEvent
import org.json.JSONArray
import org.json.JSONObject

data class TapKeyMapping(val keyCode:Int,val x:Float,val y:Float,val trigger:String="tap",val intervalMs:Int=100)

object KeymapRepository {
    private const val PREFS="4w7w_settings"
    private const val KEY="tap_key_mappings"
    fun all(context:Context):List<TapKeyMapping> {
        val raw=context.getSharedPreferences(PREFS,Context.MODE_PRIVATE).getString(KEY,"[]") ?: "[]"
        return try {
            val array=JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val item=array.optJSONObject(index) ?: return@mapNotNull null
                val code=item.optInt("key",-1)
                val x=item.optDouble("x",-1.0).toFloat()
                val y=item.optDouble("y",-1.0).toFloat()
                if(code<0 || x !in 0f..1f || y !in 0f..1f) null else TapKeyMapping(code,x,y,item.optString("trigger","tap"),item.optInt("interval",100).coerceIn(40,1000))
            }
        } catch (_:Exception) { emptyList() }
    }
    fun save(context:Context,mappings:List<TapKeyMapping>) {
        val array=JSONArray()
        mappings.forEach { m -> array.put(JSONObject().put("key",m.keyCode).put("x",m.x.toDouble()).put("y",m.y.toDouble()).put("trigger",m.trigger).put("interval",m.intervalMs)) }
        context.getSharedPreferences(PREFS,Context.MODE_PRIVATE).edit().putString(KEY,array.toString()).apply()
    }
    fun keyName(code:Int):String = KeyEvent.keyCodeToString(code).removePrefix("KEYCODE_")
}
