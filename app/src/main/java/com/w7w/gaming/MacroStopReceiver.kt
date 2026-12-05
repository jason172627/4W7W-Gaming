package com.w7w.gaming

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

class MacroStopReceiver:BroadcastReceiver(){
    override fun onReceive(context:Context,intent:Intent?){
        val stop=Intent(context,MacroEngineService::class.java).setAction(MacroEngineService.ACTION_STOP_RECORD)
        try{if(Build.VERSION.SDK_INT>=26)context.startForegroundService(stop) else context.startService(stop)}catch(_:Throwable){}
    }
}