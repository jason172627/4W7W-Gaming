package com.w7w.gaming

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.os.IBinder
import android.os.RemoteException
import rikka.shizuku.Shizuku

object ShizukuInputBridge {
    @Volatile private var remote: IInputBridge? = null
    @Volatile private var binding = false
    private var connection: ServiceConnection? = null
    private var args: Shizuku.UserServiceArgs? = null

    @Synchronized
    fun bind(context: Context, onReady: (Boolean) -> Unit) {
        if (remote != null) { onReady(true); return }
        if (binding || !Shizuku.pingBinder() || !Shizuku.checkSelfPermission().let { it == android.content.pm.PackageManager.PERMISSION_GRANTED }) {
            onReady(false)
            return
        }
        val app = context.applicationContext
        val serviceArgs = Shizuku.UserServiceArgs(ComponentName(app, InputUserService::class.java))
            .daemon(false)
            .processNameSuffix("input")
            .tag("4w7w.input")
            .version(2)
        val conn = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                remote = IInputBridge.Stub.asInterface(service)
                binding = false
                onReady(remote != null)
            }
            override fun onServiceDisconnected(name: ComponentName?) {
                remote = null
                binding = false
            }
        }
        args = serviceArgs
        connection = conn
        binding = true
        try {
            Shizuku.bindUserService(serviceArgs, conn)
        } catch (_: Throwable) {
            binding = false
            remote = null
            onReady(false)
        }
    }

    fun injectTap(x: Float, y: Float): Boolean {
        return try { remote?.injectTap(x, y) == true } catch (_: RemoteException) { false } catch (_: Throwable) { false }
    }

    fun injectDown(keyCode:Int,x:Float,y:Float,downTime:Long):Boolean = try { remote?.injectDown(keyCode,x,y,downTime)==true } catch(_:Throwable){false}
    fun injectUp(keyCode:Int,x:Float,y:Float,downTime:Long):Boolean = try { remote?.injectUp(keyCode,x,y,downTime)==true } catch(_:Throwable){false}
    fun injectMove(keyCode:Int,x:Float,y:Float):Boolean = try { remote?.injectMove(keyCode,x,y)==true } catch(_:Throwable){false}

    @Synchronized
    fun unbind(context: Context) {
        val a = args ?: return
        val c = connection ?: return
        try { Shizuku.unbindUserService(a, c, true) } catch (_: Throwable) { }
        remote = null
        binding = false
        args = null
        connection = null
    }

    fun isReady(): Boolean = remote != null
}