package com.liumicam.feature.gallery

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.liumicam.core.ui.components.GlassPanel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class MediaItem(val uri: Uri, val date: Long, val isVideo: Boolean)

@Composable
fun GalleryScreen(onBack: () -> Unit, onEdit: (Uri) -> Unit = {}) {
    val context = LocalContext.current
    val permission = remember { requiredReadPermission() }
    var hasPermission by remember { mutableStateOf(hasReadPermission(context, permission)) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        hasPermission = hasReadPermission(context, permission)
    }
    var items by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var selected by remember { mutableStateOf<MediaItem?>(null) }
    var pendingDelete by remember { mutableStateOf<MediaItem?>(null) }

    LaunchedEffect(hasPermission) {
        if (!hasPermission) launcher.launch(permission)
        else items = queryMedia(context)
    }

    Column(Modifier.fillMaxSize().background(Color.Black).padding(16.dp)) {
        GlassPanel(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, contentDescription = "Kembali", tint = Color.White) }
                Text("LUMI VAULT", style = MaterialTheme.typography.titleMedium, color = Color.White)
            }
        }
        Spacer(Modifier.height(12.dp))
        when {
            !hasPermission -> EmptyState("Izin media diperlukan", "Berikan izin untuk menampilkan foto dan video LUMICAM.")
            items.isEmpty() -> EmptyState("Galeri kosong", "Foto dan video yang kamu ambil akan muncul di sini.")
            else -> LazyVerticalGrid(columns = GridCells.Adaptive(minSize = 110.dp), contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(items, key = { it.uri.toString() }) { item ->
                    Box(Modifier.aspectRatio(1f).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.06f)).clickable { selected = item }) {
                        AsyncImage(model = item.uri, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        if (item.isVideo) Text("VIDEO", color = Color.White, style = MaterialTheme.typography.labelLarge, modifier = Modifier.align(Alignment.BottomStart).padding(8.dp))
                    }
                }
            }
        }
    }

    selected?.let { item ->
        AlertDialog(
            onDismissRequest = { selected = null },
            confirmButton = {
                Row {
                    if (!item.isVideo) TextButton(onClick = { val u = item.uri; selected = null; onEdit(u) }) { Text("Edit") }
                    TextButton(onClick = { shareMedia(context, item) }) { Icon(Icons.Rounded.Share, null); Text(" Bagikan") }
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { pendingDelete = item }) { Icon(Icons.Rounded.Delete, null); Text(" Hapus") }
                    TextButton(onClick = { selected = null }) { Text("Tutup") }
                }
            },
            title = { Text(if (item.isVideo) "Video" else "Foto") },
            text = { AsyncImage(model = item.uri, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth().height(320.dp).clip(RoundedCornerShape(12.dp))) }
        )
    }

    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            confirmButton = {
                TextButton(onClick = {
                    runCatching { context.contentResolver.delete(item.uri, null, null) }
                    pendingDelete = null
                    selected = null
                    items = items.filterNot { it.uri == item.uri }
                }) { Text("Hapus") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Batal") } },
            title = { Text("Hapus media?") },
            text = { Text("File ini akan dihapus dari perangkat. Tindakan ini tidak dapat dibatalkan.") }
        )
    }
}

@Composable
private fun EmptyState(title: String, message: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        GlassPanel(cornerRadius = 20.dp) {
            Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                Spacer(Modifier.height(8.dp))
                Text(message, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.75f))
            }
        }
    }
}

private fun requiredReadPermission(): Array<String> = if (Build.VERSION.SDK_INT >= 33) {
    arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO)
} else arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)

private fun hasReadPermission(context: Context, permissions: Array<String>): Boolean =
    permissions.all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }

private suspend fun queryMedia(context: Context): List<MediaItem> = withContext(Dispatchers.IO) {
    val result = mutableListOf<MediaItem>()
    fun query(collection: Uri, isVideo: Boolean) {
        val projection = arrayOf(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DATE_ADDED)
        context.contentResolver.query(collection, projection, null, null, "${MediaStore.MediaColumns.DATE_ADDED} DESC")?.use { c ->
            val idCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            val dateCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_ADDED)
            while (c.moveToNext()) {
                val id = c.getLong(idCol)
                val date = c.getLong(dateCol)
                result += MediaItem(ContentUris.withAppendedId(collection, id), date, isVideo)
            }
        }
    }
    query(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, false)
    query(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, true)
    result.sortedByDescending { it.date }
}

private fun shareMedia(context: Context, item: MediaItem) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = if (item.isVideo) "video/*" else "image/jpeg"
        putExtra(Intent.EXTRA_STREAM, item.uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Bagikan media"))
}
