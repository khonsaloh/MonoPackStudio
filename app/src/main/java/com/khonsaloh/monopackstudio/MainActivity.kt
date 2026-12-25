package com.khonsaloh.monopackstudio

import android.Manifest
import android.annotation.SuppressLint
import android.app.WallpaperManager
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import android.net.Uri
import java.net.URL
import org.json.JSONArray
import org.json.JSONObject
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.*
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.android.apksig.ApkSigner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.PrivateKey
import java.security.cert.X509Certificate
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlin.math.*

enum class IconShapeType(val label: String) {
    CIRCLE("Círculo"),
    ROUNDED("Cuadrado"),
    SQUIRCLE("Squircle"),
    TEARDROP("Gota"),
    HEXAGON("Hexágono"),
    NONE("Sin fondo")
}

data class AppIconItem(
    val label: String,
    val packageName: String,
    val activityName: String,
    val baseBitmap: Bitmap,
    val previewImageBitmap: ImageBitmap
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

fun buildAndroidShapePath(shape: IconShapeType, size: Float, inset: Float = 2f): Path {
    val path = Path()
    val left = inset
    val top = inset
    val right = size - inset
    val bottom = size - inset
    val w = right - left
    val h = bottom - top
    val cx = size / 2f
    val cy = size / 2f

    when (shape) {
        IconShapeType.CIRCLE, IconShapeType.NONE -> {
            path.addCircle(cx, cy, w / 2f, Path.Direction.CW)
        }
        IconShapeType.ROUNDED -> {
            val r = w * 0.14f
            path.addRoundRect(RectF(left, top, right, bottom), r, r, Path.Direction.CW)
        }
        IconShapeType.SQUIRCLE -> {
            val rx = w / 2f
            val ry = h / 2f
            val n = 2.65
            val steps = 72
            for (i in 0..steps) {
                val theta = (2.0 * PI * i) / steps
                val cosT = cos(theta)
                val sinT = sin(theta)
                val x = cx + rx * (sign(cosT) * abs(cosT).pow(2.0 / n)).toFloat()
                val y = cy + ry * (sign(sinT) * abs(sinT).pow(2.0 / n)).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
        }
        IconShapeType.TEARDROP -> {
            val r = w / 2f
            val tip = w * 0.14f
            val radii = floatArrayOf(r, r, r, r, tip, tip, r, r)
            path.addRoundRect(RectF(left, top, right, bottom), radii, Path.Direction.CW)
        }
        IconShapeType.HEXAGON -> {
            val r = w / 2f
            for (i in 0 until 6) {
                val angle = Math.toRadians((60.0 * i) - 90.0)
                val x = cx + (r * cos(angle)).toFloat()
                val y = cy + (r * sin(angle)).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
        }
    }
    return path
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("monopack_prefs", Context.MODE_PRIVATE) }

    var apps by remember { mutableStateOf<List<AppIconItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var contrast by remember { mutableFloatStateOf(prefs.getFloat("contrast", 1.35f)) }
    var circleScale by remember { mutableFloatStateOf(prefs.getFloat("circleScale", 0.72f)) }
    var hue by remember { mutableFloatStateOf(prefs.getFloat("hue", 210f)) }
    var tintStrength by remember { mutableFloatStateOf(prefs.getFloat("tintStrength", 0f)) }
    var selectedShape by remember {
        val savedName = prefs.getString("shape", IconShapeType.CIRCLE.name) ?: IconShapeType.CIRCLE.name
        mutableStateOf(runCatching { IconShapeType.valueOf(savedName) }.getOrDefault(IconShapeType.CIRCLE))
    }
    var inverted by remember { mutableStateOf(prefs.getBoolean("inverted", false)) }
    var isExporting by remember { mutableStateOf(false) }
    var showWebDialog by remember { mutableStateOf(false) }
    var exportStatus by remember { mutableStateOf("") }

    LaunchedEffect(contrast, circleScale, hue, tintStrength, selectedShape) {
        prefs.edit()
            .putFloat("contrast", contrast)
            .putFloat("circleScale", circleScale)
            .putFloat("hue", hue)
            .putFloat("tintStrength", tintStrength)
            .putString("shape", selectedShape.name)
            .putBoolean("inverted", inverted)
            .apply()
    }

    val activeTintColor = remember(hue, tintStrength) {
        if (tintStrength <= 0.02f) Color.White
        else Color.hsv(hue, tintStrength, 1f)
    }

    val gpuColorFilter = remember(contrast, activeTintColor, inverted) {
        val lumR = 0.2126f
        val lumG = 0.7152f
        val lumB = 0.0722f
        val m = if (inverted) {
            val invC = -contrast
            val invT = (0.5f * contrast + 0.5f) * 255f
            floatArrayOf(
                lumR * invC, lumG * invC, lumB * invC, 0f, invT,
                lumR * invC, lumG * invC, lumB * invC, 0f, invT,
                lumR * invC, lumG * invC, lumB * invC, 0f, invT,
                0f, 0f, 0f, 1f, 0f
            )
        } else {
            val tintArgb = activeTintColor.toArgb()
            val rFactor = android.graphics.Color.red(tintArgb) / 255f
            val gFactor = android.graphics.Color.green(tintArgb) / 255f
            val bFactor = android.graphics.Color.blue(tintArgb) / 255f
            val translate = (-0.5f * contrast + 0.5f) * 255f
            floatArrayOf(
                lumR * contrast * rFactor, lumG * contrast * rFactor, lumB * contrast * rFactor, 0f, translate * rFactor,
                lumR * contrast * gFactor, lumG * contrast * gFactor, lumB * contrast * gFactor, 0f, translate * gFactor,
                lumR * contrast * bFactor, lumG * contrast * bFactor, lumB * contrast * bFactor, 0f, translate * bFactor,
                0f, 0f, 0f, 1f, 0f
            )
        }
        ColorFilter.colorMatrix(androidx.compose.ui.graphics.ColorMatrix(m))
    }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.Default) {
            loadAndPreRenderApps(context.packageManager)
        }
        isLoading = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("MonoPack Studio", fontWeight = FontWeight.Bold)
                        Text(
                            if (isLoading) "Cargando iconos..." else "${apps.size} apps • ${selectedShape.label}",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                    }
                },
                actions = {
                    OutlinedButton(
                        onClick = { showWebDialog = true },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier.padding(end = 6.dp).height(36.dp)
                    ) {
                        Text("+ Web", fontSize = 12.sp, color = Color.White)
                    }
                    Button(
                        onClick = {
                            if (!isExporting && apps.isNotEmpty()) {
                                isExporting = true
                                scope.launch {
                                    try {
                                        val apkFile = exportAndSignIconPack(
                                            context = context,
                                            apps = apps,
                                            contrast = contrast,
                                            scale = circleScale,
                                            tintColor = activeTintColor.toArgb(),
                                            shape = selectedShape,
                                            inverted = inverted,
                                            onProgress = { msg -> exportStatus = msg }
                                        )
                                        isExporting = false
                                        exportStatus = ""
                                        installApk(context, apkFile)
                                    } catch (e: Exception) {
                                        isExporting = false
                                        exportStatus = ""
                                        Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                                    }
                                }
                            }
                        },
                        enabled = !isExporting && apps.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text(if (isExporting) "Creando..." else "Instalar Pack", fontWeight = FontWeight.Bold, fontSize = 13.sp)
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
            if (isExporting && exportStatus.isNotEmpty()) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), color = Color.White)
                Text(exportStatus, color = Color.LightGray, fontSize = 12.sp, modifier = Modifier.padding(vertical = 4.dp))
            }

            Spacer(modifier = Modifier.height(8.dp))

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
                    modifier = Modifier.size(108.dp)
                )

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val imagePickerLauncher = rememberLauncherForActivityResult(
                            ActivityResultContracts.GetContent()
                        ) { uri ->
                            if (uri != null) {
                                val extracted = extractColorFromUri(context, uri)
                                if (extracted != null) {
                                    hue = extracted.first
                                    tintStrength = extracted.second
                                    Toast.makeText(context, "Color extraído de la imagen", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }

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
                                    .size(23.dp)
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

                        OutlinedButton(
                            onClick = {
                                val extracted = extractSystemWallpaperColors(context)
                                if (extracted != null) {
                                    hue = extracted.first
                                    tintStrength = extracted.second
                                    Toast.makeText(context, "Color extraído del fondo", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "Elige tu imagen de fondo...", Toast.LENGTH_SHORT).show()
                                    imagePickerLauncher.launch("image/*")
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            modifier = Modifier.height(25.dp)
                        ) {
                            Text("Fondo", fontSize = 11.sp, color = Color.White)
                        }

                        OutlinedButton(
                            onClick = { inverted = !inverted },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (inverted) Color.White else Color.Transparent,
                                contentColor = if (inverted) Color.Black else Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            modifier = Modifier.height(25.dp)
                        ) {
                            Text("Inv", fontSize = 11.sp, fontWeight = if (inverted) FontWeight.Bold else FontWeight.Normal)
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Contraste: ${"%.2f".format(contrast)}", color = Color.White, fontSize = 12.sp)
                    Slider(value = contrast, onValueChange = { contrast = it }, valueRange = 0.8f..2.2f, modifier = Modifier.height(26.dp))

                    Text("Tamaño logo: ${(circleScale * 100).toInt()}%", color = Color.White, fontSize = 12.sp)
                    Slider(value = circleScale, onValueChange = { circleScale = it }, valueRange = 0.45f..1.00f, modifier = Modifier.height(26.dp))
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Selector horizontal de formas (Circulo, Cuadrado, Squircle, Gota, Hexagono, Sin fondo)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                IconShapeType.entries.forEach { shapeItem ->
                    FilterChip(
                        selected = selectedShape == shapeItem,
                        onClick = { selectedShape = shapeItem },
                        label = { Text(shapeItem.label, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color.White,
                            selectedLabelColor = Color.Black,
                            containerColor = Color(0xFF1C1C22),
                            labelColor = Color.LightGray
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (showWebDialog) {
                WebShortcutDialog(
                    contrast = contrast,
                    scale = circleScale,
                    tintColor = activeTintColor.toArgb(),
                    shape = selectedShape,
                    inverted = inverted,
                    onDismiss = { showWebDialog = false }
                )
            }

            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color.White)
                }
            } else {
                val logoBoxSize = (60f * circleScale).dp
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(
                        items = apps,
                        key = { "${it.packageName}/${it.activityName}" },
                        contentType = { "app_icon" }
                    ) { app ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            val itemComposeShape = remember(selectedShape) {
                                GenericShape { size, _ ->
                                    addPath(buildAndroidShapePath(selectedShape, size.minDimension, 1f).asComposePath())
                                }
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(itemComposeShape)
                                    .background(when { selectedShape == IconShapeType.NONE -> Color.Transparent; inverted -> activeTintColor; else -> Color.Black })
                            ) {
                                Image(
                                    bitmap = app.previewImageBitmap,
                                    contentDescription = app.label,
                                    colorFilter = gpuColorFilter,
                                    modifier = Modifier
                                        .size(logoBoxSize)
                                        .clip(itemComposeShape)
                                )
                            }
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
}

fun loadAndPreRenderApps(pm: PackageManager): List<AppIconItem> {
    val baseSize = 192
    val itemsMap = LinkedHashMap<String, Triple<String, String, Drawable>>()

    // 1. Actividades estándar con CATEGORY_LAUNCHER
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    for (ri in pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)) {
        val pkg = ri.activityInfo.packageName
        val act = ri.activityInfo.name
        itemsMap["$pkg/$act"] = Triple(ri.loadLabel(pm).toString(), pkg, ri.loadIcon(pm))
    }

    // 2. WebAPKs (PWAs de Brave/Chrome/Edge) y paquetes lanzables adicionales
    for (appInfo in pm.getInstalledApplications(PackageManager.MATCH_ALL)) {
        val pkg = appInfo.packageName
        if (itemsMap.keys.any { it.startsWith("$pkg/") }) continue
        val launchIntent = pm.getLaunchIntentForPackage(pkg) ?: continue
        val comp = launchIntent.component ?: continue
        val label = pm.getApplicationLabel(appInfo).toString()
        val drawable = runCatching { pm.getActivityIcon(comp) }.getOrElse { pm.getApplicationIcon(appInfo) }
        itemsMap["${comp.packageName}/${comp.className}"] = Triple(label, comp.packageName, drawable)
    }

    return itemsMap.entries
        .sortedBy { it.value.first.lowercase() }
        .map { (key, triple) ->
            val (label, pkg, drawable) = triple
            val act = key.substringAfter("/")
            val bmp = Bitmap.createBitmap(baseSize, baseSize, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            drawable.setBounds(0, 0, baseSize, baseSize)
            drawable.draw(canvas)

            AppIconItem(
                label = label,
                packageName = pkg,
                activityName = act,
                baseBitmap = bmp,
                previewImageBitmap = bmp.asImageBitmap()
            )
        }
}

fun buildTintPaint(contrast: Float, tintColor: Int, inverted: Boolean): Paint {
    val cm = ColorMatrix().apply { setSaturation(0f) }
    val matrix = if (inverted) {
        val invC = -contrast
        val invT = (0.5f * contrast + 0.5f) * 255f
        ColorMatrix(
            floatArrayOf(
                invC, 0f, 0f, 0f, invT,
                0f, invC, 0f, 0f, invT,
                0f, 0f, invC, 0f, invT,
                0f, 0f, 0f, 1f, 0f
            )
        )
    } else {
        val rFactor = android.graphics.Color.red(tintColor) / 255f
        val gFactor = android.graphics.Color.green(tintColor) / 255f
        val bFactor = android.graphics.Color.blue(tintColor) / 255f
        val translate = (-0.5f * contrast + 0.5f) * 255f
        ColorMatrix(
            floatArrayOf(
                contrast * rFactor, 0f, 0f, 0f, translate * rFactor,
                0f, contrast * gFactor, 0f, 0f, translate * gFactor,
                0f, 0f, contrast * bFactor, 0f, translate * bFactor,
                0f, 0f, 0f, 1f, 0f
            )
        )
    }
    cm.postConcat(matrix)
    return Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        colorFilter = ColorMatrixColorFilter(cm)
    }
}

fun drawIntoReusableCanvas(
    reusableBitmap: Bitmap,
    canvas: Canvas,
    baseBitmap: Bitmap,
    scale: Float,
    shape: IconShapeType,
    outerPath: Path,
    innerClipPath: Path,
    bgPaint: Paint,
    iconPaint: Paint
) {
    val size = reusableBitmap.width
    reusableBitmap.eraseColor(android.graphics.Color.TRANSPARENT)

    if (shape != IconShapeType.NONE) {
        canvas.drawPath(outerPath, bgPaint)
    }

    val saveCount = canvas.save()
    val innerSize = (size * scale).toInt().coerceAtLeast(32)
    val offset = (size - innerSize) / 2f
    if (shape != IconShapeType.NONE) {
        canvas.clipPath(innerClipPath)
    }
    canvas.translate(offset, offset)
    val logoShapeClip = buildAndroidShapePath(shape, innerSize.toFloat(), 1f)
    canvas.clipPath(logoShapeClip)
    val dstRect = RectF(0f, 0f, innerSize.toFloat(), innerSize.toFloat())
    canvas.drawBitmap(baseBitmap, null, dstRect, iconPaint)
    canvas.restoreToCount(saveCount)
}

suspend fun exportAndSignIconPack(
    context: Context,
    apps: List<AppIconItem>,
    contrast: Float,
    scale: Float,
    tintColor: Int,
    shape: IconShapeType,
    inverted: Boolean,
    onProgress: (String) -> Unit
): File = withContext(Dispatchers.Default) {
    val maxSlots = min(apps.size, 250)
    val slotPngs = HashMap<String, ByteArray>(maxSlots)
    val appFilterSb = StringBuilder("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n<resources>\n")

    val sharedBmp = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888)
    val sharedCanvas = Canvas(sharedBmp)
    val outerPath = buildAndroidShapePath(shape, 256f, 4f)
    val innerClipPath = buildAndroidShapePath(shape, 256f, 10f)
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (inverted) tintColor else android.graphics.Color.BLACK
        style = Paint.Style.FILL
    }
    val iconPaint = buildTintPaint(contrast, tintColor, inverted)
    val baos = ByteArrayOutputStream(16384)

    var launcherBytes = ByteArray(0)

    try {
        for (i in 0 until maxSlots) {
            val app = apps[i]
            if (i % 25 == 0) {
                withContext(Dispatchers.Main) { onProgress("Renderizando icono ${i + 1} de $maxSlots...") }
            }
            val slotName = "ic_slot_%03d".format(i)
            drawIntoReusableCanvas(sharedBmp, sharedCanvas, app.baseBitmap, scale, shape, outerPath, innerClipPath, bgPaint, iconPaint)
            baos.reset()
            sharedBmp.compress(Bitmap.CompressFormat.PNG, 100, baos)
            val pngBytes = baos.toByteArray()
            slotPngs["$slotName.png"] = pngBytes
            if (i == 0) launcherBytes = pngBytes

            appFilterSb.append("    <item component=\"ComponentInfo{${app.packageName}/${app.activityName}}\" drawable=\"$slotName\" />\n")
            appFilterSb.append("    <item package=\"${app.packageName}\" drawable=\"$slotName\" />\n")
        }
    } finally {
        sharedBmp.recycle()
    }
    appFilterSb.append("</resources>\n")

    withContext(Dispatchers.Main) { onProgress("Empaquetando y alineando APK...") }
    val unsignedApk = File(context.cacheDir, "unsigned_pack.apk")
    val signedApk = File(context.cacheDir, "MonoPackIcons.apk")

    class CountingOut(val out: java.io.OutputStream) : java.io.OutputStream() {
        var count = 0L
        override fun write(b: Int) { out.write(b); count++ }
        override fun write(b: ByteArray, off: Int, len: Int) { out.write(b, off, len); count += len }
    }

    val cout = CountingOut(FileOutputStream(unsignedApk))
    ZipInputStream(context.assets.open("base_pack.apk")).use { zis ->
        ZipOutputStream(cout).use { zos ->
            var entry: ZipEntry? = zis.nextEntry
            while (entry != null) {
                val name = entry.name
                val fileName = name.substringAfterLast("/")
                val content: ByteArray? = when {
                    name == "assets/appfilter.xml" -> appFilterSb.toString().toByteArray(Charsets.UTF_8)
                    fileName == "ic_launcher.png" -> launcherBytes
                    slotPngs.containsKey(fileName) -> slotPngs[fileName]
                    else -> zis.readBytes()
                }
                if (content != null) {
                    val outEntry = ZipEntry(name)
                    val nameBytes = name.toByteArray(Charsets.UTF_8)
                    outEntry.method = ZipEntry.STORED
                    outEntry.size = content.size.toLong()
                    outEntry.compressedSize = content.size.toLong()
                    outEntry.crc = CRC32().apply { update(content) }.value

                    val headerLen = 30L + nameBytes.size
                    val mod = ((cout.count + headerLen) % 4L).toInt()
                    val pad = if (mod == 0) 0 else (4 - mod)
                    if (pad > 0) {
                        outEntry.extra = ByteArray(pad)
                    }
                    zos.putNextEntry(outEntry)
                    zos.write(content)
                    zos.closeEntry()
                }
                entry = zis.nextEntry
            }
        }
    }

    withContext(Dispatchers.Main) { onProgress("Firmando APK...") }
    val signerConfig = getOrCreateSignerConfig(context)
    val signer = ApkSigner.Builder(listOf(signerConfig))
        .setInputApk(unsignedApk)
        .setOutputApk(signedApk)
        .setV1SigningEnabled(true)
        .setV2SigningEnabled(true)
        .setV3SigningEnabled(false)
        .build()
    signer.sign()

    try {
        val dlDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        signedApk.copyTo(File(dlDir, "MonoPackIcons.apk"), overwrite = true)
    } catch (_: Exception) {}

    updateAllPinnedWebShortcuts(context, contrast, scale, tintColor, shape, inverted)

    signedApk
}

fun getOrCreateSignerConfig(context: Context): ApkSigner.SignerConfig {
    val ksFile = File(context.filesDir, "monopack_key.p12")
    val pass = "monopack".toCharArray()
    val alias = "monopack"
    val ks = KeyStore.getInstance("PKCS12")

    if (!ksFile.exists()) {
        val kpg = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }
        val kp = kpg.generateKeyPair()
        val cert = SelfSignedCertGenerator.generate(kp)
        ks.load(null, pass)
        ks.setKeyEntry(alias, kp.private, pass, arrayOf(cert))
        FileOutputStream(ksFile).use { ks.store(it, pass) }
    } else {
        ksFile.inputStream().use { ks.load(it, pass) }
    }
    val privKey = ks.getKey(alias, pass) as PrivateKey
    val cert = ks.getCertificate(alias) as X509Certificate
    return ApkSigner.SignerConfig.Builder("CERT", privKey, listOf(cert)).build()
}

fun installApk(context: Context, apkFile: File) {
    val uri = FileProvider.getUriForFile(context, "com.khonsaloh.monopackstudio.fileprovider", apkFile)
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "application/vnd.android.package-archive")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
}

@Composable
fun ColorWheelPicker(
    hue: Float,
    saturation: Float,
    onColorChanged: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val sweepColors = remember { (0..360 step 15).map { Color.hsv(it.toFloat(), 1f, 1f) } }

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
                detectTapGestures { offset -> updateFromOffset(offset, size.width.toFloat(), size.height.toFloat()) }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    updateFromOffset(change.position, size.width.toFloat(), size.height.toFloat())
                }
            }
    ) {
        val r = size.minDimension / 2f
        drawCircle(brush = Brush.sweepGradient(sweepColors), radius = r)
        drawCircle(
            brush = Brush.radialGradient(colors = listOf(Color.White, Color.Transparent), center = center, radius = r),
            radius = r
        )
        val rad = Math.toRadians(hue.toDouble())
        val dist = saturation * r
        val ix = center.x + (cos(rad) * dist).toFloat()
        val iy = center.y + (sin(rad) * dist).toFloat()
        drawCircle(color = Color.Black, radius = 8.dp.toPx(), center = Offset(ix, iy))
        drawCircle(color = Color.White, radius = 6.dp.toPx(), center = Offset(ix, iy))
    }
}

fun extractSystemWallpaperColors(context: Context): Pair<Float, Float>? {
    return try {
        val wm = WallpaperManager.getInstance(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            val colors = wm.getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
            if (colors != null) {
                val candidates = listOfNotNull(colors.primaryColor, colors.secondaryColor, colors.tertiaryColor)
                val hsv = FloatArray(3)
                var bestPair: Pair<Float, Float>? = null
                var bestSat = -1f
                for (c in candidates) {
                    android.graphics.Color.colorToHSV(c.toArgb(), hsv)
                    if (hsv[1] > bestSat && hsv[2] > 0.15f) {
                        bestSat = hsv[1]
                        bestPair = Pair(hsv[0], hsv[1].coerceIn(0.35f, 0.78f))
                    }
                }
                if (bestPair != null && bestSat >= 0.12f) return bestPair
            }
        }
        null
    } catch (_: Exception) {
        null
    }
}

fun extractColorFromUri(context: Context, uri: android.net.Uri): Pair<Float, Float>? {
    return try {
        val opts = BitmapFactory.Options().apply { inSampleSize = 16 }
        val bmp = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, opts)
        } ?: return null

        val hsv = FloatArray(3)
        var bestHue = 210f
        var bestSat = 0f
        var bestScore = -1f
        val sectorWeights = FloatArray(36)
        val sectorSatSum = FloatArray(36)
        val sectorCount = IntArray(36)

        val stepX = max(1, bmp.width / 64)
        val stepY = max(1, bmp.height / 64)
        for (y in 0 until bmp.height step stepY) {
            for (x in 0 until bmp.width step stepX) {
                android.graphics.Color.colorToHSV(bmp.getPixel(x, y), hsv)
                if (hsv[2] < 0.12f || hsv[1] < 0.12f) continue
                val sector = ((hsv[0] / 10f).toInt()) % 36
                sectorWeights[sector] += hsv[1] * hsv[2]
                sectorSatSum[sector] += hsv[1]
                sectorCount[sector]++
            }
        }
        bmp.recycle()

        for (i in 0 until 36) {
            if (sectorWeights[i] > bestScore && sectorCount[i] > 0) {
                bestScore = sectorWeights[i]
                bestHue = i * 10f + 5f
                bestSat = (sectorSatSum[i] / sectorCount[i]).coerceIn(0.35f, 0.78f)
            }
        }
        if (bestScore <= 0f) Pair(0f, 0f) else Pair(bestHue, bestSat)
    } catch (_: Exception) {
        null
    }
}

@Composable
fun WebShortcutDialog(
    contrast: Float,
    scale: Float,
    tintColor: Int,
    shape: IconShapeType,
    inverted: Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("https://") }
    var working by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!working) onDismiss() },
        title = { Text("Acceso directo web tematizado", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Nombre (ej. Skyscanner)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("URL (ej. https://skyscanner.es)") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanUrl = if (url.startsWith("http://") || url.startsWith("https://")) url.trim() else "https://${url.trim()}"
                    val cleanTitle = title.trim().ifEmpty { Uri.parse(cleanUrl).host ?: "Web" }
                    working = true
                    scope.launch {
                        val ok = pinThemedWebShortcut(context, cleanTitle, cleanUrl, contrast, scale, tintColor, shape, inverted)
                        working = false
                        if (ok) {
                            onDismiss()
                        } else {
                            Toast.makeText(context, "El lanzador no permite anclar accesos", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                enabled = !working && url.trim().length > 8
            ) {
                Text(if (working) "Creando..." else "Anclar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !working) {
                Text("Cancelar")
            }
        }
    )
}

fun renderWebShortcutBitmap(
    context: Context,
    shortcutId: String,
    title: String,
    rawFavicon: Bitmap?,
    contrast: Float,
    scale: Float,
    tintColor: Int,
    shape: IconShapeType,
    inverted: Boolean
): Bitmap {
    val outBmp = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(outBmp)
    val outerPath = buildAndroidShapePath(shape, 256f, 4f)
    val innerClipPath = buildAndroidShapePath(shape, 256f, 10f)
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (inverted) tintColor else android.graphics.Color.BLACK
        style = Paint.Style.FILL
    }

    if (rawFavicon != null) {
        val iconPaint = buildTintPaint(contrast, tintColor, inverted)
        drawIntoReusableCanvas(outBmp, canvas, rawFavicon, scale, shape, outerPath, innerClipPath, bgPaint, iconPaint)
    } else {
        if (shape != IconShapeType.NONE) canvas.drawPath(outerPath, bgPaint)
        val txtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (inverted) android.graphics.Color.BLACK else tintColor
            textSize = 110f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        canvas.drawText(title.take(1).uppercase(), 128f, 165f, txtPaint)
    }
    return outBmp
}

suspend fun pinThemedWebShortcut(
    context: Context,
    title: String,
    url: String,
    contrast: Float,
    scale: Float,
    tintColor: Int,
    shape: IconShapeType,
    inverted: Boolean
): Boolean = withContext(Dispatchers.IO) {
    try {
        val sm = context.getSystemService(ShortcutManager::class.java) ?: return@withContext false
        if (!sm.isRequestPinShortcutSupported) return@withContext false

        val shortcutId = "web_${System.currentTimeMillis()}"
        val host = Uri.parse(url).host ?: ""
        var rawFavicon: Bitmap? = null
        if (host.isNotEmpty()) {
            val dot = '.'
            val faviconUrl = "https://www${dot}google${dot}com/s2/favicons?domain=$host&sz=128"
            rawFavicon = runCatching {
                URL(faviconUrl).openStream().use { BitmapFactory.decodeStream(it) }
            }.getOrNull()
        }

        // Guardar copia local del favicon original para futuras re-tematizaciones offline
        if (rawFavicon != null) {
            val favDir = File(context.filesDir, "web_favicons").apply { mkdirs() }
            FileOutputStream(File(favDir, "$shortcutId.png")).use {
                rawFavicon.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
        }

        // Guardar metadatos en JSON para actualizarlo cuando cambies el tema
        val metaFile = File(context.filesDir, "web_shortcuts.json")
        val arr = if (metaFile.exists()) JSONArray(metaFile.readText()) else JSONArray()
        arr.put(JSONObject().apply {
            put("id", shortcutId)
            put("title", title)
            put("url", url)
        })
        metaFile.writeText(arr.toString())

        val outBmp = renderWebShortcutBitmap(context, shortcutId, title, rawFavicon, contrast, scale, tintColor, shape, inverted)
        rawFavicon?.recycle()

        val openIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val shortcut = ShortcutInfo.Builder(context, shortcutId)
            .setShortLabel(title)
            .setIcon(Icon.createWithBitmap(outBmp))
            .setIntent(openIntent)
            .build()

        sm.requestPinShortcut(shortcut, null)
    } catch (_: Exception) {
        false
    }
}

fun updateAllPinnedWebShortcuts(
    context: Context,
    contrast: Float,
    scale: Float,
    tintColor: Int,
    shape: IconShapeType,
    inverted: Boolean
) {
    try {
        val sm = context.getSystemService(ShortcutManager::class.java) ?: return
        val metaFile = File(context.filesDir, "web_shortcuts.json")
        if (!metaFile.exists()) return
        val arr = JSONArray(metaFile.readText())
        if (arr.length() == 0) return

        val favDir = File(context.filesDir, "web_favicons")
        val updatedList = mutableListOf<ShortcutInfo>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val id = obj.getString("id")
            val title = obj.getString("title")
            val url = obj.getString("url")

            val favFile = File(favDir, "$id.png")
            val rawFav = if (favFile.exists()) BitmapFactory.decodeFile(favFile.absolutePath) else null
            val outBmp = renderWebShortcutBitmap(context, id, title, rawFav, contrast, scale, tintColor, shape, inverted)
            rawFav?.recycle()

            val openIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            updatedList.add(
                ShortcutInfo.Builder(context, id)
                    .setShortLabel(title)
                    .setIcon(Icon.createWithBitmap(outBmp))
                    .setIntent(openIntent)
                    .build()
            )
        }
        if (updatedList.isNotEmpty()) {
            sm.updateShortcuts(updatedList)
        }
    } catch (_: Exception) {}
}
