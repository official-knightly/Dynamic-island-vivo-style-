package com.officialknightly.dynamicisland

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.ServiceInfo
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
import androidx.core.app.NotificationCompat
import kotlin.math.abs

class IslandOverlayService : Service(), SharedPreferences.OnSharedPreferenceChangeListener {
    private lateinit var windowManager: WindowManager
    private lateinit var preferences: SharedPreferences
    private var islandView: View? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var expanded = false
    private var dragX = 0f
    private var dragY = 0f
    private var startX = 0
    private var startY = 0
    private var dragged = false
    private var motion: android.animation.ValueAnimator? = null
    private var savedX = 0
    private var savedY = -1
    private var batteryLevel = -1
    private var charging = false
    private val batteryReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val level = intent.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, 100)
            val status = intent.getIntExtra(android.os.BatteryManager.EXTRA_STATUS, -1)
            val percent = if (level >= 0 && scale > 0) level * 100 / scale else -1
            val active = status == android.os.BatteryManager.BATTERY_STATUS_CHARGING ||
                status == android.os.BatteryManager.BATTERY_STATUS_FULL
            if (percent != batteryLevel || active != charging) {
                batteryLevel = percent
                charging = active
                if (::preferences.isInitialized && IslandStyle.load(this@IslandOverlayService).mode == "Charging") renderIsland()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        preferences = getSharedPreferences("island_studio", Context.MODE_PRIVATE)
        preferences.registerOnSharedPreferenceChangeListener(this)
        createNotificationChannel()
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        IslandEvents.changed = { renderIsland() }
        registerReceiver(batteryReceiver, android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        renderIsland()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        renderIsland()
        return START_STICKY
    }

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences?, key: String?) {
        if (key != "running") renderIsland()
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun renderIsland() {
        if (!android.provider.Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        removeIsland()
        val configured = IslandStyle.load(this)
        val event = IslandEvents.current
        val style = if (event != null) {
            val preset = islandPresets.firstOrNull { it.name == event.kind }?.style ?: configured
            preset.copy(title = event.title, subtitle = event.detail, value = event.value)
        } else if (configured.mode == "Charging" && !charging) {
            configured.copy(title = "Island ready", subtitle = "Waiting for activity", value = "{battery}", icon = "◉")
        } else configured
        fun liveText(text: String): String = text
            .replace("{battery}", if (batteryLevel >= 0) "$batteryLevel%" else "—")
            .replace("{charge}", if (charging) "Charging" else "Not charging")
        val accent = parseColor(style.accentHex, 0xFFB8FF65.toInt())
        val bg = parseColor(style.backgroundHex, 0xFF090B10.toInt())
        val width = dp(style.widthDp + if (expanded) 42 else 0)
        val pill = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(10), dp(16), dp(10))
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(bg, darken(bg))
            ).apply {
                cornerRadius = dp(if (expanded) style.radiusDp + 8 else style.radiusDp).toFloat()
                setStroke(dp(1), (accent and 0x00FFFFFF) or 0x66000000)
            }
            elevation = dp(12).toFloat()
        }

        val line = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val icon: View = if (style.mode in listOf("Charging", "Call", "Music") && style.title != "Island ready") {
            ActivityGlyph(this, style.mode, accent).apply {
                layoutParams = LinearLayout.LayoutParams(dp(34), dp(32)).apply { rightMargin = dp(9) }
            }
        } else TextView(this).apply {
            text = style.icon
            textSize = 18f
            setTextColor(accent)
            gravity = Gravity.CENTER
            setPadding(0, 0, dp(10), 0)
        }
        val copy = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val title = TextView(this).apply {
            text = liveText(style.title)
            textSize = 12f
            setTextColor(0xFFF7F8F5.toInt())
            setTypeface(typeface, Typeface.BOLD)
            maxLines = 1
        }
        val subtitle = TextView(this).apply {
            text = liveText(style.subtitle)
            textSize = 9f
            setTextColor(0xFF9CA39C.toInt())
            maxLines = 1
        }
        copy.addView(title)
        copy.addView(subtitle, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(2) })
        line.addView(icon)
        line.addView(copy, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        val value = TextView(this).apply {
            text = liveText(style.value)
            textSize = 11f
            setTextColor(accent)
            setTypeface(typeface, Typeface.BOLD)
            setPadding(dp(8), 0, 0, 0)
        }
        line.addView(value)
        pill.minimumHeight = dp(style.heightDp.coerceIn(48, 100))
        pill.addView(line, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ))

        if (expanded) {
            val detail = TextView(this).apply {
                text = "ISLAND STUDIO  ·  ${style.mode.uppercase()}\nDrag to reposition  •  Tap to collapse"
                textSize = 9f
                setLineSpacing(dp(3).toFloat(), 1f)
                setTextColor(0xFF9CA39C.toInt())
                setPadding(dp(28), dp(10), dp(4), dp(2))
            }
            pill.addView(detail)
            val track = View(this).apply {
                background = GradientDrawable().apply {
                    cornerRadius = dp(4).toFloat()
                    setColor(accent)
                }
            }
            pill.addView(track, LinearLayout.LayoutParams(dp(120), dp(3)).apply {
                leftMargin = dp(28)
                topMargin = dp(7)
            })
        }

        pill.contentDescription = "Dynamic Island. ${style.title}. Tap to expand or collapse."
        pill.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    dragX = event.rawX
                    dragY = event.rawY
                    startX = layoutParams?.x ?: 0
                    startY = layoutParams?.y ?: dp(12)
                    dragged = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - dragX).toInt()
                    val dy = (event.rawY - dragY).toInt()
                    if (abs(dx) + abs(dy) > dp(7)) dragged = true
                    if (dragged) {
                        layoutParams?.let {
                            it.x = startX + dx
                            it.y = (startY + dy).coerceAtLeast(0)
                            savedX = it.x
                            savedY = it.y
                            try { windowManager.updateViewLayout(pill, it) } catch (_: Exception) { }
                        }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!dragged) {
                        expanded = !expanded
                        pill.animate().scaleX(1.06f).scaleY(1.06f)
                            .setDuration(style.durationMs.toLong().coerceIn(180L, 1000L))
                            .withEndAction { renderIsland() }.start()
                    }
                    true
                }
                else -> true
            }
        }

        val params = WindowManager.LayoutParams(
            width,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = savedX
            y = if (savedY >= 0) savedY else dp(12)
        }
        try {
            windowManager.addView(pill, params)
            islandView = pill
            layoutParams = params
            animateIsland(pill, style)
        } catch (_: Exception) {
            stopSelf()
        }
    }

    private fun animateIsland(view: View, style: IslandStyle) {
        val frames = style.frames.sortedBy { it.position }
        if (frames.size < 2) return
        motion?.cancel()
        val animator = android.animation.ValueAnimator.ofFloat(0f, 100f)
        motion = animator
        animator.duration = style.durationMs.toLong().coerceIn(250L, 1600L)
        animator.interpolator = android.view.animation.LinearInterpolator()
        animator.addUpdateListener { a ->
            val t = a.animatedValue as Float
            val end = frames.indexOfFirst { it.position >= t }.let { if (it < 0) frames.lastIndex else it }
            val b = frames[end]
            val first = frames[(end - 1).coerceAtLeast(0)]
            val fraction = ((t - first.position) / (b.position - first.position).coerceAtLeast(1)).coerceIn(0f, 1f)
            val eased = fraction * fraction * (3f - 2f * fraction)
            val scale = first.scale + (b.scale - first.scale) * eased
            view.scaleX = scale
            view.scaleY = scale
            if (Build.VERSION.SDK_INT >= 31) {
                val blur = (first.blur + (b.blur - first.blur) * eased + style.motionBlurDp).coerceIn(0f, 16f)
                view.setRenderEffect(if (blur > 0.1f) android.graphics.RenderEffect.createBlurEffect(
                    blur * resources.displayMetrics.density, blur * resources.displayMetrics.density,
                    android.graphics.Shader.TileMode.CLAMP
                ) else null)
            }
        }
        animator.start()
    }

    private fun removeIsland() {
        motion?.cancel()
        motion = null
        islandView?.let {
            try { windowManager.removeView(it) } catch (_: Exception) { }
        }
        islandView = null
        layoutParams = null
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID, getString(R.string.overlay_channel), NotificationManager.IMPORTANCE_LOW
            ).apply { description = "Controls the active floating island" }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openApp = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stop = PendingIntent.getService(
            this, 1, Intent(this, IslandOverlayService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle("Island Studio is active")
            .setContentText("Your floating island is running. Tap Stop to dismiss it.")
            .setContentIntent(openApp)
            .setOngoing(true)
            .addAction(0, "Stop island", stop)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
    private fun parseColor(value: String, fallback: Int): Int =
        try { android.graphics.Color.parseColor(value) } catch (_: Exception) { fallback }
    private fun darken(color: Int): Int = android.graphics.Color.rgb(
        (android.graphics.Color.red(color) * 0.72f).toInt(),
        (android.graphics.Color.green(color) * 0.72f).toInt(),
        (android.graphics.Color.blue(color) * 0.72f).toInt()
    )

    override fun onDestroy() {
        try { unregisterReceiver(batteryReceiver) } catch (_: IllegalArgumentException) { }
        IslandEvents.changed = null
        preferences.unregisterOnSharedPreferenceChangeListener(this)
        removeIsland()
        IslandStyle.setRunning(this, false)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL_ID = "dynamic_island_overlay"
        private const val NOTIFICATION_ID = 7412
        private const val ACTION_STOP = "com.officialknightly.dynamicisland.STOP"
    }
}

/** Small, resolution-independent activity marks. */
private class ActivityGlyph(context: Context, private val kind: String, private val tint: Int) : View(context) {
    private val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    override fun onDraw(canvas: android.graphics.Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.save()
        canvas.scale(w / 34f, h / 32f)
        paint.color = tint
        paint.style = android.graphics.Paint.Style.FILL
        when (kind) {
            "Charging" -> {
                canvas.drawRoundRect(2f, 8f, 29f, 24f, 5f, 5f, paint)
                canvas.drawRoundRect(29f, 13f, 32f, 19f, 1f, 1f, paint)
                val bolt = android.graphics.Path().apply {
                    moveTo(18f, 9f); lineTo(11f, 17f); lineTo(16f, 17f)
                    lineTo(14f, 23f); lineTo(23f, 14f); lineTo(18f, 14f); close()
                }
                paint.color = 0xFF090B10.toInt()
                canvas.drawPath(bolt, paint)
            }
            "Music" -> {
                val heights = floatArrayOf(8f, 16f, 24f, 13f, 19f)
                heights.forEachIndexed { i, v ->
                    val x = 2f + i * 6f
                    canvas.drawRoundRect(x, 16f - v / 2, x + 3f, 16f + v / 2, 2f, 2f, paint)
                }
            }
            "Call" -> {
                canvas.drawCircle(17f, 16f, 13f, paint)
                paint.color = 0xFF090B10.toInt()
                paint.textSize = 17f
                paint.textAlign = android.graphics.Paint.Align.CENTER
                canvas.drawText("☎", 17f, 22f, paint)
            }
        }
        canvas.restore()
    }
}
