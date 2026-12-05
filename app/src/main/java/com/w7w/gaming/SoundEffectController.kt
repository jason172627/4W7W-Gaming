package com.w7w.gaming

import android.content.Context
import android.media.audiofx.Equalizer

object SoundEffectController {
    private const val PREFS="4w7w_settings"
    private const val ENABLED="eq_enabled"
    private const val GAINS="eq_gains"
    private var equalizer:Equalizer?=null

    @Synchronized fun isEnabled(context:Context)=context.getSharedPreferences(PREFS,Context.MODE_PRIVATE).getBoolean(ENABLED,false)
    @Synchronized fun setEnabled(context:Context,enabled:Boolean):Boolean {
        val prefs=context.getSharedPreferences(PREFS,Context.MODE_PRIVATE)
        if(!enabled) {
            prefs.edit().putBoolean(ENABLED,false).apply()
            try { equalizer?.enabled=false; equalizer?.release() } catch (_:Exception) {}
            equalizer=null
            return true
        }
        return try {
            val eq=equalizer ?: Equalizer(0,0).also { equalizer=it }
            eq.enabled=true
            prefs.edit().putBoolean(ENABLED,true).apply()
            applySavedGains(context,eq)
            true
        } catch (_:Throwable) {
            equalizer=null
            prefs.edit().putBoolean(ENABLED,false).apply()
            false
        }
    }

    @Synchronized fun bandCount(context:Context):Int = try {
        val eq=equalizer ?: Equalizer(0,0).also { equalizer=it }
        eq.numberOfBands.toInt()
    } catch (_:Throwable) { 0 }

    @Synchronized fun range(context:Context):IntArray = try {
        val eq=equalizer ?: Equalizer(0,0).also { equalizer=it }
        val r=eq.bandLevelRange
        intArrayOf(r[0].toInt(),r[1].toInt())
    } catch (_:Throwable) { intArrayOf(-1500,1500) }

    @Synchronized fun centerFrequency(context:Context,band:Int):Int = try {
        val eq=equalizer ?: Equalizer(0,0).also { equalizer=it }
        eq.getCenterFreq(band.toShort())/1000
    } catch (_:Throwable) { 0 }

    @Synchronized fun gains(context:Context):IntArray {
        val count=bandCount(context)
        val saved=context.getSharedPreferences(PREFS,Context.MODE_PRIVATE).getString(GAINS,"") ?: ""
        val values=saved.split(",").mapNotNull { it.toIntOrNull() }
        return IntArray(count) { index -> values.getOrNull(index) ?: 0 }
    }

    @Synchronized fun setBandGain(context:Context,band:Int,gain:Int):Boolean {
        return try {
            val eq=equalizer ?: Equalizer(0,0).also { equalizer=it }
            val r=eq.bandLevelRange
            val value=gain.coerceIn(r[0].toInt(),r[1].toInt())
            eq.setBandLevel(band.toShort(),value.toShort())
            val values=gains(context)
            if(band in values.indices) values[band]=value
            saveGains(context,values)
            true
        } catch (_:Throwable) { false }
    }

    @Synchronized fun setPreset(context:Context,preset:Int):Boolean {
        val count=bandCount(context)
        if(count==0) return false
        val values=IntArray(count) { index ->
            val hz=centerFrequency(context,index)
            when(preset) {
                1 -> when { hz<150 -> 800; hz<500 -> 450; hz>8000 -> 150; else -> 0 }
                2 -> when { hz<180 -> -250; hz in 250..4000 -> 550; hz>6000 -> 350; else -> 0 }
                else -> 0
            }
        }
        val r=range(context)
        for(i in values.indices) {
            values[i]=values[i].coerceIn(r[0],r[1])
            if(!setBandGain(context,i,values[i])) return false
        }
        return true
    }

    private fun applySavedGains(context:Context,eq:Equalizer) {
        val values=gains(context)
        val r=eq.bandLevelRange
        for(i in values.indices) {
            val v=values[i].coerceIn(r[0].toInt(),r[1].toInt())
            try { eq.setBandLevel(i.toShort(),v.toShort()) } catch (_:Exception) {}
        }
    }
    private fun saveGains(context:Context,values:IntArray) {
        context.getSharedPreferences(PREFS,Context.MODE_PRIVATE).edit().putString(GAINS,values.joinToString(",")).apply()
    }
}
