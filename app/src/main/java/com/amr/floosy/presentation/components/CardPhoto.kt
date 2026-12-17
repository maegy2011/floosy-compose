package com.amr.floosy.presentation.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * تخزين صور الكروت: نسخة محفوظة في filesDir باسم الملف، والحقل `image` يحتفظ
 * باسم الملف (أو مسار مطلق قديم). الصور تُقص بنسبة 1.586 الخاصة بوجه الكارت.
 */
object CardImageStore {
    const val CARD_ASPECT = 1.586f
    const val OUTPUT_MAX_WIDTH = 1200

    /** مسار الصورة الفعلي على القرص، أو null لو غير موجودة. */
    fun resolve(context: Context, image: String): File? {
        if (image.isBlank()) return null
        val f = if (image.startsWith("/")) File(image) else File(context.filesDir, image)
        return if (f.exists()) f else null
    }

    /** حفظ صورة الكارت في filesDir وإرجاع اسم الملف المخزَّن في حقل image. */
    fun saveCardBitmap(context: Context, bitmap: Bitmap, fileName: String): String {
        val safe = if (fileName.endsWith(".jpg")) fileName else "$fileName.jpg"
        val out = File(context.filesDir, safe)
        FileOutputStream(out).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, stream)
        }
        return safe
    }

    /**
     * فك ترميز صورة المعرض مصغّرة لتفادي استهلاك الذاكرة؛ null عند الفشل.
     * ImageDecoder يطبّق اتجاه EXIF تلقائيًا.
     */
    fun decodeUri(context: Context, uri: Uri, maxSide: Int = 2400): Bitmap? {
        return try {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val maxDim = maxOf(info.size.width, info.size.height)
                var sample = 1
                while (maxSide > 0 && maxDim / sample > maxSide) sample *= 2
                decoder.setTargetSampleSize(sample)
            }
        } catch (e: Exception) {
            null
        }
    }
}

/** عرض صورة كارت من الحقل image (اسم ملف أو مسار) عبر Coil مع بديل عند غيابها. */
@Composable
fun CardImage(
    image: String,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    contentScale: ContentScale = ContentScale.Crop,
    placeholder: String = "لا صورة",
) {
    val context = LocalContext.current
    val file = remember(image, context) { CardImageStore.resolve(context, image) }
    if (file != null) {
        AsyncImage(
            model = ImageRequest.Builder(context).data(file).build(),
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale,
        )
    } else {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text(
                placeholder,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * منتقي صورة الكارت: معرض الصور ثم استوديو القص بنسبة aspect (وجه الكارت أو مربع)
 * وحفظ نسخة JPEG في filesDir.
 */
@Composable
fun CardPhotoPicker(
    image: String,
    fileName: String,
    onImageChanged: (String) -> Unit,
    modifier: Modifier = Modifier,
    aspect: Float = CardImageStore.CARD_ASPECT,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var errorText by remember { mutableStateOf("") }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val bmp = withContext(Dispatchers.IO) { CardImageStore.decodeUri(context, uri) }
                if (bmp != null) {
                    errorText = ""
                    pendingBitmap = bmp
                } else {
                    errorText = "تعذر قراءة الصورة"
                }
            }
        }
    }

    Column(modifier = modifier) {
        CardImage(
            image = image,
            contentDescription = "صورة الكارت",
            modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(12.dp)),
        )
        Spacer(Modifier.height(8.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(onClick = {
                launcher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            }) { Text("اختيار صورة") }
            if (image.isNotBlank()) {
                TextButton(onClick = { onImageChanged("") }) { Text("إزالة الصورة") }
            }
        }
        if (errorText.isNotBlank()) {
            Text(errorText, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }

    pendingBitmap?.let { bmp ->
        CropDialog(
            bitmap = bmp,
            aspect = aspect,
            onDismiss = { pendingBitmap = null },
            onConfirm = { cropped ->
                scope.launch {
                    val saved = withContext(Dispatchers.IO) {
                        CardImageStore.saveCardBitmap(context, cropped, fileName)
                    }
                    pendingBitmap = null
                    onImageChanged(saved)
                }
            },
        )
    }
}

@Composable
private fun CropDialog(
    bitmap: Bitmap,
    aspect: Float,
    onDismiss: () -> Unit,
    onConfirm: (Bitmap) -> Unit,
) {
    CropStudio(
        bitmap = bitmap,
        aspect = aspect,
        onCancel = onDismiss,
        onDone = onConfirm,
    )
}
