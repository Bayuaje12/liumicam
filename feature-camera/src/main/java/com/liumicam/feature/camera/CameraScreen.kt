package com.liumicam.feature.camera

import android.Manifest
import android.content.ContentValues
import android.content.pm.PackageManager
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.FlashAuto
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.liumicam.core.ui.components.GlassPanel
import com.liumicam.feature.camera.model.CameraMode
import com.liumicam.feature.camera.model.FlashMode
import com.liumicam.feature.camera.model.TimerMode
import com.liumicam.feature.camera.model.canCapture
import com.liumicam.feature.camera.model.clampEv
import com.liumicam.feature.camera.model.clampZoom
import com.liumicam.feature.camera.model.formatEv
import com.liumicam.feature.camera.model.imageCaptureFlashMode
import com.liumicam.feature.camera.model.nextFlashMode
import com.liumicam.feature.camera.model.nextTimerMode
import com.liumicam.feature.camera.model.zoomPresets
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

@Composable
fun CameraScreen(
    onOpenGallery: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCameraPermission = granted
    }
    LaunchedEffect(Unit) { if (!hasCameraPermission) permissionLauncher.launch(Manifest.permission.CAMERA) }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        if (hasCameraPermission) {
            CameraPreviewContent(onOpenGallery = onOpenGallery, onOpenSettings = onOpenSettings)
        } else {
            PermissionPrompt(onRequest = { permissionLauncher.launch(Manifest.permission.CAMERA) })
        }
    }
}

@Composable
private fun CameraPreviewContent(onOpenGallery: () -> Unit, onOpenSettings: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var hasFlash by remember { mutableStateOf(false) }
    var flashMode by remember { mutableStateOf(FlashMode.OFF) }
    var timerMode by remember { mutableStateOf(TimerMode.OFF) }
    var countdown by remember { mutableStateOf<Int?>(null) }
    var countdownJob by remember { mutableStateOf<Job?>(null) }
    var gridEnabled by remember { mutableStateOf(false) }
    var isCapturing by remember { mutableStateOf(false) }
    var captureFlash by remember { mutableStateOf(false) }
    var minZoom by remember { mutableFloatStateOf(1f) }
    var maxZoom by remember { mutableFloatStateOf(1f) }
    var currentZoom by remember { mutableFloatStateOf(1f) }
    var evMin by remember { mutableIntStateOf(0) }
    var evMax by remember { mutableIntStateOf(0) }
    var evStep by remember { mutableFloatStateOf(0f) }
    var evIndex by remember { mutableIntStateOf(0) }
    var focusPoint by remember { mutableStateOf<Offset?>(null) }
    var focusSuccess by remember { mutableStateOf(false) }
    val cameraExecutor: ExecutorService = remember { Executors.newSingleThreadExecutor() }
    val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }
    val previewView = remember {
        PreviewView(context).apply {
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    fun cancelCountdown() {
        countdownJob?.cancel()
        countdownJob = null
        countdown = null
    }

    fun doCapture() {
        val capture = imageCapture ?: return
        if (!canCapture(isCapturing, countdown)) return
        isCapturing = true
        captureFlash = true
        takePhoto(context, capture, cameraExecutor) { success, message ->
            isCapturing = false
            captureFlash = false
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            if (!success) Log.w("LUMICAM", "Capture failed: $message")
        }
    }

    fun requestCapture() {
        val capture = imageCapture ?: return
        if (countdown != null) {
            cancelCountdown()
            return
        }
        if (!canCapture(isCapturing, null)) return
        if (timerMode == TimerMode.OFF) {
            doCapture()
            return
        }
        countdown = timerMode.seconds
        countdownJob = scope.launch {
            var remaining = timerMode.seconds
            while (remaining > 0) {
                countdown = remaining
                delay(1000)
                remaining--
            }
            countdown = null
            countdownJob = null
            doCapture()
        }
    }

    DisposableEffect(lensFacing) {
        cancelCountdown()
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val listener = Runnable {
            try {
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
                val capture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .setFlashMode(imageCaptureFlashMode(flashMode))
                    .build()
                val selector = CameraSelector.Builder().requireLensFacing(lensFacing).build()
                cameraProvider.unbindAll()
                val camera = cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
                boundCamera = camera
                imageCapture = capture
                hasFlash = camera.cameraInfo.hasFlashUnit()
                if (!hasFlash) flashMode = FlashMode.OFF
                val exp = camera.cameraInfo.exposureState
                evMin = exp.exposureCompensationRange.lower
                evMax = exp.exposureCompensationRange.upper
                evStep = exp.exposureCompensationStep.toFloat()
                evIndex = exp.exposureCompensationIndex
                camera.cameraInfo.zoomState.removeObservers(lifecycleOwner)
                camera.cameraInfo.zoomState.observe(lifecycleOwner) { state ->
                    minZoom = state.minZoomRatio
                    maxZoom = state.maxZoomRatio
                    currentZoom = state.zoomRatio
                }
            } catch (e: Exception) {
                Log.e("LUMICAM", "Camera bind failed", e)
                Toast.makeText(context, "Gagal membuka kamera", Toast.LENGTH_SHORT).show()
            }
        }
        cameraProviderFuture.addListener(listener, mainExecutor)
        onDispose { try { cameraProviderFuture.get().unbindAll() } catch (_: Exception) {} }
    }

    DisposableEffect(Unit) { onDispose { cancelCountdown(); cameraExecutor.shutdown() } }

    LaunchedEffect(flashMode, hasFlash, imageCapture) {
        imageCapture?.flashMode = if (hasFlash) imageCaptureFlashMode(flashMode) else imageCaptureFlashMode(FlashMode.OFF)
    }

    val statusBarPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(boundCamera) {
                    detectTapGestures { offset ->
                        val camera = boundCamera ?: return@detectTapGestures
                        try {
                            val factory = previewView.meteringPointFactory
                            val point = factory.createPoint(offset.x, offset.y)
                            val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE)
                                .setAutoCancelDuration(3, TimeUnit.SECONDS)
                                .build()
                            focusPoint = offset
                            focusSuccess = false
                            val future = camera.cameraControl.startFocusAndMetering(action)
                            future.addListener({
                                try {
                                    val result = future.get()
                                    focusSuccess = result.isFocusSuccessful
                                } catch (_: Exception) {
                                    focusSuccess = false
                                }
                            }, mainExecutor)
                            scope.launch { delay(900); focusPoint = null }
                        } catch (_: Exception) { }
                    }
                }
        )

        if (gridEnabled) GridOverlay()

        Box(modifier = Modifier.fillMaxWidth().height(180.dp).background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.55f), Color.Transparent))))
        Box(modifier = Modifier.fillMaxWidth().height(300.dp).align(Alignment.BottomCenter).background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f)))))

        focusPoint?.let { pt ->
            val dp = LocalDensity.current
            val size = 72.dp
            val px = with(dp) { size.toPx() / 2f }
            Box(
                Modifier
                    .offset { IntOffset((pt.x - px).roundToInt(), (pt.y - px).roundToInt()) }
                    .size(size)
                    .border(1.5.dp, if (focusSuccess) Color(0xFFB8FF7A) else Color.White, RoundedCornerShape(8.dp))
            )
        }

        AnimatedVisibility(visible = captureFlash, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.18f)))
        }

        Column(
            modifier = Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp, top = statusBarPadding + 10.dp, bottom = navBarPadding + 14.dp)
        ) {
            TopControls(
                hasFlash = hasFlash,
                flashMode = flashMode,
                timerMode = timerMode,
                gridEnabled = gridEnabled,
                onFlash = { flashMode = nextFlashMode(flashMode, hasFlash) },
                onTimer = { timerMode = nextTimerMode(timerMode) },
                onGrid = { gridEnabled = !gridEnabled },
                onSettings = onOpenSettings
            )

            Spacer(Modifier.weight(1f))

            if (evMax > evMin) {
                ExposureControl(evMin = evMin, evMax = evMax, evIndex = evIndex, evStep = evStep, onChange = { idx ->
                    val clamped = clampEv(idx, evMin, evMax)
                    evIndex = clamped
                    boundCamera?.cameraControl?.setExposureCompensationIndex(clamped)
                })
                Spacer(Modifier.height(10.dp))
            }

            ZoomSelector(minZoom = minZoom, maxZoom = maxZoom, currentZoom = currentZoom, onZoomSelected = { ratio ->
                val z = clampZoom(ratio, minZoom, maxZoom)
                boundCamera?.cameraControl?.setZoomRatio(z)
            })
            Spacer(Modifier.height(8.dp))
            ZoomSlider(minZoom = minZoom, maxZoom = maxZoom, currentZoom = currentZoom, onZoomChange = { ratio ->
                boundCamera?.cameraControl?.setZoomRatio(clampZoom(ratio, minZoom, maxZoom))
            })
            Spacer(Modifier.height(12.dp))

            ModeSelector()

            Spacer(Modifier.height(12.dp))

            GlassPanel(modifier = Modifier.fillMaxWidth(), cornerRadius = 30.dp, strong = true) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GalleryButton(onClick = onOpenGallery)
                    ShutterButton(
                        enabled = imageCapture != null && !isCapturing,
                        countdown = countdown,
                        onClick = { requestCapture() }
                    )
                    SwitchCameraButton(onClick = {
                        lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) CameraSelector.LENS_FACING_FRONT else CameraSelector.LENS_FACING_BACK
                    })
                }
            }
        }

        if (countdown != null) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.20f)).clickable { cancelCountdown() }, contentAlignment = Alignment.Center) {
                Text("${countdown}", color = Color.White, fontSize = 96.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}


@Composable
private fun TopControls(
    hasFlash: Boolean,
    flashMode: FlashMode,
    timerMode: TimerMode,
    gridEnabled: Boolean,
    onFlash: () -> Unit,
    onTimer: () -> Unit,
    onGrid: () -> Unit,
    onSettings: () -> Unit
) {
    GlassPanel(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, strong = true) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (hasFlash) {
                    IconButton(onClick = onFlash) {
                        Icon(
                            imageVector = when (flashMode) {
                                FlashMode.OFF -> Icons.Rounded.FlashOff
                                FlashMode.ON -> Icons.Rounded.FlashOn
                                FlashMode.AUTO -> Icons.Rounded.FlashAuto
                            },
                            contentDescription = "Flash ${flashMode.label}",
                            tint = if (flashMode == FlashMode.OFF) Color.White else MaterialTheme.colorScheme.primary
                        )
                    }
                }
                IconButton(onClick = onTimer) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Timer, contentDescription = "Timer", tint = if (timerMode == TimerMode.OFF) Color.White else MaterialTheme.colorScheme.primary)
                        if (timerMode != TimerMode.OFF) {
                            Text(timerMode.label, fontSize = 9.sp, color = MaterialTheme.colorScheme.primary, modifier = Modifier.align(Alignment.BottomEnd))
                        }
                    }
                }
                IconButton(onClick = onGrid) {
                    Icon(Icons.Rounded.GridOn, contentDescription = "Grid", tint = if (gridEnabled) MaterialTheme.colorScheme.primary else Color.White)
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("LUMICAM", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                Text("PHOTO", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary, letterSpacing = 1.2.sp)
            }
            IconButton(onClick = onSettings) {
                Icon(Icons.Rounded.Settings, contentDescription = "Pengaturan", tint = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
private fun ExposureControl(evMin: Int, evMax: Int, evIndex: Int, evStep: Float, onChange: (Int) -> Unit) {
    GlassPanel(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("EV", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelLarge)
                Text(formatEv(evIndex, evStep), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
            }
            Slider(
                value = evIndex.toFloat(),
                onValueChange = { onChange(it.roundToInt()) },
                valueRange = evMin.toFloat()..evMax.toFloat(),
                steps = ((evMax - evMin) - 1).coerceAtLeast(0),
                colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary, activeTrackColor = MaterialTheme.colorScheme.primary)
            )
        }
    }
}

@Composable
private fun ZoomSelector(minZoom: Float, maxZoom: Float, currentZoom: Float, onZoomSelected: (Float) -> Unit) {
    val presets = zoomPresets(minZoom, maxZoom)
    if (presets.isEmpty()) return
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        GlassPanel(cornerRadius = 20.dp) {
            Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                presets.forEach { ratio ->
                    val selected = kotlin.math.abs(currentZoom - ratio) < 0.15f
                    val label = if (ratio < 1f) String.format(Locale.US, "%.1fx", ratio) else "${ratio.toInt()}x"
                    Box(
                        modifier = Modifier.clip(RoundedCornerShape(14.dp))
                            .background(if (selected) Color.White.copy(alpha = 0.18f) else Color.Transparent)
                            .clickable { onZoomSelected(ratio) }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(label, color = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.88f), style = MaterialTheme.typography.labelLarge, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@Composable
private fun ZoomSlider(minZoom: Float, maxZoom: Float, currentZoom: Float, onZoomChange: (Float) -> Unit) {
    if (maxZoom <= minZoom + 0.01f) return
    GlassPanel(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(String.format(Locale.US, "%.1fx", minZoom), color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
            Slider(
                value = currentZoom.coerceIn(minZoom, maxZoom),
                onValueChange = onZoomChange,
                valueRange = minZoom..maxZoom,
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = MaterialTheme.colorScheme.primary)
            )
            Text(String.format(Locale.US, "%.1fx", maxZoom), color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
        }
    }
}

@Composable
private fun ModeSelector() {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        GlassPanel(cornerRadius = 18.dp) {
            Row(Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                ModeChip(CameraMode.PHOTO, selected = true, onClick = {})
                ModeChip(CameraMode.VIDEO, selected = false, onClick = {})
            }
        }
    }
}

@Composable
private fun ModeChip(mode: CameraMode, selected: Boolean, onClick: () -> Unit) {
    val enabled = mode.enabled
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) Color.White.copy(alpha = 0.16f) else Color.Transparent)
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(
            text = if (enabled) mode.label else "${mode.label} · SOON",
            color = when {
                selected -> MaterialTheme.colorScheme.primary
                enabled -> Color.White.copy(alpha = 0.8f)
                else -> Color.White.copy(alpha = 0.35f)
            },
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

@Composable
private fun GridOverlay() {
    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
        val stroke = 1.dp.toPx()
        val color = Color.White.copy(alpha = 0.28f)
        val thirdW = size.width / 3f
        val thirdH = size.height / 3f
        for (i in 1..2) {
            drawLine(color, Offset(thirdW * i, 0f), Offset(thirdW * i, size.height), stroke)
            drawLine(color, Offset(0f, thirdH * i), Offset(size.width, thirdH * i), stroke)
        }
    }
}

@Composable
private fun GalleryButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier.size(52.dp).clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.10f))
            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Icon(Icons.Rounded.PhotoLibrary, contentDescription = "Galeri", tint = Color.White) }
}

@Composable
private fun SwitchCameraButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier.size(52.dp).clip(CircleShape)
            .background(Color.White.copy(alpha = 0.10f))
            .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Icon(Icons.Rounded.Cameraswitch, contentDescription = "Ganti kamera", tint = Color.White) }
}

@Composable
private fun ShutterButton(enabled: Boolean, countdown: Int?, onClick: () -> Unit) {
    Box(
        modifier = Modifier.size(82.dp).clip(CircleShape)
            .border(4.dp, Color.White.copy(alpha = if (enabled || countdown != null) 0.95f else 0.45f), CircleShape)
            .clickable(enabled = enabled || countdown != null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier.size(66.dp).clip(CircleShape)
                .background(
                    when {
                        countdown != null -> MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                        enabled -> Color.White
                        else -> Color.White.copy(alpha = 0.55f)
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            if (countdown != null) Text("✕", color = Color.Black, fontWeight = FontWeight.Bold)
        }
    }
}

private fun takePhoto(
    context: android.content.Context,
    imageCapture: ImageCapture,
    executor: ExecutorService,
    onFinished: (Boolean, String) -> Unit
) {
    val name = "LUMICAM_" + SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(System.currentTimeMillis())
    val contentValues = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, name)
        put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/LUMICAM")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
    }
    val outputOptions = ImageCapture.OutputFileOptions.Builder(context.contentResolver, MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues).build()
    imageCapture.takePicture(
        outputOptions,
        executor,
        object : ImageCapture.OnImageSavedCallback {
            override fun onError(exception: ImageCaptureException) {
                ContextCompat.getMainExecutor(context).execute { onFinished(false, "Gagal mengambil foto") }
            }

            override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    outputFileResults.savedUri?.let { uri ->
                        context.contentResolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
                    }
                }
                ContextCompat.getMainExecutor(context).execute { onFinished(true, "Foto disimpan") }
            }
        }
    )
}

@Composable
private fun PermissionPrompt(onRequest: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        GlassPanel(cornerRadius = 24.dp, strong = true) {
            Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Izin Kamera Diperlukan", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Spacer(modifier = Modifier.height(8.dp))
                Text("LUMICAM membutuhkan akses kamera untuk menampilkan preview real-time dan mengambil foto.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(16.dp))
                TextButton(onClick = onRequest) { Text("Berikan Izin") }
            }
        }
    }
}
