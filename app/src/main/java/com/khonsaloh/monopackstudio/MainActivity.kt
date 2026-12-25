package com.khonsaloh.monopackstudio

import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.*
import android.graphics.drawable.Drawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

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
                        Text("${apps.size} apps detectadas en tu cajón", fontSize = 12.sp, color = Color.Gray)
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
            Spacer(modifier = Modifier.height(12.dp))
            Text("Contraste monocromo: ${"%.2f".format(contrast)}", color = Color.White, fontSize = 13.sp)
            Slider(value = contrast, onValueChange = { contrast = it }, valueRange = 0.8f..2.2f)

            Text("Tamaño del logo en círculo: ${(circleScale * 100).toInt()}%", color = Color.White, fontSize = 13.sp)
            Slider(value = circleScale, onValueChange = { circleScale = it }, valueRange = 0.50f..0.88f)

            Spacer(modifier = Modifier.height(8.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(apps, key = { "${it.packageName}/${it.activityName}" }) { app ->
                    val bmp = remember(app.packageName, contrast, circleScale) {
                        renderStyleBCircle(app.rawDrawable, 192, contrast, circleScale).asImageBitmap()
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

fun renderStyleBCircle(drawable: Drawable, size: Int, contrast: Float, scale: Float): Bitmap {
    val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(output)

    // 1. Círculo negro sólido #000000
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.BLACK
        style = Paint.Style.FILL
    }
    val radius = (size / 2f) - 4f
    canvas.drawCircle(size / 2f, size / 2f, radius, bgPaint)

    // 2. Renderizar icono original a Bitmap
    val innerSize = (size * scale).toInt().coerceAtLeast(32)
    val rawBmp = Bitmap.createBitmap(innerSize, innerSize, Bitmap.Config.ARGB_8888)
    val rawCanvas = Canvas(rawBmp)
    drawable.setBounds(0, 0, innerSize, innerSize)
    drawable.draw(rawCanvas)

    // 3. Recorte circular limpio + Escala de grises con contraste ajustable
    val clipped = Bitmap.createBitmap(innerSize, innerSize, Bitmap.Config.ARGB_8888)
    val clipCanvas = Canvas(clipped)
    val path = Path().apply {
        addCircle(innerSize / 2f, innerSize / 2f, (innerSize / 2f) - 2f, Path.Direction.CW)
    }
    clipCanvas.clipPath(path)

    val cm = ColorMatrix().apply { setSaturation(0f) }
    val translate = (-0.5f * contrast + 0.5f) * 255f
    val contrastMatrix = ColorMatrix(
        floatArrayOf(
            contrast, 0f, 0f, 0f, translate,
            0f, contrast, 0f, 0f, translate,
            0f, 0f, contrast, 0f, translate,
            0f, 0f, 0f, 1f, 0f
        )
    )
    cm.postConcat(contrastMatrix)

    val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        colorFilter = ColorMatrixColorFilter(cm)
    }
    clipCanvas.drawBitmap(rawBmp, 0f, 0f, iconPaint)

    val offset = (size - innerSize) / 2f
    canvas.drawBitmap(clipped, offset, offset, null)
    return output
}
