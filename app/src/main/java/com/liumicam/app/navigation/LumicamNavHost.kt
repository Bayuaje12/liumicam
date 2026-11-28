package com.liumicam.app.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import android.net.Uri
import com.liumicam.feature.camera.CameraScreen
import com.liumicam.feature.editor.EditorScreen
import com.liumicam.feature.gallery.GalleryScreen

object Routes {
    const val CAMERA = "camera"
    const val GALLERY = "gallery"
    const val SETTINGS = "settings"
    const val EDITOR = "editor/{uri}"
    fun editor(uri: String) = "editor/${Uri.encode(uri)}"
}

@Composable
fun LumicamNavHost() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = Routes.CAMERA) {
        composable(Routes.CAMERA) {
            CameraScreen(
                onOpenGallery = { navController.navigate(Routes.GALLERY) },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) }
            )
        }
        composable(Routes.GALLERY) { GalleryScreen(onBack = { navController.popBackStack() }, onEdit = { uri -> navController.navigate(Routes.editor(uri.toString())) }) }
        composable(Routes.EDITOR) { backStackEntry ->
            val uri = backStackEntry.arguments?.getString("uri")?.let { Uri.decode(it) } ?: ""
            EditorScreen(photoUri = uri, onBack = { navController.popBackStack() })
        }
        composable(Routes.SETTINGS) { PlaceholderScreen("Settings", "Pengaturan kamera akan diimplementasikan pada fase berikutnya.") }
    }
}

@Composable
private fun PlaceholderScreen(title: String, message: String) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
        Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 12.dp))
    }
}
