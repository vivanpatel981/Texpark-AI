package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ai.AnimationSpec
import com.example.ai.Model3DSpec
import com.example.ui.theme.CyanBright
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private fun parseSafeColor(hex: String, fallback: Color = CyanBright): Color =
    try {
        val clean = hex.trim().let { if (it.startsWith("#")) it else "#$it" }
        Color(android.graphics.Color.parseColor(clean))
    } catch (_: Exception) {
        fallback
    }

@Composable
fun AnimationPlayerCard(spec: AnimationSpec, onSaveNote: () -> Unit) {
    if (spec.scenes.isEmpty()) return
    var playing by remember(spec) { mutableStateOf(true) }
    var progress by remember(spec) { mutableFloatStateOf(0f) }

    val totalDurationMs = remember(spec) { spec.scenes.sumOf { it.durationMs }.coerceAtLeast(2000) }
    LaunchedEffect(spec, playing) {
        if (playing) {
            while (true) {
                delay(32L)
                progress = (progress + 32f / totalDurationMs.toFloat()) % 1f
            }
        }
    }

    val elapsedMs = (progress * totalDurationMs).toInt()
    var acc = 0
    var activeScene = spec.scenes.first()
    var localT = 0f
    for (s in spec.scenes) {
        if (elapsedMs <= acc + s.durationMs || s == spec.scenes.last()) {
            activeScene = s
            localT = ((elapsedMs - acc).toFloat() / s.durationMs.toFloat()).coerceIn(0f, 1f)
            break
        }
        acc += s.durationMs
    }

    val bg = parseSafeColor(spec.bgColorHex, Color(0xFF0B0E24))
    val primary = parseSafeColor(activeScene.primaryHex, IndigoPrimary)
    val accent = parseSafeColor(activeScene.accentHex, CyanBright)

    Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(spec.title, style = MaterialTheme.typography.titleMedium)
                    Text("${spec.scenes.size} scenes • ${spec.fps} FPS", style = MaterialTheme.typography.labelMedium, color = CyanBright)
                }
                IconButton(onClick = onSaveNote) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Save Storyboard")
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(bg),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val baseR = size.minDimension * 0.28f

                    when (activeScene.shapeType) {
                        "PULSE" -> {
                            for (ring in 1..4) {
                                val r = baseR * ((localT + ring * 0.25f) % 1f) * 1.6f
                                val alpha = (1f - (r / (baseR * 1.6f))).coerceIn(0.05f, 0.8f)
                                drawCircle(color = accent.copy(alpha = alpha), radius = r, center = Offset(cx, cy), style = Stroke(width = 4f))
                            }
                        }
                        "WAVES" -> {
                            val path = Path()
                            val steps = 40
                            for (i in 0..steps) {
                                val px = size.width * (i.toFloat() / steps)
                                val py = cy + sin(i * 0.45f + localT * 2f * PI.toFloat()) * 42f
                                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                            }
                            drawPath(path, color = accent, style = Stroke(width = 6f))
                        }
                        "GRID" -> {
                            val cols = 6
                            for (gx in 1 until cols) {
                                val xPos = size.width * (gx.toFloat() / cols)
                                drawLine(primary.copy(alpha = 0.35f), Offset(xPos, 0f), Offset(xPos, size.height), strokeWidth = 2f)
                            }
                            drawCircle(accent.copy(alpha = 0.4f), radius = baseR * (0.6f + 0.4f * sin(localT * PI.toFloat())), center = Offset(cx, cy))
                        }
                        else -> {
                            for (i in 0 until activeScene.particleCount.coerceAtMost(24)) {
                                val angle = (i.toFloat() / activeScene.particleCount) * 2f * PI.toFloat() + localT * 2f * PI.toFloat()
                                val rad = baseR * (0.7f + 0.35f * sin(localT * 3f + i))
                                val px = cx + cos(angle) * rad
                                val py = cy + sin(angle) * rad
                                drawCircle(color = if (i % 2 == 0) accent else primary, radius = 7f, center = Offset(px, py))
                            }
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(16.dp)) {
                    Text(activeScene.headline, style = MaterialTheme.typography.headlineMedium, color = Color.White, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(activeScene.caption, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f))
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = { playing = !playing }) {
                    Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = if (playing) "Pause" else "Play", tint = CyanBright)
                }
                Slider(value = progress, onValueChange = { playing = false; progress = it }, modifier = Modifier.weight(1f))
                Text("${(progress * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun SandboxedWebPreviewCard(
    title: String,
    subtitle: String,
    htmlContent: String,
    secondaryCode: String,
    secondaryCodeLabel: String,
    onCopy: (String) -> Unit
) {
    var showCode by remember { mutableStateOf(false) }
    var reloadNonce by remember { mutableIntStateOf(0) }

    Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row {
                    IconButton(onClick = { reloadNonce++ }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Restart Preview")
                    }
                    IconButton(onClick = { showCode = !showCode }) {
                        Icon(if (showCode) Icons.Rounded.Visibility else Icons.Rounded.Code, contentDescription = "Toggle Code", tint = CyanBright)
                    }
                    IconButton(onClick = { onCopy(secondaryCode) }) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy Code")
                    }
                }
            }

            if (showCode) {
                Surface(color = Color(0xFF070A18), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(secondaryCodeLabel, style = MaterialTheme.typography.labelSmall, color = CyanBright)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = secondaryCode,
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFE2E8F0),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        )
                    }
                }
            } else {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.allowFileAccess = false
                            settings.allowContentAccess = false
                            settings.domStorageEnabled = false
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = true
                            }
                        }
                    },
                    update = { webView ->
                        val tagKey = "$reloadNonce:${htmlContent.hashCode()}"
                        if (webView.tag != tagKey) {
                            webView.tag = tagKey
                            webView.loadDataWithBaseURL(null, htmlContent, "text/html", "UTF-8", null)
                        }
                    },
                    onRelease = { webView ->
                        webView.stopLoading()
                        webView.destroy()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                )
            }
        }
    }
}

@Composable
fun Model3DViewerCard(spec: Model3DSpec, onCopyObj: (String) -> Unit) {
    var rotY by remember(spec) { mutableFloatStateOf(0.55f) }
    var rotX by remember(spec) { mutableFloatStateOf(0.35f) }
    var zoom by remember(spec) { mutableFloatStateOf(1.0f) }
    var wireframe by remember(spec) { mutableStateOf(false) }

    Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(spec.title, style = MaterialTheme.typography.titleMedium)
                    Text("${spec.primitives.size} parts • Drag to orbit 3D", style = MaterialTheme.typography.labelMedium, color = CyanBright)
                }
                Row {
                    IconButton(onClick = { zoom = (zoom - 0.15f).coerceAtLeast(0.5f) }) {
                        Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom Out")
                    }
                    IconButton(onClick = { zoom = (zoom + 0.15f).coerceAtMost(2.0f) }) {
                        Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom In")
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(270.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.radialGradient(listOf(Color(0xFF1A2255), Color(0xFF070A18))))
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            rotY += dragAmount.x * 0.01f
                            rotX = (rotX + dragAmount.y * 0.01f).coerceIn(-1.3f, 1.3f)
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val baseScale = size.minDimension * 0.19f * zoom

                    fun project(px: Float, py: Float, pz: Float): Triple<Float, Float, Float> {
                        val cosY = cos(rotY)
                        val sinY = sin(rotY)
                        val x1 = px * cosY - pz * sinY
                        val z1 = px * sinY + pz * cosY
                        val cosX = cos(rotX)
                        val sinX = sin(rotX)
                        val y2 = py * cosX - z1 * sinX
                        val z2 = py * sinX + z1 * cosX
                        val persp = 5.2f / (5.2f - z2.coerceAtMost(4.2f))
                        return Triple(cx + x1 * baseScale * persp, cy - y2 * baseScale * persp, z2)
                    }

                    val sorted = spec.primitives.sortedBy { project(it.x, it.y, it.z).third }
                    val edges = listOf(
                        0 to 1, 1 to 2, 2 to 3, 3 to 0,
                        4 to 5, 5 to 6, 6 to 7, 7 to 4,
                        0 to 4, 1 to 5, 2 to 6, 3 to 7
                    )
                    val faces = listOf(
                        listOf(0, 1, 2, 3),
                        listOf(4, 5, 6, 7),
                        listOf(0, 1, 5, 4),
                        listOf(2, 3, 7, 6),
                        listOf(1, 2, 6, 5),
                        listOf(3, 0, 4, 7)
                    )

                    sorted.forEach { p ->
                        val hx = p.sx * 0.5f
                        val hy = p.sy * 0.5f
                        val hz = p.sz * 0.5f
                        val verts = listOf(
                            Triple(p.x - hx, p.y - hy, p.z - hz),
                            Triple(p.x + hx, p.y - hy, p.z - hz),
                            Triple(p.x + hx, p.y + hy, p.z - hz),
                            Triple(p.x - hx, p.y + hy, p.z - hz),
                            Triple(p.x - hx, p.y - hy, p.z + hz),
                            Triple(p.x + hx, p.y - hy, p.z + hz),
                            Triple(p.x + hx, p.y + hy, p.z + hz),
                            Triple(p.x - hx, p.y + hy, p.z + hz)
                        ).map { project(it.first, it.second, it.third) }

                        val col = parseSafeColor(p.colorHex, CyanBright)
                        if (!wireframe) {
                            faces.sortedBy { face -> face.sumOf { verts[it].third.toDouble() } / 4.0 }.forEach { f ->
                                val path = Path().apply {
                                    moveTo(verts[f[0]].first, verts[f[0]].second)
                                    lineTo(verts[f[1]].first, verts[f[1]].second)
                                    lineTo(verts[f[2]].first, verts[f[2]].second)
                                    lineTo(verts[f[3]].first, verts[f[3]].second)
                                    close()
                                }
                                drawPath(path, color = col.copy(alpha = 0.52f))
                            }
                        }
                        edges.forEach { (a, b) ->
                            drawLine(
                                color = if (wireframe) col else col.copy(alpha = 0.95f),
                                start = Offset(verts[a].first, verts[a].second),
                                end = Offset(verts[b].first, verts[b].second),
                                strokeWidth = if (wireframe) 2.6f else 2f
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                FilterChip(
                    selected = wireframe,
                    onClick = { wireframe = !wireframe },
                    label = { Text(if (wireframe) "Wireframe" else "Shaded Solid") }
                )
                Spacer(Modifier.weight(1f))
                OutlinedButton(onClick = { onCopyObj(buildObjString(spec)) }) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Export .OBJ")
                }
            }

            if (spec.summary.isNotBlank()) {
                Text(spec.summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun buildObjString(spec: Model3DSpec): String = buildString {
    appendLine("# ${spec.title} - Exported from Texpark AI")
    var vOffset = 1
    spec.primitives.forEach { p ->
        appendLine("o ${p.label.replace(" ", "_")}")
        val hx = p.sx * 0.5f
        val hy = p.sy * 0.5f
        val hz = p.sz * 0.5f
        val corners = listOf(
            Triple(p.x - hx, p.y - hy, p.z - hz),
            Triple(p.x + hx, p.y - hy, p.z - hz),
            Triple(p.x + hx, p.y + hy, p.z - hz),
            Triple(p.x - hx, p.y + hy, p.z - hz),
            Triple(p.x - hx, p.y - hy, p.z + hz),
            Triple(p.x + hx, p.y - hy, p.z + hz),
            Triple(p.x + hx, p.y + hy, p.z + hz),
            Triple(p.x - hx, p.y + hy, p.z + hz)
        )
        corners.forEach { (vx, vy, vz) -> appendLine("v $vx $vy $vz") }
        val o = vOffset
        appendLine("f $o ${o + 1} ${o + 2} ${o + 3}")
        appendLine("f ${o + 4} ${o + 5} ${o + 6} ${o + 7}")
        appendLine("f $o ${o + 1} ${o + 5} ${o + 4}")
        appendLine("f ${o + 2} ${o + 3} ${o + 7} ${o + 6}")
        vOffset += 8
    }
}
