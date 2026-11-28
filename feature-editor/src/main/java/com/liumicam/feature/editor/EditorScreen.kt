package com.liumicam.feature.editor

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Redo
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Rotate90DegreesCw
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.liumicam.core.ui.components.GlassPanel
import com.liumicam.feature.editor.model.Adjustments
import com.liumicam.feature.editor.model.CropAspect
import com.liumicam.feature.editor.model.EditorState
import com.liumicam.feature.editor.model.FilterType
import com.liumicam.feature.editor.model.clampIntensity
import com.liumicam.feature.editor.model.cropRectForAspect
import com.liumicam.feature.editor.model.exportFileName
import com.liumicam.feature.editor.model.rotate90
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min
import java.io.OutputStream
import kotlin.math.roundToInt

private enum class Tool { ADJUST, FILTER, CROP }

@Composable
fun EditorScreen(photoUri: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var current by remember { mutableStateOf(EditorState()) }
    val undoStack = remember { ArrayDeque<EditorState>() }
    val redoStack = remember { ArrayDeque<EditorState>() }
    var version by remember { mutableIntStateOf(0) }
    var sourcePreview by remember { mutableStateOf<Bitmap?>(null) }
    var rendered by remember { mutableStateOf<Bitmap?>(null) }
    var loading by remember { mutableStateOf(true) }
    var exporting by remember { mutableStateOf(false) }
    var compare by remember { mutableStateOf(false) }
    var tool by remember { mutableStateOf(Tool.ADJUST) }
    var selectedAdj by remember { mutableStateOf("Brightness") }
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    fun apply(next: EditorState) {
        if (next == current) return
        undoStack.addLast(current)
        redoStack.clear()
        current = next
        version++
    }
    fun undo() { val p = undoStack.removeLastOrNull() ?: return; redoStack.addLast(current); current = p; version++ }
    fun redo() { val n = redoStack.removeLastOrNull() ?: return; undoStack.addLast(current); current = n; version++ }
    fun resetAll() { if (current == EditorState()) return; undoStack.addLast(current); redoStack.clear(); current = EditorState(); version++ }

    LaunchedEffect(photoUri) {
        loading = true
        sourcePreview = withContext(Dispatchers.IO) { loadBitmap(context, Uri.parse(photoUri), 1440) }
        loading = false
    }
    LaunchedEffect(sourcePreview, current, version) {
        val src = sourcePreview ?: return@LaunchedEffect
        rendered = withContext(Dispatchers.Default) { renderPreview(src, current) }
    }

    Column(Modifier.fillMaxSize().background(Color.Black).padding(12.dp)) {
        GlassPanel(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, "Kembali", tint = Color.White) }
                Text("LUMI EDIT", color = Color.White, style = MaterialTheme.typography.titleMedium)
                Row {
                    IconButton(onClick = { undo() }, enabled = undoStack.isNotEmpty()) { Icon(Icons.Rounded.Undo, "Undo", tint = if (undoStack.isNotEmpty()) Color.White else Color.Gray) }
                    IconButton(onClick = { redo() }, enabled = redoStack.isNotEmpty()) { Icon(Icons.Rounded.Redo, "Redo", tint = if (redoStack.isNotEmpty()) Color.White else Color.Gray) }
                    IconButton(onClick = {
                        if (exporting) return@IconButton
                        exporting = true
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) { exportEdited(context, Uri.parse(photoUri), current) }
                            exporting = false
                            Toast.makeText(context, if (ok) "Hasil edit disimpan" else "Gagal menyimpan", Toast.LENGTH_SHORT).show()
                        }
                    }) { if (exporting) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) else Icon(Icons.Rounded.Save, "Simpan", tint = MaterialTheme.colorScheme.primary) }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Box(
            Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(18.dp)).background(Color(0xFF11161C))
                .pointerInput(Unit) { detectTransformGestures { _, pan, zoom, _ -> scale = (scale * zoom).coerceIn(1f, 4f); offsetX += pan.x; offsetY += pan.y } },
            contentAlignment = Alignment.Center
        ) {
            when {
                loading -> CircularProgressIndicator()
                compare -> sourcePreview?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize().graphicsLayer(scaleX=scale, scaleY=scale, translationX=offsetX, translationY=offsetY), contentScale = ContentScale.Fit) }
                rendered != null -> Image(rendered!!.asImageBitmap(), null, Modifier.fillMaxSize().graphicsLayer(scaleX=scale, scaleY=scale, translationX=offsetX, translationY=offsetY), contentScale = ContentScale.Fit)
                else -> Text("Gagal memuat foto", color = Color.White)
            }
            IconButton(onClick = { compare = !compare }, modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)) { Icon(Icons.Rounded.Compare, "Before/After", tint = if (compare) MaterialTheme.colorScheme.primary else Color.White) }
        }

        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            ToolChip("Adjust", tool == Tool.ADJUST) { tool = Tool.ADJUST }
            ToolChip("Filter", tool == Tool.FILTER) { tool = Tool.FILTER }
            ToolChip("Crop", tool == Tool.CROP) { tool = Tool.CROP }
            TextButton(onClick = { resetAll() }) { Icon(Icons.Rounded.Refresh, null); Text(" Reset") }
        }

        GlassPanel(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
            Column(Modifier.padding(12.dp)) {
                when (tool) {
                    Tool.ADJUST -> AdjustmentPanel(current, selectedAdj, onSelect = { selectedAdj = it }, onChange = { apply(it) })
                    Tool.FILTER -> FilterPanel(current, onChange = { apply(it) })
                    Tool.CROP -> CropPanel(current, onChange = { apply(it) })
                }
            }
        }
    }
}


@Composable private fun ToolChip(label:String, selected:Boolean, onClick:()->Unit) {
    Box(Modifier.clip(RoundedCornerShape(14.dp)).background(if(selected) Color.White.copy(alpha=0.16f) else Color.Transparent).clickable(onClick=onClick).padding(horizontal=14.dp, vertical=8.dp)) {
        Text(label, color = if(selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha=0.8f))
    }
}

@Composable private fun AdjustmentPanel(state: EditorState, selected: String, onSelect:(String)->Unit, onChange:(EditorState)->Unit) {
    val items = listOf("Brightness","Contrast","Saturation","Temperature","Tint","Highlights","Shadows","Sharpness","Vignette","Blur")
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { items(items) { name ->
        val active = name == selected
        Box(Modifier.clip(RoundedCornerShape(12.dp)).background(if(active) Color.White.copy(alpha=0.16f) else Color.Transparent).clickable{onSelect(name)}.padding(horizontal=10.dp, vertical=8.dp)) {
            Text(name, color=if(active) MaterialTheme.colorScheme.primary else Color.White, style=MaterialTheme.typography.labelLarge)
        }
    } }
    Spacer(Modifier.height(8.dp))
    fun getVal(s:EditorState): Float = when(selected){ "Brightness"->s.adjustments.brightness; "Contrast"->s.adjustments.contrast; "Saturation"->s.adjustments.saturation; "Temperature"->s.adjustments.temperature; "Tint"->s.adjustments.tint; "Highlights"->s.adjustments.highlights; "Shadows"->s.adjustments.shadows; "Sharpness"->s.adjustments.sharpness; "Vignette"->s.adjustments.vignette; else->s.adjustments.blur }
    val range = if(selected in listOf("Sharpness","Vignette","Blur")) 0f..1f else -1f..1f
    var draft by remember(selected, state) { mutableFloatStateOf(getVal(state)) }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(selected, color=Color.White); Text(if(range.start<0f) fmt(draft) else pct(draft), color=MaterialTheme.colorScheme.primary) }
    Slider(value=draft, onValueChange={ draft = it }, onValueChangeFinished={
        val a = state.adjustments
        val na = when(selected){ "Brightness"->a.copy(brightness=draft); "Contrast"->a.copy(contrast=draft); "Saturation"->a.copy(saturation=draft); "Temperature"->a.copy(temperature=draft); "Tint"->a.copy(tint=draft); "Highlights"->a.copy(highlights=draft); "Shadows"->a.copy(shadows=draft); "Sharpness"->a.copy(sharpness=draft); "Vignette"->a.copy(vignette=draft); else->a.copy(blur=draft) }
        onChange(state.copy(adjustments=na))
    }, valueRange = range, colors = SliderDefaults.colors(thumbColor=MaterialTheme.colorScheme.primary, activeTrackColor=MaterialTheme.colorScheme.primary))
}

@Composable private fun FilterPanel(state: EditorState, onChange:(EditorState)->Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { items(FilterType.entries.toList()) { f ->
        val sel = f == state.filter
        Box(Modifier.clip(RoundedCornerShape(12.dp)).background(if(sel) Color.White.copy(alpha=0.16f) else Color.White.copy(alpha=0.06f)).clickable{ onChange(state.copy(filter=f)) }.padding(horizontal=12.dp, vertical=10.dp)) {
            Text(f.label, color = if(sel) MaterialTheme.colorScheme.primary else Color.White)
        }
    } }
    Spacer(Modifier.height(8.dp))
    var draft by remember(state.filter) { mutableIntStateOf(state.filterIntensity) }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("Intensity", color=Color.White); Text("${draft}%", color=MaterialTheme.colorScheme.primary) }
    Slider(value=draft.toFloat(), onValueChange={ draft = clampIntensity(it.roundToInt()) }, onValueChangeFinished={ onChange(state.copy(filterIntensity=draft)) }, valueRange=0f..100f, colors = SliderDefaults.colors(thumbColor=MaterialTheme.colorScheme.primary, activeTrackColor=MaterialTheme.colorScheme.primary))
}

@Composable private fun CropPanel(state: EditorState, onChange:(EditorState)->Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { items(CropAspect.entries.toList()) { a ->
        val sel = a == state.cropAspect
        Box(Modifier.clip(RoundedCornerShape(12.dp)).background(if(sel) Color.White.copy(alpha=0.16f) else Color.White.copy(alpha=0.06f)).clickable{ onChange(state.copy(cropAspect=a)) }.padding(horizontal=12.dp, vertical=10.dp)) { Text(a.label, color=if(sel) MaterialTheme.colorScheme.primary else Color.White) }
    } }
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick={ onChange(state.copy(rotationDegrees = rotate90(state.rotationDegrees))) }) { Icon(Icons.Rounded.Rotate90DegreesCw, null); Text(" Rotate") }
        TextButton(onClick={ onChange(state.copy(flipH = !state.flipH)) }) { Text("Flip H") }
        TextButton(onClick={ onChange(state.copy(flipV = !state.flipV)) }) { Text("Flip V") }
    }
    Text("Crop aspect diterapkan pada preview/export. Perspective correction: belum tersedia di fase ini.", color=Color.White.copy(alpha=0.55f), style=MaterialTheme.typography.bodyMedium)
}

private fun fmt(v:Float): String = String.format("%+.2f", v)
private fun pct(v:Float): String = "${(v*100).roundToInt()}%"

private fun loadBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? {
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val srcW = bounds.outWidth; val srcH = bounds.outHeight
        if (srcW <= 0 || srcH <= 0) return null
        var sample = 1
        while (srcW / sample > maxDim || srcH / sample > maxDim) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample; inPreferredConfig = Bitmap.Config.ARGB_8888 }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
    } catch (_: Exception) { null }
}

private fun renderPreview(src: Bitmap, state: EditorState): Bitmap {
    val transformed = applyTransform(src, state, forExport = false)
    val adjusted = applyAdjustments(transformed, state.adjustments, state.filter, state.filterIntensity)
    if (transformed !== src && transformed !== adjusted) transformed.recycle()
    return adjusted
}

private fun applyTransform(src: Bitmap, state: EditorState, forExport: Boolean): Bitmap {
    val matrix = Matrix()
    if (state.flipH) { matrix.postScale(-1f, 1f) }
    if (state.flipV) { matrix.postScale(1f, -1f) }
    if (state.rotationDegrees != 0) matrix.postRotate(state.rotationDegrees.toFloat())
    val rotated = Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
    val r = cropRectForAspect(rotated.width, rotated.height, state.cropAspect)
    return try { Bitmap.createBitmap(rotated, r[0], r[1], r[2], r[3]) } catch (_: Exception) { rotated } finally { if (rotated.width != r[2] || rotated.height != r[3]) rotated.recycle() }
}

private fun applyAdjustments(src: Bitmap, adj: Adjustments, filter: FilterType, filterIntensity: Int): Bitmap {
    var bmp = src.copy(Bitmap.Config.ARGB_8888, true)
    val cm = ColorMatrix()
    // contrast
    val c = 1f + adj.contrast
    val translate = (-.5f * c + .5f) * 255f
    cm.postConcat(ColorMatrix(floatArrayOf(c,0f,0f,0f,translate, 0f,c,0f,0f,translate, 0f,0f,c,0f,translate, 0f,0f,0f,1f,0f)))
    // brightness
    val b = adj.brightness * 255f
    cm.postConcat(ColorMatrix(floatArrayOf(1f,0f,0f,0f,b, 0f,1f,0f,0f,b, 0f,0f,1f,0f,b, 0f,0f,0f,1f,0f)))
    // saturation
    val sat = ColorMatrix(); sat.setSaturation(1f + adj.saturation); cm.postConcat(sat)
    // temperature/tint
    val temp = adj.temperature * 30f
    val tint = adj.tint * 30f
    cm.postConcat(ColorMatrix(floatArrayOf(1f,0f,0f,0f,temp, 0f,1f,0f,0f,tint, 0f,0f,1f,0f,-temp, 0f,0f,0f,1f,0f)))
    // filter
    cm.postConcat(filterMatrix(filter, filterIntensity))

    val out = Bitmap.createBitmap(bmp.width, bmp.height, Bitmap.Config.ARGB_8888)
    Canvas(out).drawBitmap(bmp, 0f, 0f, Paint().apply { colorFilter = ColorMatrixColorFilter(cm); isFilterBitmap = true })
    if (out !== bmp) bmp.recycle()
    bmp = out

    if (adj.highlights != 0f || adj.shadows != 0f) bmp = applyHighlightsShadows(bmp, adj.highlights, adj.shadows)
    if (adj.vignette > 0f) bmp = applyVignette(bmp, adj.vignette)
    if (adj.sharpness > 0f) bmp = applySharpenSimple(bmp, adj.sharpness)
    if (adj.blur > 0f) bmp = applyBoxBlur(bmp, (adj.blur * 6f).roundToInt().coerceAtLeast(1))
    return bmp
}

private fun filterMatrix(filter: FilterType, intensity: Int): ColorMatrix {
    val t = intensity / 100f
    val m = when(filter) {
        FilterType.NATURAL -> ColorMatrix()
        FilterType.VIVID -> { val cm = ColorMatrix(); cm.setSaturation(1.4f); cm }
        FilterType.CINEMATIC -> ColorMatrix(floatArrayOf(1.1f,0f,0f,0f,-10f, 0f,1.05f,0f,0f,0f, 0f,0f,0.95f,0f,10f, 0f,0f,0f,1f,0f))
        FilterType.VINTAGE -> ColorMatrix(floatArrayOf(0.9f,0.1f,0.1f,0f,10f, 0.05f,0.85f,0.05f,0f,5f, 0.1f,0.1f,0.7f,0f,0f, 0f,0f,0f,1f,0f))
        FilterType.WARM -> ColorMatrix(floatArrayOf(1.05f,0f,0f,0f,12f, 0f,1f,0f,0f,4f, 0f,0f,0.95f,0f,-8f, 0f,0f,0f,1f,0f))
        FilterType.COOL -> ColorMatrix(floatArrayOf(0.95f,0f,0f,0f,-8f, 0f,1f,0f,0f,0f, 0f,0f,1.08f,0f,12f, 0f,0f,0f,1f,0f))
        FilterType.SOFT -> ColorMatrix(floatArrayOf(1f,0f,0f,0f,8f, 0f,1f,0f,0f,8f, 0f,0f,1f,0f,8f, 0f,0f,0f,1f,0f))
        FilterType.MONO -> { val cm = ColorMatrix(); cm.setSaturation(0f); cm }
        FilterType.NIGHT -> ColorMatrix(floatArrayOf(0.9f,0f,0f,0f,-20f, 0f,0.95f,0f,0f,-10f, 0f,0f,1.2f,0f,15f, 0f,0f,0f,1f,0f))
    }
    if (t >= 1f) return m
    val id = ColorMatrix()
    val out = FloatArray(20)
    val a = m.array; val b = id.array
    for (i in 0 until 20) out[i] = b[i] + (a[i]-b[i]) * t
    return ColorMatrix(out)
}

private fun applyHighlightsShadows(src: Bitmap, highlights: Float, shadows: Float): Bitmap {
    val w=src.width; val h=src.height; val pixels = IntArray(w*h)
    src.getPixels(pixels,0,w,0,0,w,h)
    for (i in pixels.indices) {
        val c = pixels[i]; val a = c ushr 24; var r=(c shr 16) and 255; var g=(c shr 8) and 255; var bl=c and 255
        val lum = (0.299*r.toDouble() + 0.587*g.toDouble() + 0.114*bl.toDouble()) / 255.0
        val factor = when {
            lum > 0.6 -> 1f + highlights * ((lum - 0.6) / 0.4).toFloat()
            lum < 0.4 -> 1f + shadows * ((0.4 - lum) / 0.4).toFloat()
            else -> 1f
        }
        r = (r*factor).roundToInt().coerceIn(0,255); g=(g*factor).roundToInt().coerceIn(0,255); bl=(bl*factor).roundToInt().coerceIn(0,255)
        pixels[i] = (a shl 24) or (r shl 16) or (g shl 8) or bl
    }
    val out = Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888); out.setPixels(pixels,0,w,0,0,w,h); src.recycle(); return out
}

private fun applyVignette(src: Bitmap, strength: Float): Bitmap {
    val w=src.width; val h=src.height; val pixels = IntArray(w*h)
    src.getPixels(pixels,0,w,0,0,w,h)
    val cx=w/2f; val cy=h/2f; val maxD = kotlin.math.sqrt(cx*cx+cy*cy)
    for (y in 0 until h) for (x in 0 until w) {
        val i=y*w+x; val c=pixels[i]; val a=c ushr 24; var r=(c shr 16) and 255; var g=(c shr 8) and 255; var b=c and 255
        val dx=x-cx; val dy=y-cy; val d = kotlin.math.sqrt(dx*dx+dy*dy)/maxD
        val f = (1f - strength * d * d).coerceIn(0f,1f)
        r=(r*f).roundToInt(); g=(g*f).roundToInt(); b=(b*f).roundToInt()
        pixels[i]=(a shl 24) or (r shl 16) or (g shl 8) or b
    }
    val out = Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888); out.setPixels(pixels,0,w,0,0,w,h); src.recycle(); return out
}

private fun applySharpenSimple(src: Bitmap, amount: Float): Bitmap {
    // simple sharpen by blending with a lightly blurred negative; keep lightweight
    val blurred = applyBoxBlur(src.copy(Bitmap.Config.ARGB_8888, true), 1)
    val w=src.width; val h=src.height; val p=IntArray(w*h); val bp=IntArray(w*h)
    src.getPixels(p,0,w,0,0,w,h); blurred.getPixels(bp,0,w,0,0,w,h)
    for (i in p.indices) {
        val a=p[i] ushr 24; val r=((p[i] shr 16) and 255); val g=((p[i] shr 8) and 255); val b=(p[i] and 255)
        val br=((bp[i] shr 16) and 255); val bg=((bp[i] shr 8) and 255); val bb=(bp[i] and 255)
        val nr=(r + (r-br)*amount).roundToInt().coerceIn(0,255)
        val ng=(g + (g-bg)*amount).roundToInt().coerceIn(0,255)
        val nb=(b + (b-bb)*amount).roundToInt().coerceIn(0,255)
        p[i]=(a shl 24) or (nr shl 16) or (ng shl 8) or nb
    }
    val out=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888); out.setPixels(p,0,w,0,0,w,h); src.recycle(); blurred.recycle(); return out
}

private fun applyBoxBlur(src: Bitmap, radius: Int): Bitmap {
    if (radius <= 0) return src
    val w=src.width; val h=src.height; val inP=IntArray(w*h); val outP=IntArray(w*h)
    src.getPixels(inP,0,w,0,0,w,h)
    val div = radius*2+1
    for (y in 0 until h) for (x in 0 until w) {
        var r=0; var g=0; var b=0; var count=0
        for (ky in -radius..radius) { val yy=(y+ky).coerceIn(0,h-1); for (kx in -radius..radius) { val xx=(x+kx).coerceIn(0,w-1); val c=inP[yy*w+xx]; r+=(c shr 16) and 255; g+=(c shr 8) and 255; b+=c and 255; count++ } }
        val a=inP[y*w+x] ushr 24
        outP[y*w+x]=(a shl 24) or ((r/count) shl 16) or ((g/count) shl 8) or (b/count)
    }
    val out=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888); out.setPixels(outP,0,w,0,0,w,h); src.recycle(); return out
}

private fun exportEdited(context: Context, sourceUri: Uri, state: EditorState): Boolean {
    return try {
        val src = loadBitmap(context, sourceUri, 4096) ?: return false
        val transformed = applyTransform(src, state, forExport = true)
        val edited = applyAdjustments(transformed, state.adjustments, state.filter, state.filterIntensity)
        if (transformed !== edited) transformed.recycle()
        val name = exportFileName(System.currentTimeMillis())
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/LUMICAM/Edited")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
        context.contentResolver.openOutputStream(uri)?.use { os: OutputStream -> edited.compress(Bitmap.CompressFormat.JPEG, 92, os) } ?: return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            context.contentResolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
        }
        edited.recycle(); src.recycle()
        true
    } catch (_: Exception) { false }
}
