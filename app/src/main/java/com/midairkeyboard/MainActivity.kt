package com.midairkeyboard

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FlipCameraAndroid
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SpaceBar
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult
import java.util.concurrent.Executors
import kotlin.math.hypot

private val Ink = Color(0xFF07111F)
private val Panel = Color(0xDD101F32)
private val Cyan = Color(0xFF5DE4FF)
private val Mint = Color(0xFF8AF5C7)
private val KeyBg = Color(0xCC21364D)

class MainActivity : ComponentActivity() {
    private val cameraPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) recreate()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            cameraPermission.launch(Manifest.permission.CAMERA)
        }
        setContent { MaterialTheme(colorScheme = darkColorScheme()) { MidAirApp() } }
    }
}

@Composable
private fun MidAirApp() {
    val context = LocalContext.current
    var typed by remember { mutableStateOf("") }
    var handPoint by remember { mutableStateOf<Offset?>(null) }
    var pinch by remember { mutableStateOf(false) }
    var tracking by remember { mutableStateOf(false) }
    var cameraFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_FRONT) }
    var sensitivity by remember { mutableFloatStateOf(0.42f) }
    var showSettings by remember { mutableStateOf(false) }
    var shift by remember { mutableStateOf(false) }
    var symbols by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Position your hand in view") }
    var screenSize by remember { mutableStateOf(IntSize.Zero) }
    var lastPinchAt by remember { mutableLongStateOf(0L) }
    var lastPressed by remember { mutableStateOf("") }
    val keyRects = remember { mutableStateMapOf<String, Rect>() }

    val rows = if (!symbols) listOf(
        listOf("Q","W","E","R","T","Y","U","I","O","P"),
        listOf("A","S","D","F","G","H","J","K","L"),
        listOf("⇧","Z","X","C","V","B","N","M","⌫"),
        listOf("?123","SPACE","ENTER")
    ) else listOf(
        listOf("1","2","3","4","5","6","7","8","9","0"),
        listOf("@","#","$","%","&","-","+","(",")"),
        listOf("ABC","_","/",":",";","!","?","⌫"),
        listOf("?123","SPACE","ENTER")
    )

    fun pressKey(raw: String) {
        when (raw) {
            "SPACE" -> typed += " "
            "ENTER" -> typed += "\n"
            "⌫" -> if (typed.isNotEmpty()) typed = typed.dropLast(1)
            "⇧" -> shift = !shift
            "?123" -> symbols = !symbols
            "ABC" -> symbols = false
            else -> typed += if (shift) raw else raw.lowercase()
        }
        if (raw.length == 1 && raw !in listOf("⇧")) shift = false
        lastPressed = raw
    }

    // The camera analyzer reports normalized image coordinates. The preview is mirrored
    // for the front camera, so x is mirrored here to match what the user sees.
    val onLandmarks: (Float, Float, Boolean, Boolean) -> Unit = { x, y, isPinching, hasHand ->
        handPoint = Offset(
            (if (cameraFacing == CameraSelector.LENS_FACING_FRONT) 1f - x else x).coerceIn(0f, 1f),
            y.coerceIn(0f, 1f)
        )
        pinch = isPinching
        tracking = hasHand
        status = when {
            !hasHand -> "Show one hand to the camera"
            isPinching -> "Pinch detected"
            else -> "Move index finger · pinch to press"
        }
        if (isPinching) {
            val now = System.currentTimeMillis()
            if (now - lastPinchAt > 420 && screenSize.width > 0 && screenSize.height > 0) {
                lastPinchAt = now
                val px = handPoint!!.x * screenSize.width
                val py = handPoint!!.y * screenSize.height
                val hit = keyRects.entries.firstOrNull { it.value.contains(Offset(px, py)) }?.key
                if (hit != null) pressKey(hit)
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().background(Ink).onGloballyPositioned { screenSize = it.size }
    ) {
        CameraSurface(
            facing = cameraFacing,
            modifier = Modifier.fillMaxSize(),
            onLandmarks = onLandmarks,
            onError = { status = it },
            sensitivity = sensitivity
        )

        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("MID-AIR", color = Color.White, fontSize = 19.sp, letterSpacing = 3.sp)
                    Text("TOUCHLESS KEYBOARD", color = Cyan, fontSize = 9.sp, letterSpacing = 2.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(onClick = { cameraFacing = if (cameraFacing == CameraSelector.LENS_FACING_FRONT) CameraSelector.LENS_FACING_BACK else CameraSelector.LENS_FACING_FRONT }) {
                        Icon(Icons.Default.FlipCameraAndroid, "Switch camera", tint = Color.White)
                    }
                    IconButton(onClick = { showSettings = !showSettings }) {
                        Icon(Icons.Default.Settings, "Settings", tint = Color.White)
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            Column(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp)
                    .background(Panel, RoundedCornerShape(20.dp))
                    .border(1.dp, Color(0x445DE4FF), RoundedCornerShape(20.dp))
                    .padding(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).background(if (tracking) Mint else Color(0xFFFFC66D), RoundedCornerShape(50)))
                    Spacer(Modifier.width(8.dp))
                    Text(status, color = Color.White.copy(alpha = .86f), fontSize = 12.sp)
                    Spacer(Modifier.weight(1f))
                    Text(if (pinch) "PINCH" else "AIR MODE", color = if (pinch) Mint else Cyan, fontSize = 10.sp)
                }
                Spacer(Modifier.height(10.dp))
                BasicTextField(
                    value = typed,
                    onValueChange = { typed = it },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp, max = 100.dp)
                        .background(Color(0xFF081522), RoundedCornerShape(12.dp)).padding(12.dp),
                    textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 17.sp),
                    decorationBox = { inner ->
                        Box {
                            if (typed.isEmpty()) Text("Your message appears here…", color = Color.Gray, fontSize = 15.sp)
                            inner()
                        }
                    }
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${typed.length} characters", color = Color.LightGray, fontSize = 10.sp)
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { typed = "" }) { Text("Clear", color = Color.LightGray) }
                    FilledTonalButton(onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("Mid-Air Keyboard", typed))
                        status = "Message copied"
                    }) {
                        Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp)); Text("Copy")
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Column(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp)
                    .background(Color(0xE6091726), RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                    .border(1.dp, Color(0x335DE4FF), RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                    .padding(horizontal = 6.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                rows.forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        row.forEach { key ->
                            val weight = when (key) {
                                "SPACE" -> 5f
                                "ENTER", "?123", "ABC", "⇧", "⌫" -> 1.5f
                                else -> 1f
                            }
                            Box(
                                Modifier.weight(weight).height(43.dp)
                                    .onGloballyPositioned { coords ->
                                        val p = coords.positionInRoot()
                                        keyRects[key] = Rect(p.x, p.y, p.x + coords.size.width, p.y + coords.size.height)
                                    }
                                    .background(
                                        if (lastPressed == key) Color(0xFF28546A) else KeyBg,
                                        RoundedCornerShape(9.dp)
                                    )
                                    .border(1.dp, Color(0x335DE4FF), RoundedCornerShape(9.dp))
                                    .clickable { pressKey(key) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    when (key) { "SPACE" -> "space"; "ENTER" -> "↵"; "⌫" -> "⌫"; else -> key },
                                    color = if (key in listOf("SPACE","ENTER","?123","ABC","⇧","⌫")) Cyan else Color.White,
                                    fontSize = if (key.length > 1) 11.sp else 15.sp
                                )
                            }
                        }
                    }
                }
            }
            Text(
                "Pinch thumb + index finger over a key to type",
                Modifier.align(Alignment.CenterHorizontally).padding(vertical = 7.dp),
                color = Color.White.copy(alpha = .65f), fontSize = 10.sp
            )
        }

        handPoint?.let { point ->
            Canvas(Modifier.fillMaxSize()) {
                val p = Offset(point.x * size.width, point.y * size.height)
                drawCircle(if (pinch) Mint else Cyan, radius = if (pinch) 15f else 10f, center = p, style = Stroke(width = 3f))
                drawCircle(if (pinch) Mint.copy(alpha = .22f) else Cyan.copy(alpha = .15f), radius = 25f, center = p)
                if (pinch) drawLine(Mint, p + Offset(-22f, 0f), p + Offset(22f, 0f), 2f, cap = StrokeCap.Round)
            }
        }
    }

    if (showSettings) {
        AlertDialog(
            onDismissRequest = { showSettings = false },
            title = { Text("Air typing settings") },
            text = {
                Column {
                    Text("Pinch sensitivity", color = Color.White)
                    Slider(value = sensitivity, onValueChange = { sensitivity = it }, valueRange = .25f..0.75f)
                    Text("Higher sensitivity detects a pinch with a wider finger gap.", fontSize = 12.sp)
                }
            },
            confirmButton = { TextButton(onClick = { showSettings = false }) { Text("Done") } }
        )
    }
}

@Composable
private fun CameraSurface(
    facing: Int,
    modifier: Modifier = Modifier,
    onLandmarks: (Float, Float, Boolean, Boolean) -> Unit,
    onError: (String) -> Unit,
    sensitivity: Float
) {
    val context = LocalContext.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER; implementationMode = PreviewView.ImplementationMode.COMPATIBLE } }
    val latestSensitivity by rememberUpdatedState(sensitivity)
    val executor = remember { Executors.newSingleThreadExecutor() }
    val landmarker = remember {
        try {
            val base = BaseOptions.builder().setModelAssetPath("hand_landmarker.task").build()
            HandLandmarker.createFromOptions(context, HandLandmarker.HandLandmarkerOptions.builder()
                .setBaseOptions(base).setRunningMode(RunningMode.IMAGE).setNumHands(1)
                .setMinHandDetectionConfidence(0.55f).setMinHandPresenceConfidence(0.5f)
                .setMinTrackingConfidence(0.5f).build())
        } catch (e: Exception) {
            onError("Hand model unavailable. Rebuild with the model asset.")
            null
        }
    }

    DisposableEffect(facing, lifecycleOwner) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        val mainExecutor = ContextCompat.getMainExecutor(context)
        providerFuture.addListener({
            try {
                val provider = providerFuture.get()
                val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
                val analysis = ImageAnalysis.Builder().setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888).build()
                analysis.setAnalyzer(executor) { image ->
                    try {
                        if (landmarker != null) {
                            // Convert CameraX RGBA_8888 plane directly; avoid relying on
                            // ImageProxy.toBitmap(), which is not present in all CameraX versions.
                            val plane = image.planes[0]
                            val buffer = plane.buffer
                            val bytes = ByteArray(buffer.remaining())
                            buffer.get(bytes)
                            val width = image.width
                            val height = image.height
                            val pixelStride = plane.pixelStride
                            val rowStride = plane.rowStride
                            val pixels = IntArray(width * height)
                            for (row in 0 until height) {
                                for (col in 0 until width) {
                                    val offset = row * rowStride + col * pixelStride
                                    val r = bytes[offset].toInt() and 0xFF
                                    val g = bytes[offset + 1].toInt() and 0xFF
                                    val b = bytes[offset + 2].toInt() and 0xFF
                                    val a = bytes[offset + 3].toInt() and 0xFF
                                    pixels[row * width + col] = (a shl 24) or (r shl 16) or (g shl 8) or b
                                }
                            }
                            val bitmap = android.graphics.Bitmap.createBitmap(pixels, width, height, android.graphics.Bitmap.Config.ARGB_8888)
                            val rotated = if (image.imageInfo.rotationDegrees != 0) {
                                val matrix = android.graphics.Matrix().apply { postRotate(image.imageInfo.rotationDegrees.toFloat()) }
                                android.graphics.Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true).also { bitmap.recycle() }
                            } else bitmap
                            val mpImage = BitmapImageBuilder(rotated).build()
                            val result = landmarker.detect(mpImage)
                            val hand = result.landmarks().firstOrNull()
                            if (hand != null && hand.size > 8) {
                                val index = hand[8]
                                val thumb = hand[4]
                                val pinchGap = hypot(index.x() - thumb.x(), index.y() - thumb.y())
                                val pinching = pinchGap < (0.035f + latestSensitivity * 0.055f)
                                mainExecutor.execute { onLandmarks(index.x(), index.y(), pinching, true) }
                            } else {
                                mainExecutor.execute { onLandmarks(.5f, .5f, false, false) }
                            }
                            rotated.recycle()
                        }
                    } catch (_: Exception) {
                        mainExecutor.execute { onLandmarks(.5f, .5f, false, false) }
                    } finally { image.close() }
                }
                provider.unbindAll()
                provider.bindToLifecycle(lifecycleOwner, CameraSelector.Builder().requireLensFacing(facing).build(), preview, analysis)
            } catch (e: Exception) { onError("Camera could not start: ${e.localizedMessage ?: "unknown error"}") }
        }, mainExecutor)
        onDispose {
            try { providerFuture.get().unbindAll() } catch (_: Exception) {}
            landmarker?.close()
            executor.shutdown()
        }
    }

    AndroidViewCompat(previewView, modifier)
}

@Composable
private fun AndroidViewCompat(view: PreviewView, modifier: Modifier) {
    androidx.compose.ui.viewinterop.AndroidView(
        factory = { view },
        modifier = modifier,
        update = { it.layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT) }
    )
}
