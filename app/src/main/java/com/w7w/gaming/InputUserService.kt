package com.w7w.gaming

import android.os.SystemClock
import android.view.InputDevice
import android.view.InputEvent
import android.view.MotionEvent
import java.util.LinkedHashMap

/**
 * Shizuku user service. Only synthesizes touch events required by mapped keys/macros.
 * It never runs shell commands or changes system/game performance settings.
 */
class InputUserService : IInputBridge.Stub() {
    private data class Pointer(val id:Int,var x:Float,var y:Float)
    private val lock=Any()
    private val active=LinkedHashMap<Int,Pointer>()
    private var gestureDownTime=0L

    private val manager:Any by lazy {
        val type=Class.forName("android.hardware.input.InputManager")
        type.getDeclaredMethod("getInstance").apply{isAccessible=true}.invoke(null)
    }
    private val injectMethod by lazy {
        Class.forName("android.hardware.input.InputManager")
            .getDeclaredMethod("injectInputEvent",InputEvent::class.java,Int::class.javaPrimitiveType!!)
            .apply{isAccessible=true}
    }

    override fun injectTap(x:Float,y:Float):Boolean=synchronized(lock) {
        if(!valid(x,y)) return@synchronized false
        val down=SystemClock.uptimeMillis()
        if(!injectDownLocked(TAP_POINTER,x,y,down,down)) return@synchronized false
        injectUpLocked(TAP_POINTER,x,y,down,SystemClock.uptimeMillis()+42L)
    }

    override fun injectDown(keyCode:Int,x:Float,y:Float,downTime:Long):Boolean=synchronized(lock) {
        if(!valid(x,y) || downTime<=0L) return@synchronized false
        injectDownLocked(keyCode,x,y,downTime,SystemClock.uptimeMillis())
    }

    override fun injectMove(keyCode:Int,x:Float,y:Float):Boolean=synchronized(lock) {
        if(!valid(x,y)) return@synchronized false
        val pointer=active[keyCode] ?: return@synchronized false
        pointer.x=x;pointer.y=y
        sendMotion(MotionEvent.ACTION_MOVE,active.values.toList(),gestureDownTime,SystemClock.uptimeMillis())
    }

    override fun injectUp(keyCode:Int,x:Float,y:Float,downTime:Long):Boolean=synchronized(lock) {
        if(!valid(x,y) || downTime<=0L) return@synchronized false
        val pointer=active[keyCode] ?: return@synchronized false
        pointer.x=x;pointer.y=y
        injectUpLocked(keyCode,x,y,downTime,SystemClock.uptimeMillis())
    }

    private fun injectDownLocked(key:Int,x:Float,y:Float,downTime:Long,eventTime:Long):Boolean {
        if(active.containsKey(key)) return false
        val id=(0..30).firstOrNull{candidate->active.values.none{it.id==candidate}} ?: return false
        if(active.isEmpty()) gestureDownTime=downTime
        val next=Pointer(id,x,y)
        val points=active.values.toMutableList().apply{add(next)}
        val action=if(points.size==1) MotionEvent.ACTION_DOWN else
            MotionEvent.ACTION_POINTER_DOWN or ((points.lastIndex) shl MotionEvent.ACTION_POINTER_INDEX_SHIFT)
        val ok=sendMotion(action,points,gestureDownTime,eventTime)
        if(ok) active[key]=next else if(active.isEmpty()) gestureDownTime=0L
        return ok
    }

    private fun injectUpLocked(key:Int,x:Float,y:Float,downTime:Long,eventTime:Long):Boolean {
        val points=active.values.toList()
        val index=active.keys.indexOf(key)
        if(index<0) return false
        val action=if(points.size==1) MotionEvent.ACTION_UP else
            MotionEvent.ACTION_POINTER_UP or (index shl MotionEvent.ACTION_POINTER_INDEX_SHIFT)
        val ok=sendMotion(action,points,gestureDownTime,eventTime)
        if(ok) {
            active.remove(key)
            if(active.isEmpty()) gestureDownTime=0L
        }
        return ok
    }

    private fun sendMotion(action:Int,points:List<Pointer>,downTime:Long,eventTime:Long):Boolean {
        val properties=Array(points.size){i ->
            MotionEvent.PointerProperties().apply{
                id=points[i].id
                toolType=MotionEvent.TOOL_TYPE_FINGER
            }
        }
        val coords=Array(points.size){i ->
            MotionEvent.PointerCoords().apply{
                x=points[i].x
                y=points[i].y
                pressure=1f
                size=1f
            }
        }
        val event=MotionEvent.obtain(
            downTime,eventTime,action,points.size,properties,coords,
            0,0,1f,1f,0,0,InputDevice.SOURCE_TOUCHSCREEN,0
        )
        return try { injectMethod.invoke(manager,event,INJECT_WAIT) as? Boolean ?: false }
        catch(_:Throwable){false}
        finally{event.recycle()}
    }

    private fun valid(x:Float,y:Float)=x.isFinite() && y.isFinite() && x>=0f && y>=0f

    override fun destroy(){ synchronized(lock) { active.keys.toList().forEach { key -> val p=active[key] ?: return@forEach; injectUpLocked(key,p.x,p.y,gestureDownTime,SystemClock.uptimeMillis()) } }; System.exit(0) }

    companion object {
        private const val INJECT_WAIT=2
        private const val TAP_POINTER=Int.MIN_VALUE
    }
}