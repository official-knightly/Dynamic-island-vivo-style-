package com.officialknightly.dynamicisland

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { IslandStudioApp() }
    }
}

private val Ink = Color(0xFF090B10)
private val Panel = Color(0xFF141821)
private val Panel2 = Color(0xFF1A202B)
private val Lime = Color(0xFFB8FF65)
private val Muted = Color(0xFF929BAA)
private val White = Color(0xFFF4F7F2)


@Composable
private fun IslandStudioApp() {
    val context = LocalContext.current
    var style by remember { mutableStateOf(IslandStyle.load(context)) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var running by remember { mutableStateOf(IslandStyle.isRunning(context)) }
    var playing by remember { mutableStateOf(false) }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Lime, secondary = Color(0xFFB69BFF), background = Ink,
        surface = Panel, onPrimary = Ink, onBackground = White, onSurface = White
    )) {
        androidx.compose.material3.Scaffold(
            containerColor = Ink,
            bottomBar = {
                NavigationBar(containerColor = Color(0xFF10141C), tonalElevation = 0.dp) {
                    listOf("Home", "Studio", "Presets").forEachIndexed { index, label ->
                        NavigationBarItem(
                            selected = tab == index,
                            onClick = { tab = index },
                            icon = { Text(listOf("◈", "✦", "▤")[index], fontSize = 20.sp) },
                            label = { Text(label, fontSize = 11.sp) }
                        )
                    }
                }
            }
        ) { padding ->
            Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
            ) {
                AppHeader(tab)
                when (tab) {
                    0 -> HomeScreen(
                        style, running,
                        onStart = {
                            if (Settings.canDrawOverlays(context)) {
                                IslandStyle.save(context, style)
                                ContextCompat.startForegroundService(
                                    context, Intent(context, IslandOverlayService::class.java)
                                )
                                IslandStyle.setRunning(context, true)
                                running = true
                            } else {
                                context.startActivity(
                                    Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                        Uri.parse("package:${context.packageName}"))
                                )
                            }
                        },
                        onStop = {
                            context.stopService(Intent(context, IslandOverlayService::class.java))
                            IslandStyle.setRunning(context, false)
                            running = false
                        },
                        onStudio = { tab = 1 }
                    )
                    1 -> StudioScreen(
                        style = style,
                        playing = playing,
                        onStyleChange = { style = it },
                        onPlayChange = { playing = it },
                        onApply = {
                            IslandStyle.save(context, style)
                            if (running && Settings.canDrawOverlays(context)) {
                                ContextCompat.startForegroundService(
                                    context, Intent(context, IslandOverlayService::class.java)
                                )
                            }
                        }
                    )
                    else -> PresetsScreen(
                        selected = style.mode,
                        onSelect = {
                            style = it
                            IslandStyle.save(context, it)
                            if (running && Settings.canDrawOverlays(context)) {
                                ContextCompat.startForegroundService(
                                    context, Intent(context, IslandOverlayService::class.java)
                                )
                            }
                        }
                    )
                }
                Spacer(Modifier.height(26.dp))
            }
        }
    }
}

@Composable
private fun AppHeader(tab: Int) {
    Column(Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 26.dp, bottom = 18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(38.dp).clip(RoundedCornerShape(13.dp))
                    .background(Brush.linearGradient(listOf(Lime, Color(0xFF73D9A7)))),
                contentAlignment = Alignment.Center
            ) { Text("◈", color = Ink, fontWeight = FontWeight.Black, fontSize = 22.sp) }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text("ISLAND STUDIO", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.5.sp, color = White)
                Text("Make your screen move.", fontSize = 11.sp, color = Muted)
            }
            Surface(shape = CircleShape, color = Color(0xFF1D2A21)) {
                Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(Lime))
                    Spacer(Modifier.width(6.dp))
                    Text("STUDIO", fontSize = 9.sp, color = Lime, fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(22.dp))
        Text(
            when (tab) { 0 -> "Your island."; 1 -> "Build a vibe."; else -> "Pick a starting point." },
            fontSize = 29.sp, fontWeight = FontWeight.ExtraBold, color = White,
            letterSpacing = (-0.7).sp
        )
        Text(
            when (tab) { 0 -> "A floating layer that feels like it belongs."; 1 -> "Tune every detail, then play it back."; else -> "Ready-made motion styles. Make them yours." },
            fontSize = 12.sp, color = Muted, modifier = Modifier.padding(top = 5.dp)
        )
    }
}

@Composable
private fun HomeScreen(
    style: IslandStyle,
    running: Boolean,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onStudio: () -> Unit
) {
    Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Panel),
            shape = RoundedCornerShape(26.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f))
        ) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("LIVE PREVIEW", fontSize = 10.sp, letterSpacing = 1.4.sp,
                        fontWeight = FontWeight.Bold, color = Muted, modifier = Modifier.weight(1f))
                    StatusPill(if (running) "OVERLAY ON" else "PREVIEW", if (running) Lime else Color(0xFFB69BFF))
                }
                Spacer(Modifier.height(14.dp))
                IslandPreview(style = style, playing = true, scale = 1f, keyframes = style.frames)
                Spacer(Modifier.height(12.dp))
                Text("This is how your island will look over your apps.",
                    color = Muted, fontSize = 11.sp)
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = Panel2),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(Modifier.padding(17.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(if (running) "Island is floating" else "Bring it to your screen",
                            fontSize = 16.sp, fontWeight = FontWeight.Bold, color = White)
                        Text(if (running) "Tap the floating pill to expand it." else "Allow overlay access to show it above other apps.",
                            fontSize = 11.sp, color = Muted, modifier = Modifier.padding(top = 4.dp))
                    }
                    Text(if (running) "●" else "◉", color = if (running) Lime else Muted, fontSize = 22.sp)
                }
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = if (running) onStop else onStart,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (running) Color(0xFF3A2228) else Lime,
                        contentColor = if (running) Color(0xFFFF929C) else Ink
                    )
                ) {
                    Text(if (running) "Stop floating island" else "Enable my Dynamic Island",
                        fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }

        val context = LocalContext.current
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.fillMaxWidth().padding(17.dp)) {
                Text("LIVE ACTIVITY", color = Lime, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                Text("Calls & music", color = White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text("Enable notification access to detect call and media sessions. Android may limit what apps share.",
                    color = Muted, fontSize = 12.sp, modifier = Modifier.padding(vertical = 8.dp))
                TextButton(onClick = {
                    context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                }) { Text("Open notification access  ↗", color = Lime) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SmallActionCard("✦", "Customize", "Open the studio", Modifier.weight(1f), onStudio)
            SmallActionCard("◌", "Motion", "Keyframes & blur", Modifier.weight(1f), onStudio)
        }
        Text("CURRENT DESIGN", fontSize = 10.sp, letterSpacing = 1.3.sp,
            color = Muted, fontWeight = FontWeight.Bold)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = RoundedCornerShape(13.dp), color = Panel2) {
                Text(style.icon, Modifier.padding(13.dp), fontSize = 22.sp, color = uiColor(style.accentHex))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(style.title, color = White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("${style.widthDp} dp wide · ${style.durationMs} ms motion",
                    color = Muted, fontSize = 11.sp)
            }
            TextButton(onClick = onStudio) { Text("EDIT  ↗", color = Lime, fontSize = 10.sp) }
        }
    }
}

@Composable
private fun StudioScreen(
    style: IslandStyle,
    playing: Boolean,
    onStyleChange: (IslandStyle) -> Unit,
    onPlayChange: (Boolean) -> Unit,
    onApply: () -> Unit
) {
    val frames = style.frames
    var selectedFrame by remember { mutableIntStateOf(50) }
    val selected = frames.firstOrNull { it.position == selectedFrame } ?: frames.first()

    Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Panel),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f))
        ) {
            Column(Modifier.padding(15.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("CANVAS", color = Muted, fontSize = 10.sp, letterSpacing = 1.2.sp,
                        fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    StatusPill("EDITING", Lime)
                }
                Spacer(Modifier.height(10.dp))
                IslandPreview(style, playing, selected.scale, selected.blur, frames.toList())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                    Button(
                        onClick = { onPlayChange(!playing) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(13.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Lime, contentColor = Ink)
                    ) { Text(if (playing) "Ⅱ  Pause motion" else "▶  Play motion", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                    Button(
                        onClick = onApply,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(13.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF293244), contentColor = White)
                    ) { Text("Apply to island", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }

        EditorCard("CONTENT", "Make the island say what you want.") {
            Text("Live battery: use {battery} for percentage and {charge} for charging status. Preview uses sample values.", color = Muted, fontSize = 11.sp)
            EditorField("Icon / emoji", style.icon) { onStyleChange(style.copy(icon = it)) }
            EditorField("Headline", style.title) { onStyleChange(style.copy(title = it)) }
            EditorField("Supporting text", style.subtitle) { onStyleChange(style.copy(subtitle = it)) }
            EditorField("Right-side value", style.value) { onStyleChange(style.copy(value = it)) }
        }

        EditorCard("SHAPE & FEEL", "Dial in the proportions.") {
            SliderSetting("Width", style.widthDp.toFloat(), 170f..310f, "${style.widthDp} dp") {
                onStyleChange(style.copy(widthDp = it.toInt()))
            }
            SliderSetting("Height", style.heightDp.toFloat(), 48f..100f, "${style.heightDp} dp") {
                onStyleChange(style.copy(heightDp = it.toInt()))
            }
            SliderSetting("Corner radius", style.radiusDp.toFloat(), 18f..52f, "${style.radiusDp} dp") {
                onStyleChange(style.copy(radiusDp = it.toInt()))
            }
        }

        EditorCard("COLOR PALETTE", "One accent can change the whole mood.") {
            val colors = listOf("#B8FF65", "#B69BFF", "#67D9FF", "#65E8B0", "#FF727E", "#FFBE69", "#FFFFFF")
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                colors.forEach { hex ->
                    Box(
                        Modifier.size(34.dp).clip(CircleShape).background(uiColor(hex))
                            .border(if (style.accentHex == hex) 3.dp else 1.dp,
                                if (style.accentHex == hex) White else Color.White.copy(alpha = 0.18f),
                                CircleShape)
                            .clickable { onStyleChange(style.copy(accentHex = hex)) }
                    )
                }
            }
        }

        EditorCard("ISLAND BACKGROUND", "Choose a base color for the floating pill.") {
            val backgrounds = listOf("#090B10", "#182033", "#251B35", "#102B28", "#342020", "#303030")
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                backgrounds.forEach { hex ->
                    Box(Modifier.size(36.dp).clip(CircleShape).background(uiColor(hex))
                        .border(if (style.backgroundHex == hex) 3.dp else 1.dp,
                            if (style.backgroundHex == hex) Lime else Color.White.copy(alpha = 0.25f), CircleShape)
                        .clickable { onStyleChange(style.copy(backgroundHex = hex)) })
                }
            }
        }

        EditorCard("MOTION LAB", "Use keyframes to shape the animation.") {
            SliderSetting("Motion blur", style.motionBlurDp.toFloat(), 0f..12f,
                "${style.motionBlurDp} dp") {
                onStyleChange(style.copy(motionBlurDp = it.toInt()))
            }
            SliderSetting("Duration", style.durationMs.toFloat(), 250f..1600f,
                "${style.durationMs} ms") {
                onStyleChange(style.copy(durationMs = it.toInt()))
            }
            Text("KEYFRAME TIMELINE", color = Muted, fontSize = 9.sp,
                fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                frames.forEach { frame ->
                    FilterChip(
                        selected = selectedFrame == frame.position,
                        onClick = { selectedFrame = frame.position },
                        label = { Text("${frame.position}%", fontSize = 10.sp) }
                    )
                }
                TextButton(onClick = {
                    val next = (5..95 step 5).firstOrNull { candidate ->
                        frames.none { it.position == candidate }
                    }
                    if (next != null) {
                        onStyleChange(style.copy(frames = (frames + IslandKeyframe(next, 1f, 0f)).sortedBy { it.position }))
                        selectedFrame = next
                    }
                }, contentPadding = PaddingValues(horizontal = 5.dp)) {
                    Text("+ Keyframe", color = Lime, fontSize = 10.sp)
                }
            }
            SliderSetting("Frame scale", selected.scale, 0.8f..1.2f,
                "${(selected.scale * 100).toInt()}%") { value ->
                val index = frames.indexOfFirst { it.position == selectedFrame }
                if (index >= 0) onStyleChange(style.copy(frames = frames.toMutableList().also { it[index] = it[index].copy(scale = value) }))
            }
            SliderSetting("Frame blur", selected.blur, 0f..12f,
                "${selected.blur.toInt()} dp") { value ->
                val index = frames.indexOfFirst { it.position == selectedFrame }
                if (index >= 0) onStyleChange(style.copy(frames = frames.toMutableList().also { it[index] = it[index].copy(blur = value) }))
            }
            Text("Frame at ${selectedFrame}% · ${frames.size} keyframes. Play to interpolate scale and blur between every marker.",
                color = Muted, fontSize = 10.sp, lineHeight = 15.sp)
        }

        Button(
            onClick = onApply,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Lime, contentColor = Ink)
        ) { Text("Save design & update island  →", fontWeight = FontWeight.ExtraBold) }
    }
}

@Composable
private fun PresetsScreen(selected: String, onSelect: (IslandStyle) -> Unit) {
    Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        islandPresets.forEach { preset ->
            Card(
                modifier = Modifier.fillMaxWidth().clickable { onSelect(preset.style) },
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = if (selected == preset.name) Color(0xFF202B21) else Panel),
                border = BorderStroke(1.dp, if (selected == preset.name) Lime.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.05f))
            ) {
                Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(50.dp).clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF090D13)), contentAlignment = Alignment.Center) {
                        Text(preset.style.icon, color = uiColor(preset.style.accentHex), fontSize = 24.sp)
                    }
                    Spacer(Modifier.width(13.dp))
                    Column(Modifier.weight(1f)) {
                        Text(preset.name, color = White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(preset.description, color = Muted, fontSize = 10.sp,
                            modifier = Modifier.padding(top = 3.dp))
                    }
                    Text(if (selected == preset.name) "✓" else "＋",
                        color = if (selected == preset.name) Lime else Muted, fontSize = 19.sp)
                }
            }
        }
        Text("Choose a preset, then open Studio to change its text, shape, colors, and motion.",
            color = Muted, fontSize = 11.sp, lineHeight = 16.sp,
            modifier = Modifier.padding(top = 5.dp))
    }
}

@Composable
private fun IslandPreview(
    style: IslandStyle,
    playing: Boolean,
    scale: Float = 1f,
    frameBlur: Float = 0f,
    keyframes: List<IslandKeyframe> = listOf(
        IslandKeyframe(0, 0.96f, 0f),
        IslandKeyframe(50, 1.045f, 2f),
        IslandKeyframe(100, 1f, 0f)
    )
) {
    val orderedFrames = keyframes.sortedBy { it.position }
    val scaleAnim = remember { Animatable(scale) }
    val blurAnim = remember { Animatable(frameBlur) }

    LaunchedEffect(playing, orderedFrames, style.durationMs, scale, frameBlur, style.motionBlurDp) {
        if (playing && orderedFrames.size > 1) {
            while (isActive) {
                val first = orderedFrames.first()
                scaleAnim.snapTo(first.scale)
                blurAnim.snapTo((first.blur + style.motionBlurDp).coerceIn(0f, 16f))
                orderedFrames.zipWithNext().forEach { (from, to) ->
                    val portion = ((to.position - from.position).coerceAtLeast(1)) / 100f
                    val segmentMs = (style.durationMs * portion).toInt().coerceAtLeast(90)
                    coroutineScope {
                        launch {
                            scaleAnim.animateTo(
                                to.scale,
                                tween(segmentMs, easing = FastOutSlowInEasing)
                            )
                        }
                        launch {
                            blurAnim.animateTo(
                                (to.blur + style.motionBlurDp).coerceIn(0f, 16f),
                                tween(segmentMs, easing = FastOutSlowInEasing)
                            )
                        }
                    }
                }
            }
        } else {
            scaleAnim.animateTo(scale, tween(180))
            blurAnim.animateTo((frameBlur + style.motionBlurDp).coerceIn(0f, 16f), tween(180))
        }
    }

    Box(
        Modifier.fillMaxWidth().height(158.dp).clip(RoundedCornerShape(19.dp))
            .background(Brush.radialGradient(listOf(Color(0xFF283342), Color(0xFF111720), Color(0xFF0D1118)))),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 17.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text("9:41", color = White.copy(alpha = 0.8f), fontSize = 9.sp)
                Spacer(Modifier.weight(1f))
                Text("5G  ▮▮▮  84%", color = White.copy(alpha = 0.8f), fontSize = 9.sp)
            }
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.widthIn(max = 320.dp).width(style.widthDp.coerceAtMost(320).dp)
                    .height(style.heightDp.coerceIn(48, 100).dp)
                    .graphicsLayer {
                        scaleX = scaleAnim.value
                        scaleY = scaleAnim.value
                    }
                    .blur(blurAnim.value.dp)
                    .shadow(14.dp, RoundedCornerShape(style.radiusDp.dp))
                    .clip(RoundedCornerShape(style.radiusDp.dp))
                    .background(Brush.horizontalGradient(listOf(uiColor(style.backgroundHex), Color(0xFF181D24))))
                    .border(1.dp, uiColor(style.accentHex).copy(alpha = 0.48f), RoundedCornerShape(style.radiusDp.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(style.icon, color = uiColor(style.accentHex), fontSize = 18.sp)
                Spacer(Modifier.width(9.dp))
                Column(Modifier.weight(1f)) {
                    Text(previewText(style.title).ifBlank { "Your island" }, color = White,
                        fontWeight = FontWeight.Bold, fontSize = 10.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(previewText(style.subtitle), color = Muted, fontSize = 8.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(previewText(style.value), color = uiColor(style.accentHex), fontSize = 9.sp,
                    fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                Text("◉", color = White.copy(alpha = 0.65f), fontSize = 15.sp)
                Text("⌂", color = White.copy(alpha = 0.65f), fontSize = 15.sp)
                Text("▣", color = White.copy(alpha = 0.65f), fontSize = 15.sp)
            }
        }
    }
}

@Composable
private fun EditorCard(title: String, subtitle: String, content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
    ) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
            Column {
                Text(title, color = White, fontWeight = FontWeight.Bold, fontSize = 12.sp,
                    letterSpacing = 0.8.sp)
                Text(subtitle, color = Muted, fontSize = 10.sp, modifier = Modifier.padding(top = 3.dp))
            }
            content()
        }
    }
}

@Composable
private fun EditorField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value, onValueChange = onChange, label = { Text(label, fontSize = 11.sp) },
        singleLine = true, modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun SliderSetting(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    display: String,
    onChange: (Float) -> Unit
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = White, fontSize = 11.sp, modifier = Modifier.weight(1f))
            Text(display, color = Lime, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
        Slider(value = value.coerceIn(range), onValueChange = onChange, valueRange = range)
    }
}

@Composable
private fun SmallActionCard(
    icon: String, title: String, detail: String, modifier: Modifier, onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(19.dp)
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(icon, color = Lime, fontSize = 20.sp)
            Text(title, color = White, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp))
            Text(detail, color = Muted, fontSize = 9.sp, modifier = Modifier.padding(top = 3.dp))
        }
    }
}

@Composable
private fun StatusPill(text: String, color: Color) {
    Surface(shape = CircleShape, color = color.copy(alpha = 0.12f)) {
        Text(text, Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            color = color, fontSize = 8.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.7.sp)
    }
}

private fun uiColor(hex: String): Color = try {
    Color(android.graphics.Color.parseColor(hex))
} catch (_: Exception) {
    Lime
}

private fun previewText(text: String): String = text.replace("{battery}", "34%").replace("{charge}", "Charging")
