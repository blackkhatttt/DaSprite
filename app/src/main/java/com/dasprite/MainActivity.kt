package com.dasprite

import android.content.ContentValues
import android.graphics.Bitmap
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.floor

private val Bg = Color(0xFF10131A)
private val Panel = Color(0xFF1A202B)
private val Accent = Color(0xFF9B86FF)
private val TextMain = Color(0xFFF0F2F8)
private val TextMuted = Color(0xFF98A2B3)
private val CanvasSizes = listOf(16, 32, 64, 128)

private enum class DrawTool { PENCIL, ERASER, FILL }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { DaSpriteEditor() }
    }
}

@Composable
private fun DaSpriteEditor() {
    val context = LocalContext.current
    var gridSize by remember { mutableIntStateOf(32) }
    val pixels = remember(gridSize) {
        mutableStateListOf<Int>().apply { repeat(gridSize * gridSize) { add(0) } }
    }
    val undoStack = remember(gridSize) { mutableStateListOf<List<Int>>() }
    var activeColor by remember { mutableIntStateOf(0xFF171923.toInt()) }
    var activeTool by remember { mutableStateOf(DrawTool.PENCIL) }
    var gridVisible by remember { mutableStateOf(true) }

    fun saveUndo() {
        undoStack.add(pixels.toList())
        if (undoStack.size > 30) undoStack.removeAt(0)
    }

    fun paintAt(x: Float, y: Float, width: Float, height: Float) {
        if (width <= 0f || height <= 0f) return
        val col = floor((x / width) * gridSize).toInt().coerceIn(0, gridSize - 1)
        val row = floor((y / height) * gridSize).toInt().coerceIn(0, gridSize - 1)
        val index = row * gridSize + col

        when (activeTool) {
            DrawTool.PENCIL -> pixels[index] = activeColor
            DrawTool.ERASER -> pixels[index] = 0
            DrawTool.FILL -> {
                val target = pixels[index]
                if (target == activeColor) return
                val queue = ArrayDeque<Int>()
                val visited = BooleanArray(gridSize * gridSize)
                queue.add(index)
                while (queue.isNotEmpty()) {
                    val current = queue.removeFirst()
                    if (current !in pixels.indices || visited[current] || pixels[current] != target) continue
                    visited[current] = true
                    pixels[current] = activeColor
                    val cx = current % gridSize
                    val cy = current / gridSize
                    if (cx > 0) queue.add(current - 1)
                    if (cx < gridSize - 1) queue.add(current + 1)
                    if (cy > 0) queue.add(current - gridSize)
                    if (cy < gridSize - 1) queue.add(current + gridSize)
                }
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().background(Bg).padding(horizontal = 12.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text("DaSprite", color = TextMain, fontSize = 25.sp, fontWeight = FontWeight.Black)
                Text("PIXEL ART STUDIO  •  0.2.0", color = TextMuted, fontSize = 9.sp, letterSpacing = 1.5.sp)
            }
            TextButton(enabled = undoStack.isNotEmpty(), onClick = {
                val previous = undoStack.removeAt(undoStack.lastIndex)
                previous.forEachIndexed { i, value -> pixels[i] = value }
            }) { Text("↶ DESHACER", color = TextMain, fontSize = 11.sp) }
            TextButton(onClick = {
                saveUndo()
                pixels.indices.forEach { pixels[it] = 0 }
            }) { Text("LIMPIAR", color = Color(0xFFFF8B9A), fontSize = 11.sp) }
        }

        Column(
            modifier = Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(13.dp)).padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("TAMAÑO DEL LIENZO", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CanvasSizes.forEach { dimension ->
                    FilterChip(
                        modifier = Modifier.weight(1f),
                        selected = gridSize == dimension,
                        onClick = { if (gridSize != dimension) gridSize = dimension },
                        label = {
                            Text(
                                dimension.toString(),
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                fontSize = 11.sp
                            )
                        },
                        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 0.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Accent,
                            selectedLabelColor = Color.White,
                            containerColor = Bg,
                            labelColor = TextMain
                        )
                    )
                }
            }
            Text(
                "Cambiar la resolución crea un lienzo nuevo.",
                color = TextMuted,
                fontSize = 9.sp
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DrawTool.entries.forEach { tool ->
                val label = when (tool) {
                    DrawTool.PENCIL -> "✎  Lápiz"
                    DrawTool.ERASER -> "⌫  Borrador"
                    DrawTool.FILL -> "▧  Relleno"
                }
                FilterChip(
                    selected = activeTool == tool,
                    onClick = { activeTool = tool },
                    label = { Text(label, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Accent,
                        selectedLabelColor = Color.White,
                        containerColor = Panel,
                        labelColor = TextMain
                    )
                )
            }
            FilterChip(
                selected = gridVisible,
                onClick = { gridVisible = !gridVisible },
                label = { Text(if (gridVisible) "Cuadrícula ON" else "Cuadrícula OFF", fontSize = 12.sp) }
            )
        }

        Box(
            modifier = Modifier.weight(1f).fillMaxWidth()
                .background(Panel, RoundedCornerShape(18.dp)).padding(10.dp),
            contentAlignment = Alignment.Center
        ) {
            BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                val canvasSide = minOf(maxWidth, maxHeight)
                Canvas(
                    modifier = Modifier.size(canvasSide).border(1.dp, Color(0xFF4A5362))
                        .pointerInput(activeTool, activeColor, gridSize) {
                            detectTapGestures { point ->
                                saveUndo()
                                paintAt(point.x, point.y, size.width.toFloat(), size.height.toFloat())
                            }
                        }
                        .pointerInput(activeTool, activeColor, gridSize) {
                            detectDragGestures(
                                onDragStart = { point ->
                                    saveUndo()
                                    paintAt(point.x, point.y, size.width.toFloat(), size.height.toFloat())
                                },
                                onDrag = { change, _ ->
                                    paintAt(change.position.x, change.position.y, size.width.toFloat(), size.height.toFloat())
                                }
                            )
                        }
                ) {
                    val cellW = size.width / gridSize
                    val cellH = size.height / gridSize
                    val checkerSize = (gridSize / 8).coerceAtLeast(1)
                    for (y in 0 until gridSize) for (x in 0 until gridSize) {
                        val checker = if ((x / checkerSize + y / checkerSize) % 2 == 0) Color(0xFF343C49) else Color(0xFF29313D)
                        drawRect(checker, Offset(x * cellW, y * cellH), Size(cellW, cellH))
                    }
                    pixels.forEachIndexed { index, argb ->
                        if (argb != 0) {
                            val x = index % gridSize
                            val y = index / gridSize
                            drawRect(Color(argb), Offset(x * cellW, y * cellH), Size(cellW, cellH))
                        }
                    }
                    if (gridVisible) {
                        val gridColor = Color.White.copy(alpha = if (gridSize >= 64) 0.07f else 0.11f)
                        for (i in 0..gridSize) {
                            drawLine(gridColor, Offset(i * cellW, 0f), Offset(i * cellW, size.height), 0.6f)
                            drawLine(gridColor, Offset(0f, i * cellH), Offset(size.width, i * cellH), 0.6f)
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(16.dp)).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("PALETA", color = TextMain, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Spacer(Modifier.weight(1f))
                Text("$gridSize × $gridSize px", color = TextMuted, fontSize = 11.sp)
            }
            val palette = listOf(
                0xFF171923.toInt(), 0xFFFFFFFF.toInt(), 0xFFEF476F.toInt(),
                0xFFFF9F1C.toInt(), 0xFFFFD166.toInt(), 0xFF06D6A0.toInt(),
                0xFF118AB2.toInt(), 0xFF4361EE.toInt(), 0xFF8B5CF6.toInt(),
                0xFFB8C0CC.toInt(), 0xFF795548.toInt(), 0xFF72A1FF.toInt()
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                palette.forEach { color ->
                    Box(
                        modifier = Modifier.size(31.dp).background(Color(color), CircleShape)
                            .border(
                                if (activeColor == color) 3.dp else 1.dp,
                                if (activeColor == color) Accent else Color(0xFF566070),
                                CircleShape
                            )
                            .pointerInput(color) { detectTapGestures { activeColor = color } }
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Color activo", color = TextMuted, fontSize = 10.sp)
                    Text("#%06X".format(0xFFFFFF and activeColor), color = TextMain, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = { exportPng(context, pixels.toIntArray(), gridSize) },
                    colors = ButtonDefaults.buttonColors(containerColor = Accent),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 9.dp)
                ) { Text("Exportar PNG", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
            }
        }
    }
}

private fun exportPng(context: android.content.Context, pixels: IntArray, gridSize: Int) {
    val bitmap = Bitmap.createBitmap(gridSize, gridSize, Bitmap.Config.ARGB_8888)
    bitmap.setPixels(pixels, 0, gridSize, 0, 0, gridSize, gridSize)
    val name = "DaSprite_${gridSize}x${gridSize}_" + System.currentTimeMillis() + ".png"
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, name)
        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
        put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/DaSprite")
        put(MediaStore.Images.Media.IS_PENDING, 1)
    }
    val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
    if (uri != null) {
        val saved = context.contentResolver.openOutputStream(uri)?.use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        } ?: false
        if (saved) {
            val completed = ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }
            context.contentResolver.update(uri, completed, null, null)
            Toast.makeText(context, "PNG guardado en Pictures/DaSprite", Toast.LENGTH_SHORT).show()
        } else {
            context.contentResolver.delete(uri, null, null)
            Toast.makeText(context, "No se pudo escribir el PNG", Toast.LENGTH_SHORT).show()
        }
    } else {
        Toast.makeText(context, "No se pudo exportar el PNG", Toast.LENGTH_SHORT).show()
    }
    bitmap.recycle()
}
