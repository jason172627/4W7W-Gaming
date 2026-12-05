package com.w7w.gaming

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import kotlin.math.abs

/**
 * Compact draggable launcher. Only the ball and its expanded menu receive touches;
 * the rest of the game screen remains untouched.
 */
class FloatingBallService : Service() {
    private var wm: WindowManager? = null
    private var root: LinearLayout? = null
    private var params: WindowManager.LayoutParams? = null
    private var menu: LinearLayout? = null
    private var expanded = false
    private var downX = 0f
    private var downY = 0f
    private var startX = 0
    private var startY = 0
    private var dragged = false

    override fun onCreate() {
        super.onCreate()
        createChannel()
        val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, CHANNEL)
            else Notification.Builder(this)
        startForeground(NOTIFICATION_ID, builder
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setContentTitle("4W7W Gaming")
            .setContentText("Floating controls are active")
            .setOngoing(true)
            .build())
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        showBall()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            removeBall()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun showBall() {
        if (root != null) return
        val density = resources.displayMetrics.density
        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        val ball = TextView(this).apply {
            text = "4"
            textSize = 21f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.rgb(195, 35, 48))
                setStroke((1.5f * density).toInt(), Color.WHITE)
            }
            elevation = 8f * density
            contentDescription = "4W7W floating menu"
        }
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            clipChildren = false
            clipToPadding = false
            addView(ball, LinearLayout.LayoutParams((48*density).toInt(), (48*density).toInt()))
        }
        val lp = WindowManager.LayoutParams(
            (52*density).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = prefs.getInt("ball_x", (12*density).toInt()).coerceAtLeast(0)
            y = prefs.getInt("ball_y", (180*density).toInt()).coerceAtLeast(0)
        }
        ball.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX; downY = event.rawY
                    startX = lp.x; startY = lp.y; dragged = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX-downX).toInt()
                    val dy = (event.rawY-downY).toInt()
                    if (abs(dx) > (6*density).toInt() || abs(dy) > (6*density).toInt()) dragged = true
                    if (dragged) {
                        lp.x = (startX+dx).coerceAtLeast(0)
                        lp.y = (startY+dy).coerceAtLeast(0)
                        try { wm?.updateViewLayout(container, lp) } catch (_: Exception) { }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (dragged) {
                        prefs.edit().putInt("ball_x",lp.x).putInt("ball_y",lp.y).apply()
                    } else toggleMenu(container, lp, ball)
                    true
                }
                else -> true
            }
        }
        root = container
        params = lp
        try { wm?.addView(container, lp) } catch (_: Exception) { root = null; stopSelf() }
    }

    private fun toggleMenu(container: LinearLayout, lp: WindowManager.LayoutParams, ball: TextView) {
        if (expanded) {
            menu?.let { container.removeView(it) }
            menu = null
            expanded = false
            lp.width = (52*resources.displayMetrics.density).toInt()
            ball.text = "4"
            try { wm?.updateViewLayout(container, lp) } catch (_: Exception) { }
            return
        }
        val d = resources.displayMetrics.density
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((8*d).toInt(),(8*d).toInt(),(8*d).toInt(),(8*d).toInt())
            background = GradientDrawable().apply {
                setColor(Color.rgb(24,26,31))
                cornerRadius = 14*d
                setStroke((1*d).toInt(), Color.rgb(75,78,86))
            }
            elevation = 10*d
        }
        addMenuRow(panel,"Crosshair") { toggleCrosshair() }
        addMenuRow(panel,"Crosshair Settings") { openCrosshairSettings() }
        addMenuRow(panel,"Keymap editor") { openKeymap() }
        addMenuRow(panel,"Keymap settings") { openKeymapSettings() }
        if(getSharedPreferences(PREFS,MODE_PRIVATE).getBoolean("quick_enable_panel",true))
            addMenuRow(panel,"Start / Stop Keymap") { toggleKeymap() }
        addMenuRow(panel,"Macro") { notReady("Macro") }
        addMenuRow(panel,"Sound effect") { openSoundSettings() }
        addMenuRow(panel,"Open 4W7W") { openApp() }
        addMenuRow(panel,"Hide floating ball") { stopSelf() }
        menu = panel
        container.addView(panel, LinearLayout.LayoutParams((176*d).toInt(), LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = (6*d).toInt()
        })
        expanded = true
        lp.width = (184*d).toInt()
        ball.text = "×"
        try { wm?.updateViewLayout(container, lp) } catch (_: Exception) { }
    }

    private fun addMenuRow(panel: LinearLayout, title: String, action: () -> Unit) {
        val d = resources.displayMetrics.density
        val row = TextView(this).apply {
            text = title
            textSize = 13f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER_VERTICAL
            setPadding((10*d).toInt(),0,(8*d).toInt(),0)
            minHeight = (42*d).toInt()
            isClickable = true
            setOnClickListener { action() }
            background = GradientDrawable().apply {
                setColor(Color.TRANSPARENT)
                cornerRadius = 8*d
            }
        }
        panel.addView(row, LinearLayout.LayoutParams(-1, (42*d).toInt()))
    }

    private fun toggleCrosshair() {
        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        val active = prefs.getBoolean("crosshair_running", false)
        if (active) {
            stopService(Intent(this, CrosshairOverlayService::class.java))
            prefs.edit().putBoolean("crosshair_running", false).apply()
            Toast.makeText(this, "Crosshair off", Toast.LENGTH_SHORT).show()
        } else {
            val show = Intent(this, CrosshairOverlayService::class.java).apply {
                action = CrosshairOverlayService.SHOW
                putExtra(CrosshairOverlayService.STYLE, prefs.getInt("crosshair_style",1))
                val colors = intArrayOf(Color.WHITE,Color.BLACK,0xFFFF3B30.toInt(),0xFF34C759.toInt(),0xFFBB86FC.toInt(),0xFFFFE08A.toInt(),0xFFFFA500.toInt(),0xFF00FFFF.toInt())
                putExtra(CrosshairOverlayService.COLOR, colors[prefs.getInt("crosshair_color",0).coerceIn(0,7)])
                putExtra(CrosshairOverlayService.SIZE, prefs.getInt("crosshair_size",50))
                putExtra(CrosshairOverlayService.OFFSET_X, prefs.getInt("crosshair_x",0))
                putExtra(CrosshairOverlayService.OFFSET_Y, prefs.getInt("crosshair_y",0))
            }
            try {
                if (Build.VERSION.SDK_INT >= 26) startForegroundService(show) else startService(show)
                prefs.edit().putBoolean("crosshair_running", true).apply()
                Toast.makeText(this, "Crosshair on", Toast.LENGTH_SHORT).show()
            } catch (_: Exception) { Toast.makeText(this, "Open 4W7W to enable overlay permission", Toast.LENGTH_LONG).show() }
        }
        collapseMenu()
    }

    private fun openCrosshairSettings() {
        startActivity(Intent(this,CrosshairSettingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        collapseMenu()
    }

    private fun openKeymapSettings() {
        startActivity(Intent(this,KeymapSettingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        collapseMenu()
    }

    private fun openSoundSettings() {
        startActivity(Intent(this,SoundEffectActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        collapseMenu()
    }

    private fun toggleKeymap() {
        val prefs=getSharedPreferences(PREFS,MODE_PRIVATE)
        val running=prefs.getBoolean("keymap_running",false)
        if(running){
            stopService(Intent(this,TriggerOverlayService::class.java).setAction(TriggerOverlayService.ACTION_STOP))
            prefs.edit().putBoolean("keymap_running",false).apply()
            Toast.makeText(this,"Keymap stopped",Toast.LENGTH_SHORT).show()
        }else{
            val i=Intent(this,TriggerOverlayService::class.java)
            try{
                if(Build.VERSION.SDK_INT>=26)startForegroundService(i) else startService(i)
                prefs.edit().putBoolean("keymap_running",true).putBoolean("keymap_enabled",true).apply()
                Toast.makeText(this,"Keymap started",Toast.LENGTH_SHORT).show()
            }catch(_:Throwable){Toast.makeText(this,"Allow overlay permission and connect Shizuku",Toast.LENGTH_LONG).show()}
        }
        collapseMenu()
    }

    private fun openKeymap() {
        val i=Intent(this,KeymapActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(i)
        collapseMenu()
    }

    private fun notReady(feature: String) {
        Toast.makeText(this, "$feature is still being built", Toast.LENGTH_SHORT).show()
    }

    private fun openApp() {
        val i = packageManager.getLaunchIntentForPackage(packageName)
        i?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (i != null) startActivity(i)
        collapseMenu()
    }

    private fun collapseMenu() {
        val c = root ?: return
        val lp = params ?: return
        val ball = c.getChildAt(0) as? TextView ?: return
        menu?.let { c.removeView(it) }
        menu = null
        expanded = false
        ball.text = "4"
        lp.width = (52*resources.displayMetrics.density).toInt()
        try { wm?.updateViewLayout(c, lp) } catch (_: Exception) { }
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(CHANNEL,"Floating controls",NotificationManager.IMPORTANCE_LOW)
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(channel)
        }
    }

    private fun removeBall() {
        root?.let { try { wm?.removeView(it) } catch (_: Exception) { } }
        root = null; menu = null; expanded = false
    }

    override fun onDestroy() { removeBall(); super.onDestroy() }
    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_STOP = "com.w7w.gaming.STOP_FLOATING_BALL"
        private const val CHANNEL = "floating_ball"
        private const val NOTIFICATION_ID = 4109
        private const val PREFS = "4w7w_settings"
    }
}
