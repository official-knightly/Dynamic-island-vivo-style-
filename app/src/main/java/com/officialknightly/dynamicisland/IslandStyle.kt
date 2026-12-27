package com.officialknightly.dynamicisland

import android.content.Context

data class IslandKeyframe(val position: Int, val scale: Float, val blur: Float)

val defaultFrames = listOf(IslandKeyframe(0, 0.92f, 0f), IslandKeyframe(50, 1.06f, 5f), IslandKeyframe(100, 1f, 0f))

data class IslandStyle(
    val mode: String = "Charging",
    val title: String = "Charging",
    val subtitle: String = "{charge} · {battery}",
    val icon: String = "⚡",
    val value: String = "{battery}",
    val accentHex: String = "#B8FF65",
    val backgroundHex: String = "#090B10",
    val widthDp: Int = 232,
    val heightDp: Int = 66,
    val radiusDp: Int = 40,
    val motionBlurDp: Int = 0,
    val durationMs: Int = 720,
    val frames: List<IslandKeyframe> = defaultFrames
) {
    companion object {
        private const val PREFS = "island_studio"

        fun load(context: Context): IslandStyle {
            val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            return IslandStyle(
                mode = p.getString("mode", "Charging") ?: "Charging",
                title = p.getString("title", "Charging") ?: "Charging",
                subtitle = p.getString("subtitle", "{charge} · {battery}") ?: "",
                icon = p.getString("icon", "⚡") ?: "✦",
                value = p.getString("value", "{battery}") ?: "",
                accentHex = p.getString("accent", "#B8FF65") ?: "#B8FF65",
                backgroundHex = p.getString("background", "#090B10") ?: "#090B10",
                widthDp = p.getInt("width", 232),
                heightDp = p.getInt("height", 66),
                radiusDp = p.getInt("radius", 40),
                motionBlurDp = p.getInt("blur", 0),
                durationMs = p.getInt("duration", 720),
                frames = p.getString("frames", null)?.split(";")?.mapNotNull { entry ->
                    val parts = entry.split(",")
                    val pos = parts.getOrNull(0)?.toIntOrNull()
                    val scale = parts.getOrNull(1)?.toFloatOrNull()
                    val blur = parts.getOrNull(2)?.toFloatOrNull()
                    if (pos != null && scale != null && blur != null && pos in 0..100 && scale in 0.8f..1.2f && blur in 0f..12f)
                        IslandKeyframe(pos, scale, blur) else null
                }?.takeIf { it.size >= 2 } ?: defaultFrames
            )
        }

        fun save(context: Context, style: IslandStyle) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString("mode", style.mode)
                .putString("title", style.title)
                .putString("subtitle", style.subtitle)
                .putString("icon", style.icon)
                .putString("value", style.value)
                .putString("accent", style.accentHex)
                .putString("background", style.backgroundHex)
                .putInt("width", style.widthDp)
                .putInt("height", style.heightDp)
                .putInt("radius", style.radiusDp)
                .putInt("blur", style.motionBlurDp)
                .putInt("duration", style.durationMs)
                .putString("frames", style.frames.joinToString(";") { "${it.position},${it.scale},${it.blur}" })
                .apply()
        }

        fun setRunning(context: Context, running: Boolean) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putBoolean("running", running).apply()
        }

        fun isRunning(context: Context): Boolean =
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean("running", false)
    }
}

data class IslandPreset(val name: String, val description: String, val style: IslandStyle)

val islandPresets = listOf(
    IslandPreset("Charging", "Battery and charge progress", IslandStyle(
        mode = "Charging", title = "Charging", subtitle = "{charge} · {battery}",
        icon = "⚡", value = "{battery}", accentHex = "#B8FF65"
    )),
    IslandPreset("Music", "Now playing with live controls", IslandStyle(
        mode = "Music", title = "Now playing", subtitle = "Midnight City · M83",
        icon = "♫", value = "♫", accentHex = "#B69BFF"
    )),
    IslandPreset("Timer", "A compact focus timer", IslandStyle(
        mode = "Timer", title = "Focus timer", subtitle = "Deep work session",
        icon = "◷", value = "12:48", accentHex = "#67D9FF"
    )),
    IslandPreset("Call", "A clean ongoing-call island", IslandStyle(
        mode = "Call", title = "Call in progress", subtitle = "Connected · HD voice",
        icon = "☎", value = "04:28", accentHex = "#65E8B0"
    )),
    IslandPreset("Recording", "Screen or voice recording", IslandStyle(
        mode = "Recording", title = "Screen recording", subtitle = "Tap the island to expand",
        icon = "●", value = "REC", accentHex = "#FF727E"
    )),
    IslandPreset("Notification", "A minimal notification alert", IslandStyle(
        mode = "Notification", title = "New message", subtitle = "You have a new notification",
        icon = "✉", value = "1", accentHex = "#FFBE69"
    ))
)
