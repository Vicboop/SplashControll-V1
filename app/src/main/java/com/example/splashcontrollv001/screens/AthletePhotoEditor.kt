package com.example.splashcontrollv001.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

@Composable
internal fun AthletePhotoEditor(
    photo: String,
    enabled: Boolean,
    onLoadingChange: (Boolean) -> Unit,
    onPhotoChange: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val bitmap = remember(photo) {
        runCatching {
            val bytes = Base64.decode(photo, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch {
            loading = true
            onLoadingChange(true)
            error = ""
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val resolver = context.contentResolver
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                    val options = BitmapFactory.Options().apply {
                        inSampleSize = athletePhotoSampleSize(bounds.outWidth, bounds.outHeight)
                    }
                    val original = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
                        ?: error("Imagem indisponível")
                    val scale = minOf(256f / original.width, 256f / original.height, 1f)
                    val scaled = if (scale < 1f) Bitmap.createScaledBitmap(original,
                        (original.width * scale).toInt().coerceAtLeast(1),
                        (original.height * scale).toInt().coerceAtLeast(1), true) else original
                    try {
                        val output = ByteArrayOutputStream()
                        check(scaled.compress(Bitmap.CompressFormat.JPEG, 80, output))
                        Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
                    } finally {
                        if (scaled !== original) scaled.recycle()
                        original.recycle()
                    }
                }
            }
            result.onSuccess(onPhotoChange).onFailure { error = "Não foi possível abrir a fotografia. Escolhe outra imagem." }
            loading = false
            onLoadingChange(false)
        }
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(Modifier.size(76.dp).clip(CircleShape).background(Color(0xFFFFE4DC))
            .clickable(enabled = enabled && !loading) { picker.launch("image/*") }, contentAlignment = Alignment.Center) {
            if (bitmap != null) Image(bitmap.asImageBitmap(), "Fotografia do atleta", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            else Icon(Icons.Filled.AddAPhoto, "Adicionar fotografia", tint = Color(0xFFD72638))
            if (loading) CircularProgressIndicator(Modifier.size(28.dp), color = Color(0xFFD72638))
        }
        Column {
            TextButton(enabled = enabled && !loading, onClick = { picker.launch("image/*") }) {
                Text(if (photo.isBlank()) "Adicionar fotografia" else "Alterar fotografia", color = Color(0xFFD72638), fontWeight = FontWeight.Bold)
            }
            if (photo.isNotBlank()) TextButton(enabled = enabled && !loading, onClick = { onPhotoChange(""); error = "" }) {
                Text("Remover fotografia", color = Color(0xFF2C1A1D), fontSize = 12.sp)
            }
        }
    }
    if (error.isNotBlank()) Text(error, color = Color(0xFFD72638), fontSize = 12.sp)
}

internal fun athletePhotoSampleSize(width: Int, height: Int): Int {
    require(width > 0 && height > 0) { "Dimensões da fotografia inválidas" }
    // BitmapFactory.Options starts at zero; calculate with a positive divisor.
    var sampleSize = 1
    while (maxOf(width, height) / sampleSize > 512) sampleSize *= 2
    return sampleSize
}
