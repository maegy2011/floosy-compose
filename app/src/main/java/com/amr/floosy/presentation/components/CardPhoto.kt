package com.amr.floosy.presentation.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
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

    /** فك ترميز صورة المعرض مصغّرة لتفادي استهلاك الذاكرة؛ null عند الفشل. */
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

/** حجم الصورة المعروضة داخل الإطار بعد الملاءمة (قبل التكبير). */
private fun baseDisplaySize(bw: Float, bh: Float, boxW: Float, boxH: Float): Pair<Float, Float> {
    val fit = minOf(boxW / bw, boxH / bh)
    return Pair(bw * fit, bh * fit)
}

private fun minCropScale(bw: Float, bh: Float, boxW: Float, boxH: Float): Float {
    val base = baseDisplaySize(bw, bh, boxW, boxH)
    return maxOf(1f, boxW / base.first, boxH / base.second)
}

private fun clampCropOffset(
    offset: Offset,
    scale: Float,
    baseW: Float,
    baseH: Float,
    boxW: Float,
    boxH: Float,
): Offset {
    val maxX = maxOf(0f, (baseW * scale - boxW) / 2f)
    val maxY = maxOf(0f, (baseH * scale - boxH) / 2f)
    return Offset(offset.x.coerceIn(-maxX, maxX), offset.y.coerceIn(-maxY, maxY))
}

/** قص المنطقة الظاهرة داخل الإطار من الصورة ثم تصغيرها لحجم مناسب للتخزين. */
private fun cropToFrame(
    src: Bitmap,
    baseW: Float,
    baseH: Float,
    scale: Float,
    offset: Offset,
    boxW: Float,
    boxH: Float,
): Bitmap {
    val bw = src.width.toFloat()
    val bh = src.height.toFloat()
    val dispW = baseW * scale
    val dispH = baseH * scale
    val left = boxW / 2f + offset.x - dispW / 2f
    val top = boxH / 2f + offset.y - dispH / 2f
    val srcLeft = ((-left) / dispW * bw).toInt().coerceIn(0, maxOf(0, src.width - 1))
    val srcTop = ((-top) / dispH * bh).toInt().coerceIn(0, maxOf(0, src.height - 1))
    val srcW = (boxW / dispW * bw).toInt().coerceIn(1, maxOf(1, src.width - srcLeft))
    val srcH = (boxH / dispH * bh).toInt().coerceIn(1, maxOf(1, src.height - srcTop))
    val cropped = Bitmap.createBitmap(src, srcLeft, srcTop, srcW, srcH)
    if (cropped.width <= CardImageStore.OUTPUT_MAX_WIDTH) return cropped
    val ratio = CardImageStore.OUTPUT_MAX_WIDTH.toFloat() / cropped.width.toFloat()
    val outH = maxOf(1, (cropped.height * ratio).toInt())
    return Bitmap.createScaledBitmap(cropped, CardImageStore.OUTPUT_MAX_WIDTH, outH, true)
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

/** منتقي صورة الكارت: معرض الصور ثم قص أساسي بنسبة وجه الكارت وحفظ نسخة في filesDir. */
@Composable
fun CardPhotoPicker(
    image: String,
    fileName: String,
    onImageChanged: (String) -> Unit,
    modifier: Modifier = Modifier,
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
    onDismiss: () -> Unit,
    onConfirm: (Bitmap) -> Unit,
) {
    val bw = bitmap.width.toFloat()
    val bh = bitmap.height.toFloat()
    var rawScale by remember { mutableStateOf(1f) }
    var rawOffset by remember { mutableStateOf(Offset.Zero) }
    var boxSize by remember { mutableStateOf(IntSize.Zero) }

    val boxW = boxSize.width.toFloat()
    val boxH = boxSize.height.toFloat()
    val hasBox = boxW > 0f && boxH > 0f
    val base = if (hasBox) baseDisplaySize(bw, bh, boxW, boxH) else Pair(bw, bh)
    val minScale = if (hasBox) minCropScale(bw, bh, boxW, boxH) else 1f
    val scale = maxOf(rawScale, minScale)
    val offset = if (hasBox) clampCropOffset(rawOffset, scale, base.first, base.second, boxW, boxH) else rawOffset

    fun applyTransform(factor: Float, pan: Offset) {
        if (!hasBox) return
        val curScale = maxOf(rawScale, minScale)
        val curOffset = clampCropOffset(rawOffset, curScale, base.first, base.second, boxW, boxH)
        val ns = (curScale * factor).coerceIn(minScale, minScale * 5f)
        rawScale = ns
        rawOffset = clampCropOffset(curOffset + pan, ns, base.first, base.second, boxW, boxH)
    }

    Dialog(onDismissRequest = onDismiss) {
        Card {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("قص صورة الكارت", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    "حرّك الصورة بإصبعك أو استخدم أزرار التكبير لضبط الإطار",
                    style = MaterialTheme.typography.bodySmall,
                )
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(CardImageStore.CARD_ASPECT)
                        .clipToBounds()
                        .background(Color.Black)
                        .onSizeChanged { boxSize = it }
                        .pointerInput(boxSize, bitmap) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                applyTransform(zoom, pan)
                            }
                        },
                ) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "معاينة القص",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offset.x
                                translationY = offset.y
                            },
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = { applyTransform(0.8f, Offset.Zero) }) { Text("تصغير −") }
                        TextButton(onClick = { applyTransform(1.25f, Offset.Zero) }) { Text("تكبير +") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = onDismiss) { Text("إلغاء") }
                        TextButton(onClick = {
                            if (!hasBox) {
                                onDismiss()
                            } else {
                                val cropped = cropToFrame(bitmap, base.first, base.second, scale, offset, boxW, boxH)
                                onConfirm(cropped)
                            }
                        }) { Text("حفظ") }
                    }
                }
            }
        }
    }
}
