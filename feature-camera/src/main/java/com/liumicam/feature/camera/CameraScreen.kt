package com.liumicam.feature.camera

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CaptureRequest
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import android.util.Range
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.Camera2Interop
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.FlashAuto
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.liumicam.feature.camera.model.BurstMode
import com.liumicam.feature.camera.model.CameraMode
import com.liumicam.feature.camera.model.FlashMode
import com.liumicam.feature.camera.model.TimerMode
import com.liumicam.feature.camera.model.canCapture
import com.liumicam.feature.camera.model.canStartBurst
import com.liumicam.feature.camera.model.clampEv
import com.liumicam.feature.camera.model.clampFocusDistance
import com.liumicam.feature.camera.model.clampIso
import com.liumicam.feature.camera.model.clampShutterNs
import com.liumicam.feature.camera.model.clampZoom
import com.liumicam.feature.camera.model.formatEv
import com.liumicam.feature.camera.model.horizonRollDegrees
import com.liumicam.feature.camera.model.imageCaptureFlashMode
import com.liumicam.feature.camera.model.isHorizonLevel
import com.liumicam.feature.camera.model.luminanceHistogram
import com.liumicam.feature.camera.model.nextBurstMode
import com.liumicam.feature.camera.model.nextFlashMode
import com.liumicam.feature.camera.model.nextTimerMode
import com.liumicam.feature.camera.model.zoomPresets
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.coroutines.resume
import java.nio.ByteBuffer
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs
import kotlin.math.roundToInt


@Composable
fun CameraScreen(onOpenGallery: () -> Unit, onOpenSettings: () -> Unit) {
    val context = LocalContext.current
    var hasCameraPermission by remember { mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { hasCameraPermission = it }
    LaunchedEffect(Unit) { if (!hasCameraPermission) permissionLauncher.launch(Manifest.permission.CAMERA) }
    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        if (hasCameraPermission) CameraPreviewContent(onOpenGallery, onOpenSettings)
        else PermissionPrompt { permissionLauncher.launch(Manifest.permission.CAMERA) }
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
    var horizonEnabled by remember { mutableStateOf(false) }
    var horizonRoll by remember { mutableFloatStateOf(0f) }
    var histogramEnabled by remember { mutableStateOf(false) }
    var histogram by remember { mutableStateOf(IntArray(64)) }
    var peakingEnabled by remember { mutableStateOf(false) }
    var peakingMask by remember { mutableStateOf<BooleanArray?>(null) }
    var peakingSize by remember { mutableStateOf(0 to 0) }
    var burstMode by remember { mutableStateOf(BurstMode.OFF) }
    var burstActive by remember { mutableStateOf(false) }
    var burstCount by remember { mutableIntStateOf(0) }
    var proOpen by remember { mutableStateOf(false) }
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
    // Pro capabilities
    var isoRange by remember { mutableStateOf<IntRange?>(null) }
    var shutterRange by remember { mutableStateOf<LongRange?>(null) }
    var focusRange by remember { mutableStateOf<ClosedFloatingPointRange<Float>?>(null) }
    var wbModes by remember { mutableStateOf<List<Int>>(emptyList()) }
    var supportsManual by remember { mutableStateOf(false) }
    var proIso by remember { mutableIntStateOf(0) }
    var proShutterNs by remember { mutableStateOf(0L) }
    var proFocus by remember { mutableFloatStateOf(0f) }
    var proWb by remember { mutableIntStateOf(1) }
    var proManualEnabled by remember { mutableStateOf(false) }
    val cameraExecutor: ExecutorService = remember { Executors.newSingleThreadExecutor() }
    val analysisExecutor: ExecutorService = remember { Executors.newSingleThreadExecutor() }
    val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }
    val previewView = remember { PreviewView(context).apply { layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT); scaleType = PreviewView.ScaleType.FILL_CENTER; implementationMode = PreviewView.ImplementationMode.COMPATIBLE } }
    val lastAnalysisTs = remember { AtomicLong(0L) }

    fun cancelCountdown() { countdownJob?.cancel(); countdownJob = null; countdown = null }

    DisposableEffect(horizonEnabled) {
        if (!horizonEnabled) { onDispose { } } else {
            val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
            val sensor = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) ?: sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                        val r = FloatArray(9); SensorManager.getRotationMatrixFromVector(r, event.values)
                        val o = FloatArray(3); SensorManager.getOrientation(r, o)
                        horizonRoll = Math.toDegrees(o[2].toDouble()).toFloat()
                    } else {
                        horizonRoll = horizonRollDegrees(event.values.getOrElse(0){0f}, event.values.getOrElse(1){9.8f})
                    }
                }
                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
            }
            if (sensor != null) sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
            onDispose { sm.unregisterListener(listener) }
        }
    }


    fun doSingleCapture(onDone: (() -> Unit)? = null) {
        val capture = imageCapture ?: run { onDone?.invoke(); return }
        isCapturing = true
        captureFlash = true
        takePhoto(context, capture, cameraExecutor) { success, message ->
            isCapturing = false
            captureFlash = false
            if (!success || burstMode == BurstMode.OFF) Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            if (!success) Log.w("LUMICAM", "Capture failed: $message")
            onDone?.invoke()
        }
    }

    fun startBurst() {
        val capture = imageCapture ?: return
        if (!canStartBurst(isCapturing, countdown, burstActive)) return
        burstActive = true
        burstCount = 0
        scope.launch {
            val total = burstMode.count
            while (burstCount < total) {
                var done = false
                val ok = captureBurstPhoto(context, capture, cameraExecutor)
                burstCount++
                if (!ok) Toast.makeText(context, "Burst gagal di foto $burstCount", Toast.LENGTH_SHORT).show()
                delay(180)
            }
            Toast.makeText(context, "Burst selesai: $burstCount foto", Toast.LENGTH_SHORT).show()
            burstActive = false
        }
    }

    fun requestCapture() {
        val capture = imageCapture ?: return
        if (countdown != null) { cancelCountdown(); return }
        if (burstMode != BurstMode.OFF) { if (!burstActive) startBurst(); return }
        if (!canCapture(isCapturing, null)) return
        if (timerMode == TimerMode.OFF) { doSingleCapture(); return }
        countdown = timerMode.seconds
        countdownJob = scope.launch {
            var remaining = timerMode.seconds
            while (remaining > 0) { countdown = remaining; delay(1000); remaining-- }
            countdown = null; countdownJob = null
            if (burstMode != BurstMode.OFF) startBurst() else doSingleCapture()
        }
    }

    fun applyProControls(camera: Camera) {
        val cam2 = Camera2CameraInfo.from(camera.cameraInfo)
        val chars = cam2.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE)
        val exp = cam2.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE)
        val minFocus = cam2.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE)
        val wb = cam2.getCameraCharacteristic(CameraCharacteristics.CONTROL_AWB_AVAILABLE_MODES)
        val caps = cam2.getCameraCharacteristic(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES)?.toList() ?: emptyList()
        supportsManual = caps.contains(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR)
        isoRange = chars?.let { it.lower..it.upper }
        shutterRange = exp?.let { it.lower..it.upper }
        focusRange = minFocus?.let { 0f..it }
        wbModes = wb?.toList() ?: emptyList()
        if (proIso == 0) proIso = isoRange?.first ?: 0
        if (proShutterNs == 0L) proShutterNs = shutterRange?.let { s -> s.first.coerceAtLeast(1_000_000L) } ?: 0L
        if (proWb !in wbModes && wbModes.isNotEmpty()) proWb = 1
    }

    fun bindCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            try {
                val cameraProvider = cameraProviderFuture.get()
                val previewBuilder = Preview.Builder()
                val captureBuilder = ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).setFlashMode(imageCaptureFlashMode(flashMode))
                val analysisBuilder = ImageAnalysis.Builder().setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_YUV_420_888)
                if (proManualEnabled && supportsManual) {
                    val extP = Camera2Interop.Extender(previewBuilder)
                    val extC = Camera2Interop.Extender(captureBuilder)
                    extP.setCaptureRequestOption(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_OFF)
                    extC.setCaptureRequestOption(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_OFF)
                    isoRange?.let { val v = clampIso(proIso, it); extP.setCaptureRequestOption(CaptureRequest.SENSOR_SENSITIVITY, v); extC.setCaptureRequestOption(CaptureRequest.SENSOR_SENSITIVITY, v) }
                    shutterRange?.let { val v = clampShutterNs(proShutterNs, it); extP.setCaptureRequestOption(CaptureRequest.SENSOR_EXPOSURE_TIME, v); extC.setCaptureRequestOption(CaptureRequest.SENSOR_EXPOSURE_TIME, v) }
                    focusRange?.let { val v = clampFocusDistance(proFocus, it); extP.setCaptureRequestOption(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_OFF); extC.setCaptureRequestOption(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_OFF); extP.setCaptureRequestOption(CaptureRequest.LENS_FOCUS_DISTANCE, v); extC.setCaptureRequestOption(CaptureRequest.LENS_FOCUS_DISTANCE, v) }
                    if (wbModes.isNotEmpty()) {
                        val wb = if (proWb in wbModes) proWb else CaptureRequest.CONTROL_AWB_MODE_AUTO
                        extP.setCaptureRequestOption(CaptureRequest.CONTROL_AWB_MODE, wb)
                        extC.setCaptureRequestOption(CaptureRequest.CONTROL_AWB_MODE, wb)
                    }
                }
                val preview = previewBuilder.build().also { it.surfaceProvider = previewView.surfaceProvider }
                val capture = captureBuilder.build()
                val selector = CameraSelector.Builder().requireLensFacing(lensFacing).build()
                cameraProvider.unbindAll()
                val useCases = mutableListOf<androidx.camera.core.UseCase>(preview, capture)
                if (histogramEnabled || peakingEnabled) {
                    val analysis = analysisBuilder.build()
                    analysis.setAnalyzer(analysisExecutor) { proxy -> analyzeFrame(proxy, histogramEnabled, peakingEnabled, lastAnalysisTs, { histogram = it }, { mask, w, h -> peakingMask = mask; peakingSize = w to h }) }
                    useCases += analysis
                }
                val camera = cameraProvider.bindToLifecycle(lifecycleOwner, selector, *useCases.toTypedArray())
                boundCamera = camera
                imageCapture = capture
                hasFlash = camera.cameraInfo.hasFlashUnit()
                if (!hasFlash) flashMode = FlashMode.OFF
                val expState = camera.cameraInfo.exposureState
                evMin = expState.exposureCompensationRange.lower; evMax = expState.exposureCompensationRange.upper; evStep = expState.exposureCompensationStep.toFloat(); evIndex = expState.exposureCompensationIndex
                camera.cameraInfo.zoomState.removeObservers(lifecycleOwner)
                camera.cameraInfo.zoomState.observe(lifecycleOwner) { state -> minZoom = state.minZoomRatio; maxZoom = state.maxZoomRatio; currentZoom = state.zoomRatio }
                applyProControls(camera)
            } catch (e: Exception) {
                Log.e("LUMICAM", "Camera bind failed", e)
                Toast.makeText(context, "Gagal membuka kamera", Toast.LENGTH_SHORT).show()
            }
        }, mainExecutor)
    }

    DisposableEffect(lensFacing, histogramEnabled, peakingEnabled, proManualEnabled, proIso, proShutterNs, proFocus, proWb) {
        cancelCountdown(); bindCamera()
        onDispose { try { ProcessCameraProvider.getInstance(context).get().unbindAll() } catch (_: Exception) {} }
    }
    DisposableEffect(Unit) { onDispose { cancelCountdown(); cameraExecutor.shutdown(); analysisExecutor.shutdown() } }
    LaunchedEffect(flashMode, hasFlash, imageCapture) { imageCapture?.flashMode = if (hasFlash) imageCaptureFlashMode(flashMode) else imageCaptureFlashMode(FlashMode.OFF) }


    val statusBarPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().pointerInput(boundCamera) { detectTapGestures { offset ->
            val camera = boundCamera ?: return@detectTapGestures
            try {
                val point = previewView.meteringPointFactory.createPoint(offset.x, offset.y)
                val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE).setAutoCancelDuration(3, TimeUnit.SECONDS).build()
                focusPoint = offset; focusSuccess = false
                val future = camera.cameraControl.startFocusAndMetering(action)
                future.addListener({ try { focusSuccess = future.get().isFocusSuccessful } catch (_: Exception) { focusSuccess = false } }, mainExecutor)
                scope.launch { delay(900); focusPoint = null }
            } catch (_: Exception) {}
        } })

        if (gridEnabled) GridOverlay()
        if (peakingEnabled) PeakingOverlay(peakingMask, peakingSize.first, peakingSize.second)
        Box(Modifier.fillMaxWidth().height(180.dp).background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.55f), Color.Transparent))))
        Box(Modifier.fillMaxWidth().height(320.dp).align(Alignment.BottomCenter).background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f)))))

        focusPoint?.let { pt ->
            val dp = LocalDensity.current; val s = 72.dp; val px = with(dp) { s.toPx() / 2f }
            Box(Modifier.offset { IntOffset((pt.x - px).roundToInt(), (pt.y - px).roundToInt()) }.size(s).border(1.5.dp, if (focusSuccess) Color(0xFFB8FF7A) else Color.White, RoundedCornerShape(8.dp)))
        }

        if (horizonEnabled) HorizonIndicator(horizonRoll, Modifier.align(Alignment.Center))
        if (histogramEnabled) HistogramOverlay(histogram, Modifier.align(Alignment.TopEnd).padding(top = statusBarPadding + 86.dp, end = 16.dp))

        AnimatedVisibility(visible = captureFlash, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.fillMaxSize()) { Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.18f))) }

        Column(Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp, top = statusBarPadding + 10.dp, bottom = navBarPadding + 14.dp)) {
            TopControls(hasFlash, flashMode, timerMode, gridEnabled, horizonEnabled, histogramEnabled, peakingEnabled, burstMode, proOpen,
                onFlash = { flashMode = nextFlashMode(flashMode, hasFlash) },
                onTimer = { timerMode = nextTimerMode(timerMode) },
                onGrid = { gridEnabled = !gridEnabled },
                onHorizon = { horizonEnabled = !horizonEnabled },
                onHistogram = { histogramEnabled = !histogramEnabled },
                onPeaking = { peakingEnabled = !peakingEnabled },
                onBurst = { burstMode = nextBurstMode(burstMode) },
                onPro = { proOpen = !proOpen },
                onSettings = onOpenSettings)
            Spacer(Modifier.weight(1f))

            if (proOpen) {
                ProPanel(supportsManual, isoRange, shutterRange, focusRange, wbModes, proManualEnabled, proIso, proShutterNs, proFocus, proWb,
                    onManual = { proManualEnabled = it },
                    onIso = { proIso = it },
                    onShutter = { proShutterNs = it },
                    onFocus = { proFocus = it },
                    onWb = { proWb = it },
                    onReset = { proManualEnabled = false; proIso = isoRange?.first ?: 0; proShutterNs = shutterRange?.first ?: 0L; proFocus = 0f; proWb = 1 })
                Spacer(Modifier.height(8.dp))
            }

            if (evMax > evMin && !proManualEnabled) {
                ExposureControl(evMin, evMax, evIndex, evStep) { idx -> val c = clampEv(idx, evMin, evMax); evIndex = c; boundCamera?.cameraControl?.setExposureCompensationIndex(c) }
                Spacer(Modifier.height(8.dp))
            }

            ZoomSelector(minZoom, maxZoom, currentZoom) { r -> boundCamera?.cameraControl?.setZoomRatio(clampZoom(r, minZoom, maxZoom)) }
            Spacer(Modifier.height(6.dp))
            ZoomSlider(minZoom, maxZoom, currentZoom) { r -> boundCamera?.cameraControl?.setZoomRatio(clampZoom(r, minZoom, maxZoom)) }
            Spacer(Modifier.height(10.dp))
            ModeSelector()
            Spacer(Modifier.height(10.dp))

            GlassPanel(modifier = Modifier.fillMaxWidth(), cornerRadius = 30.dp, strong = true) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    GalleryButton(onOpenGallery)
                    ShutterButton(enabled = imageCapture != null && !isCapturing && !burstActive, countdown = countdown, burstActive = burstActive, burstCount = burstCount, burstTotal = burstMode.count) { requestCapture() }
                    SwitchCameraButton { lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) CameraSelector.LENS_FACING_FRONT else CameraSelector.LENS_FACING_BACK }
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
private fun TopControls(hasFlash:Boolean, flashMode:FlashMode, timerMode:TimerMode, gridEnabled:Boolean, horizonEnabled:Boolean, histogramEnabled:Boolean, peakingEnabled:Boolean, burstMode:BurstMode, proOpen:Boolean,
    onFlash:()->Unit, onTimer:()->Unit, onGrid:()->Unit, onHorizon:()->Unit, onHistogram:()->Unit, onPeaking:()->Unit, onBurst:()->Unit, onPro:()->Unit, onSettings:()->Unit) {
    GlassPanel(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, strong = true) {
        Column(Modifier.padding(horizontal = 6.dp, vertical = 4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (hasFlash) IconButton(onClick = onFlash) { Icon(if (flashMode==FlashMode.OFF) Icons.Rounded.FlashOff else if (flashMode==FlashMode.ON) Icons.Rounded.FlashOn else Icons.Rounded.FlashAuto, "Flash", tint = if (flashMode==FlashMode.OFF) Color.White else MaterialTheme.colorScheme.primary) }
                    IconButton(onClick = onTimer) { Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Timer, "Timer", tint = if (timerMode==TimerMode.OFF) Color.White else MaterialTheme.colorScheme.primary); if (timerMode!=TimerMode.OFF) Text(timerMode.label, fontSize=9.sp, color=MaterialTheme.colorScheme.primary, modifier=Modifier.align(Alignment.BottomEnd)) } }
                    IconButton(onClick = onGrid) { Icon(Icons.Rounded.GridOn, "Grid", tint = if (gridEnabled) MaterialTheme.colorScheme.primary else Color.White) }
                    IconButton(onClick = onHorizon) { Icon(Icons.Rounded.Straighten, "Horizon", tint = if (horizonEnabled) MaterialTheme.colorScheme.primary else Color.White) }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) { Text("LUMICAM", style=MaterialTheme.typography.titleMedium, color=Color.White, fontWeight=FontWeight.SemiBold); Text(if (proOpen) "PRO" else "PHOTO", style=MaterialTheme.typography.bodyMedium, color=MaterialTheme.colorScheme.primary, letterSpacing=1.2.sp) }
                IconButton(onClick = onSettings) { Icon(Icons.Rounded.Settings, "Settings", tint = Color.White) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                SmallToggle("HIST", histogramEnabled, onHistogram)
                Spacer(Modifier.width(6.dp))
                SmallToggle("PEAK", peakingEnabled, onPeaking)
                Spacer(Modifier.width(6.dp))
                SmallToggle(if (burstMode==BurstMode.OFF) "BURST" else "B${burstMode.count}", burstMode!=BurstMode.OFF, onBurst)
                Spacer(Modifier.width(6.dp))
                SmallToggle("PRO", proOpen, onPro)
            }
        }
    }
}

@Composable private fun SmallToggle(label:String, active:Boolean, onClick:()->Unit) {
    Box(Modifier.clip(RoundedCornerShape(10.dp)).background(if (active) Color.White.copy(alpha=0.16f) else Color.Transparent).clickable(onClick=onClick).padding(horizontal=10.dp, vertical=6.dp)) {
        Text(label, color=if(active) MaterialTheme.colorScheme.primary else Color.White.copy(alpha=0.75f), style=MaterialTheme.typography.labelLarge, fontSize=11.sp)
    }
}

@Composable private fun ExposureControl(evMin:Int, evMax:Int, evIndex:Int, evStep:Float, onChange:(Int)->Unit) {
    GlassPanel(modifier=Modifier.fillMaxWidth(), cornerRadius=18.dp) { Column(Modifier.padding(horizontal=14.dp, vertical=8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.SpaceBetween) { Text("EV", color=Color.White.copy(alpha=0.8f), style=MaterialTheme.typography.labelLarge); Text(formatEv(evIndex, evStep), color=MaterialTheme.colorScheme.primary, style=MaterialTheme.typography.labelLarge) }
        Slider(value=evIndex.toFloat(), onValueChange={onChange(it.roundToInt())}, valueRange=evMin.toFloat()..evMax.toFloat(), steps=((evMax-evMin)-1).coerceAtLeast(0), colors=SliderDefaults.colors(thumbColor=MaterialTheme.colorScheme.primary, activeTrackColor=MaterialTheme.colorScheme.primary))
    } }
}

@Composable private fun ZoomSelector(minZoom:Float,maxZoom:Float,currentZoom:Float,onZoomSelected:(Float)->Unit) {
    val presets = zoomPresets(minZoom, maxZoom); if (presets.isEmpty()) return
    Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.Center) { GlassPanel(cornerRadius=20.dp) { Row(Modifier.padding(horizontal=8.dp, vertical=6.dp), horizontalArrangement=Arrangement.spacedBy(6.dp)) { presets.forEach { ratio ->
        val selected = abs(currentZoom-ratio) < 0.15f; val label = if (ratio<1f) String.format(Locale.US,"%.1fx",ratio) else "${ratio.toInt()}x"
        Box(Modifier.clip(RoundedCornerShape(14.dp)).background(if(selected) Color.White.copy(alpha=0.18f) else Color.Transparent).clickable{onZoomSelected(ratio)}.padding(horizontal=12.dp, vertical=8.dp)) { Text(label, color=if(selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha=0.88f), style=MaterialTheme.typography.labelLarge) }
    } } } }
}

@Composable private fun ZoomSlider(minZoom:Float,maxZoom:Float,currentZoom:Float,onZoomChange:(Float)->Unit) {
    if (maxZoom <= minZoom + 0.01f) return
    GlassPanel(modifier=Modifier.fillMaxWidth(), cornerRadius=18.dp) { Row(Modifier.padding(horizontal=14.dp, vertical=4.dp), verticalAlignment=Alignment.CenterVertically) {
        Text(String.format(Locale.US,"%.1fx",minZoom), color=Color.White.copy(alpha=0.7f), fontSize=12.sp)
        Slider(value=currentZoom.coerceIn(minZoom,maxZoom), onValueChange=onZoomChange, valueRange=minZoom..maxZoom, modifier=Modifier.weight(1f).padding(horizontal=8.dp), colors=SliderDefaults.colors(thumbColor=Color.White, activeTrackColor=MaterialTheme.colorScheme.primary))
        Text(String.format(Locale.US,"%.1fx",maxZoom), color=Color.White.copy(alpha=0.7f), fontSize=12.sp)
    } }
}

@Composable private fun ModeSelector() { Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.Center) { GlassPanel(cornerRadius=18.dp) { Row(Modifier.padding(4.dp), horizontalArrangement=Arrangement.spacedBy(4.dp)) { ModeChip(CameraMode.PHOTO,true); ModeChip(CameraMode.VIDEO,false) } } } }
@Composable private fun ModeChip(mode:CameraMode, selected:Boolean) { Box(Modifier.clip(RoundedCornerShape(14.dp)).background(if(selected) Color.White.copy(alpha=0.16f) else Color.Transparent).padding(horizontal=16.dp, vertical=8.dp)) { Text(if(mode.enabled) mode.label else "${mode.label} · SOON", color=when{selected->MaterialTheme.colorScheme.primary; mode.enabled->Color.White.copy(alpha=0.8f); else->Color.White.copy(alpha=0.35f)}, style=MaterialTheme.typography.labelLarge) } }

@Composable private fun GridOverlay() { Canvas(Modifier.fillMaxSize()) { val c = Color.White.copy(alpha=0.28f); val sw=1.dp.toPx(); val tw=size.width/3f; val th=size.height/3f; for(i in 1..2){ drawLine(c, Offset(tw*i,0f), Offset(tw*i,size.height), sw); drawLine(c, Offset(0f,th*i), Offset(size.width,th*i), sw) } } }

@Composable private fun HorizonIndicator(roll:Float, modifier:Modifier=Modifier) {
    val level = isHorizonLevel(roll)
    val color = if (level) Color(0xFFB8FF7A) else Color.White
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(String.format(Locale.US, "%+.1f°", roll), color=color, style=MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(4.dp))
        Canvas(Modifier.width(180.dp).height(40.dp)) {
            val cy = size.height/2f; drawLine(Color.White.copy(alpha=0.35f), Offset(0f,cy), Offset(size.width,cy), 1.dp.toPx())
            drawLine(color, Offset(20f,cy), Offset(size.width-20f,cy), 2.dp.toPx())
        }
        if (level) Text("LEVEL", color=color, fontSize=11.sp)
    }
}

@Composable private fun HistogramOverlay(hist:IntArray, modifier:Modifier=Modifier) {
    val max = hist.maxOrNull()?.coerceAtLeast(1) ?: 1
    GlassPanel(modifier=modifier.size(width=120.dp, height=72.dp), cornerRadius=12.dp) {
        Canvas(Modifier.fillMaxSize().padding(6.dp)) {
            val bw = size.width / hist.size
            hist.forEachIndexed { i, v ->
                val h = (v.toFloat()/max) * size.height
                drawLine(Color(0xCC7DE3FF), Offset(i*bw + bw/2f, size.height), Offset(i*bw + bw/2f, size.height-h), bw.coerceAtLeast(1f))
            }
        }
    }
}

@Composable private fun PeakingOverlay(mask:BooleanArray?, w:Int, h:Int) {
    if (mask == null || w <= 0 || h <= 0) return
    Canvas(Modifier.fillMaxSize()) {
        val cw = size.width / w; val ch = size.height / h
        for (y in 0 until h) for (x in 0 until w) {
            val i = y*w+x; if (i < mask.size && mask[i]) drawRect(Color(0x55FF5A5A), topLeft=Offset(x*cw,y*ch), size=androidx.compose.ui.geometry.Size(cw+1f,ch+1f))
        }
    }
}


@Composable private fun ProPanel(supportsManual:Boolean, isoRange:IntRange?, shutterRange:LongRange?, focusRange:ClosedFloatingPointRange<Float>?, wbModes:List<Int>, proManualEnabled:Boolean, proIso:Int, proShutterNs:Long, proFocus:Float, proWb:Int, onManual:(Boolean)->Unit, onIso:(Int)->Unit, onShutter:(Long)->Unit, onFocus:(Float)->Unit, onWb:(Int)->Unit, onReset:()->Unit) {
    GlassPanel(modifier=Modifier.fillMaxWidth(), cornerRadius=20.dp, strong=true) { Column(Modifier.padding(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.SpaceBetween, verticalAlignment=Alignment.CenterVertically) {
            Text("PRO CONTROLS", color=Color.White, style=MaterialTheme.typography.labelLarge)
            Row { TextButton(onClick=onReset){Text("Reset")} ; TextButton(onClick={ if(supportsManual) onManual(!proManualEnabled) }) { Text(if(proManualEnabled) "MANUAL" else "AUTO") } }
        }
        if (!supportsManual) {
            Text("Manual sensor tidak didukung pada perangkat ini.", color=Color.White.copy(alpha=0.7f), style=MaterialTheme.typography.bodyMedium)
        } else {
            isoRange?.let { r -> Text("ISO ${proIso}", color=Color.White, fontSize=12.sp); Slider(value=proIso.toFloat().coerceIn(r.first.toFloat(), r.last.toFloat()), onValueChange={onIso(it.roundToInt())}, valueRange=r.first.toFloat()..r.last.toFloat()) }
            shutterRange?.let { r -> val ms = proShutterNs/1_000_000.0; Text(String.format(Locale.US,"Shutter %.2f ms", ms), color=Color.White, fontSize=12.sp); Slider(value=proShutterNs.toFloat().coerceIn(r.first.toFloat(), r.last.toFloat()), onValueChange={onShutter(it.toLong())}, valueRange=r.first.toFloat()..r.last.toFloat()) }
            focusRange?.let { r -> Text(String.format(Locale.US,"Focus %.2f", proFocus), color=Color.White, fontSize=12.sp); Slider(value=proFocus.coerceIn(r.start, r.endInclusive), onValueChange=onFocus, valueRange=r.start..r.endInclusive) }
            if (wbModes.isNotEmpty()) {
                Text("White Balance", color=Color.White, fontSize=12.sp)
                Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) { wbModes.take(5).forEach { m -> val label = when(m){1->"Auto";5->"Day";6->"Cloud";2->"Tung";3->"Fluo"; else->"$m"}; Box(Modifier.clip(RoundedCornerShape(10.dp)).background(if(proWb==m) Color.White.copy(alpha=0.18f) else Color.Transparent).clickable{onWb(m)}.padding(horizontal=8.dp, vertical=6.dp)){Text(label, color=if(proWb==m) MaterialTheme.colorScheme.primary else Color.White, fontSize=11.sp)} } }
            }
            Text("Long exposure: hanya tersedia jika manual sensor & exposure range didukung; tidak disimulasikan.", color=Color.White.copy(alpha=0.55f), fontSize=11.sp)
        }
    } }
}

@Composable private fun GalleryButton(onClick:()->Unit) { Box(Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha=0.10f)).border(1.dp, Color.White.copy(alpha=0.22f), RoundedCornerShape(16.dp)).clickable(onClick=onClick), contentAlignment=Alignment.Center){ Icon(Icons.Rounded.PhotoLibrary,"Galeri", tint=Color.White)} }
@Composable private fun SwitchCameraButton(onClick:()->Unit) { Box(Modifier.size(52.dp).clip(CircleShape).background(Color.White.copy(alpha=0.10f)).border(1.dp, Color.White.copy(alpha=0.22f), CircleShape).clickable(onClick=onClick), contentAlignment=Alignment.Center){ Icon(Icons.Rounded.Cameraswitch,"Ganti kamera", tint=Color.White)} }

@Composable private fun ShutterButton(enabled:Boolean, countdown:Int?, burstActive:Boolean, burstCount:Int, burstTotal:Int, onClick:()->Unit) {
    Box(Modifier.size(82.dp).clip(CircleShape).border(4.dp, Color.White.copy(alpha=if(enabled||countdown!=null||burstActive) 0.95f else 0.45f), CircleShape).clickable(enabled=enabled||countdown!=null||burstActive, onClick=onClick), contentAlignment=Alignment.Center) {
        Box(Modifier.size(66.dp).clip(CircleShape).background(when{countdown!=null->MaterialTheme.colorScheme.primary.copy(alpha=0.85f); burstActive->Color(0xFFFF6B6B).copy(alpha=0.9f); enabled->Color.White; else->Color.White.copy(alpha=0.55f)}), contentAlignment=Alignment.Center) {
            when { countdown!=null -> Text("✕", color=Color.Black, fontWeight=FontWeight.Bold); burstActive -> Text("$burstCount/$burstTotal", color=Color.White, fontSize=12.sp, fontWeight=FontWeight.Bold) }
        }
    }
}

private fun analyzeFrame(proxy: ImageProxy, histogramEnabled:Boolean, peakingEnabled:Boolean, lastTs:AtomicLong, onHistogram:(IntArray)->Unit, onPeaking:(BooleanArray,Int,Int)->Unit) {
    try {
        val now = System.currentTimeMillis()
        if (now - lastTs.get() < 100L) return
        lastTs.set(now)
        val yPlane = proxy.planes[0]
        val buf = yPlane.buffer
        val rowStride = yPlane.rowStride
        val pixelStride = yPlane.pixelStride
        val w = proxy.width; val h = proxy.height
        val step = 8 // downsample for performance
        val sw = (w/step).coerceAtLeast(1); val sh = (h/step).coerceAtLeast(1)
        val luma = IntArray(sw*sh)
        var idx = 0
        for (y in 0 until sh) {
            val row = y*step
            for (x in 0 until sw) {
                val col = x*step
                val i = row*rowStride + col*pixelStride
                luma[idx++] = if (i < buf.limit()) (buf.get(i).toInt() and 0xFF) else 0
            }
        }
        if (histogramEnabled) {
            val bytes = ByteArray(luma.size) { (luma[it].coerceIn(0,255)).toByte() }
            onHistogram(luminanceHistogram(bytes, 64))
        }
        if (peakingEnabled) {
            onPeaking(com.liumicam.feature.camera.model.focusPeakingMask(luma, sw, sh, 80), sw, sh)
        }
    } catch (_: Exception) {} finally { proxy.close() }
}

private fun takePhoto(context: Context, imageCapture: ImageCapture, executor: ExecutorService, onFinished: (Boolean, String) -> Unit) {
    val name = "LUMICAM_" + SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(System.currentTimeMillis())
    val contentValues = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, name); put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) { put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/LUMICAM"); put(MediaStore.Images.Media.IS_PENDING, 1) }
    }
    val outputOptions = ImageCapture.OutputFileOptions.Builder(context.contentResolver, MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues).build()
    imageCapture.takePicture(outputOptions, executor, object : ImageCapture.OnImageSavedCallback {
        override fun onError(exception: ImageCaptureException) { ContextCompat.getMainExecutor(context).execute { onFinished(false, "Gagal mengambil foto") } }
        override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) outputFileResults.savedUri?.let { uri -> context.contentResolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null) }
            ContextCompat.getMainExecutor(context).execute { onFinished(true, "Foto disimpan") }
        }
    })
}

private suspend fun captureBurstPhoto(context: Context, imageCapture: ImageCapture, executor: ExecutorService): Boolean = kotlinx.coroutines.suspendCancellableCoroutine { cont ->
    val name = "LUMICAM_BURST_" + SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(System.currentTimeMillis())
    val contentValues = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, name); put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) { put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/LUMICAM"); put(MediaStore.Images.Media.IS_PENDING, 1) }
    }
    val outputOptions = ImageCapture.OutputFileOptions.Builder(context.contentResolver, MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues).build()
    imageCapture.takePicture(outputOptions, executor, object : ImageCapture.OnImageSavedCallback {
        override fun onError(exception: ImageCaptureException) { if (cont.isActive) cont.resume(false, onCancellation = null) }
        override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) outputFileResults.savedUri?.let { uri -> context.contentResolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null) }
            if (cont.isActive) cont.resume(true, onCancellation = null)
        }
    })
}

@Composable private fun PermissionPrompt(onRequest: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement=Arrangement.Center, horizontalAlignment=Alignment.CenterHorizontally) {
        GlassPanel(cornerRadius=24.dp, strong=true) { Column(Modifier.padding(24.dp), horizontalAlignment=Alignment.CenterHorizontally) {
            Text("Izin Kamera Diperlukan", style=MaterialTheme.typography.titleMedium, color=Color.White)
            Spacer(Modifier.height(8.dp))
            Text("LUMICAM membutuhkan akses kamera untuk menampilkan preview real-time dan mengambil foto.", style=MaterialTheme.typography.bodyMedium, color=Color.White.copy(alpha=0.75f))
            Spacer(Modifier.height(16.dp))
            TextButton(onClick=onRequest){Text("Berikan Izin")}
        } }
    }
}
