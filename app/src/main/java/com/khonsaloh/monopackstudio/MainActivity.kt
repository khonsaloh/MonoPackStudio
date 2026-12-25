package com.khonsaloh.monopackstudio

import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.*
import android.graphics.drawable.Drawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.*

data class AppIconItem(
    val label: String,
    val packageName: String,
    val activityName: String,
    val rawDrawable: Drawable
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF0E0E10)) {
                    StudioScreen()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioScreen() {
    val context = LocalContext.current
    var apps by remember { mutableStateOf<List<AppIconItem>>(emptyList()) }
    var contrast by remember { mutableFloatStateOf(1.35f) }
    var circleScale by remember { mutableFloatStateOf(0.72f) }
    var hue by remember { mutableFloatStateOf(210f) }
    var tintStrength by remember { mutableFloatStateOf(0f) } // 0f = Blanco y negro puro

    val activeTintColor = remember(hue, tintStrength) {
        if (tintStrength <= 0.02f) Color.White
        else Color.hsv(hue, tintStrength, 1f)
    }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) {
            loadLauncherApps(context.packageManager)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("MonoPack Studio", fontWeight = FontWeight.Bold)
                        Text("${apps.size} apps • ${if (tintStrength <= 0.02f) "Blanco y Negro" else "Tinte monocromo"}", fontSize = 12.sp, color = Color.Gray)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF16161A))
            )
        },
        containerColor = Color(0xFF0E0E10)
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            // Fila con Rueda de Color + Controles
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                ColorWheelPicker(
                    hue = hue,
                    saturation = tintStrength,
                    onColorChanged = { newHue, newSat ->
                        hue = newHue
                        tintStrength = newSat
                    },
                    modifier = Modifier.size(116.dp)
                )

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    // Botones rapidos de preset
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val presets = listOf(
                            Triple("B/N", 0f, 0f),
                            Triple("Azul", 210f, 0.55f),
                            Triple("Verde", 145f, 0.55f),
                            Triple("Ámbar", 38f, 0.65f),
                            Triple("Coral", 355f, 0.60f)
                        )
                        presets.forEach { (_, pHue, pSat) ->
                            val dotColor = if (pSat == 0f) Color.White else Color.hsv(pHue, pSat, 1f)
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                                    .border(
                                        width = if (abs(tintStrength - pSat) < 0.05f && (pSat == 0f || abs(hue - pHue) < 10f)) 2.dp else 0.dp,
                                        color = Color.White,
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        hue = pHue
                                        tintStrength = pSat
                                    }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Contraste: ${"%.2f".format(contrast)}", color = Color.White, fontSize = 12.sp)
                    Slider(
                        value = contrast,
                        onValueChange = { contrast = it },
                        valueRange = 0.8f..2.2f,
                        modifier = Modifier.height(28.dp)
                    )

                    Text("Tamaño logo: ${(circleScale * 100).toInt()}%", color = Color.White, fontSize = 12.sp)
                    Slider(
                        value = circleScale,
                        onValueChange = { circleScale = it },
                        valueRange = 0.50f..0.88f,
                        modifier = Modifier.height(28.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(apps, key = { "${it.packageName}/${it.activityName}" }) { app ->
                    val bmp = remember(app.packageName, contrast, circleScale, activeTintColor) {
                        renderStyleBCircle(app.rawDrawable, 192, contrast, circleScale, activeTintColor.toArgb()).asImageBitmap()
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Image(
                            bitmap = bmp,
                            contentDescription = app.label,
                            modifier = Modifier.size(60.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = app.label,
                            color = Color(0xFFD0D0D5),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ColorWheelPicker(
    hue: Float,
    saturation: Float,
    onColorChanged: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val sweepColors = remember {
        (0..360 step 15).map { Color.hsv(it.toFloat(), 1f, 1f) }
    }

    fun updateFromOffset(offset: Offset, width: Float, height: Float) {
        val cx = width / 2f
        val cy = height / 2f
        val dx = offset.x - cx
        val dy = offset.y - cy
        val radius = min(cx, cy)
        val dist = hypot(dx, dy).coerceAtMost(radius)
        val sat = (dist / radius).coerceIn(0f, 1f)
        var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
        if (angle < 0f) angle += 360f
        onColorChanged(angle, if (sat < 0.14f) 0f else sat)
    }

    Canvas(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    updateFromOffset(offset, size.width.toFloat(), size.height.toFloat())
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    updateFromOffset(change.position, size.width.toFloat(), size.height.toFloat())
                }
            }
    ) {
        val r = size.minDimension / 2f
        // Disco de matiz HSV
        drawCircle(brush = Brush.sweepGradient(sweepColors), radius = r)
        // Gradiente radial blanco en el centro (saturacion 0 = B/N puro)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White, Color.Transparent),
                center = center,
                radius = r
            ),
            radius = r
        )

        // Indicador de posicion actual
        val rad = Math.toRadians(hue.toDouble())
        val dist = saturation * r
        val ix = center.x + (cos(rad) * dist).toFloat()
        val iy = center.y + (sin(rad) * dist).toFloat()
        drawCircle(color = Color.Black, radius = 8.dp.toPx(), center = Offset(ix, iy))
        drawCircle(color = Color.White, radius = 6.dp.toPx(), center = Offset(ix, iy))
    }
}

fun loadLauncherApps(pm: PackageManager): List<AppIconItem> {
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val resolved = pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
    return resolved.map { ri ->
        AppIconItem(
            label = ri.loadLabel(pm).toString(),
            packageName = ri.activityInfo.packageName,
            activityName = ri.activityInfo.name,
            rawDrawable = ri.loadIcon(pm)
        )
    }.distinctBy { "${it.packageName}/${it.activityName}" }
     .sortedBy { it.label.lowercase() }
}

fun renderStyleBCircle(drawable: Drawable, size: Int, contrast: Float, scale: Float, tintColor: Int): Bitmap {
    val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(output)

    // 1. Círculo negro sólido #000000
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.BLACK
        style = Paint.Style.FILL
    }
    val radius = (size / 2f) - 4f
    canvas.drawCircle(size / 2f, size / 2f, radius, bgPaint)

    // 2. Renderizar icono original
    val innerSize = (size * scale).toInt().coerceAtLeast(32)
    val rawBmp = Bitmap.createBitmap(innerSize, innerSize, Bitmap.Config.ARGB_8888)
    val rawCanvas = Canvas(rawBmp)
    drawable.setBounds(0, 0, innerSize, innerSize)
    drawable.draw(rawCanvas)

    // 3. Recorte circular + Escala de grises con contraste + Tinte de color elegido
    val clipped = Bitmap.createBitmap(innerSize, innerSize, Bitmap.Config.ARGB_8888)
    val clipCanvas = Canvas(clipped)
    val path = Path().apply {
        addCircle(innerSize / 2f, innerSize / 2f, (innerSize / 2f) - 2f, Path.Direction.CW)
    }
    clipCanvas.clipPath(path)

    val rFactor = android.graphics.Color.red(tintColor) / 255f
    val gFactor = android.graphics.Color.green(tintColor) / 255f
    val bFactor = android.graphics.Color.blue(tintColor) / 255f

    val cm = ColorMatrix().apply { setSaturation(0f) }
    val translate = (-0.5f * contrast + 0.5f) * 255f
    val contrastAndTint = ColorMatrix(
        floatArrayOf(
            contrast * rFactor, 0f, 0f, 0f, translate * rFactor,
            0f, contrast * gFactor, 0f, 0f, translate * gFactor,
            0f, 0f, contrast * bFactor, 0f, translate * bFactor,
            0f, 0f, 0f, 1f, 0f
        )
    )
    cm.postConcat(contrastAndTint)

    val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        colorFilter = ColorMatrixColorFilter(cm)
    }
    clipCanvas.drawBitmap(rawBmp, 0f, 0f, iconPaint)

    val offset = (size - innerSize) / 2f
    canvas.drawBitmap(clipped, offset, offset, null)
    return output
}
