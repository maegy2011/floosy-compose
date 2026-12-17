package com.amr.floosy.presentation.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.max
import kotlin.math.roundToInt

private const val ZOOM_MIN = 0.5f
private const val ZOOM_MAX = 3f
private const val DEFAULT_TINT_ALPHA = 0.35f

/** ألوان طبقة التلوين الاختيارية. */
private val TINT_PRESETS = listOf(
    Color(0xFFE53935),
    Color(0xFF1E88E5),
    Color(0xFF43A047),
    Color(0xFFFDD835),
    Color(0xFF8E24AA),
    Color(0xFFFB8C00),
)

/** تحديد إزاحة الصورة داخل الإطار بحيث لا تخرج عن حدود الملاءمة. */
private fun clampOffset(
    offset: Offset,
    zoom: Float,
    baseW: Float,
    baseH: Float,
    frameW: Float,
    frameH: Float,
): Offset {
    val maxX = max(0f, (baseW * zoom - frameW) / 2f)
    val maxY = max(0f, (baseH * zoom - frameH) / 2f)
    return Offset(offset.x.coerceIn(-maxX, maxX), offset.y.coerceIn(-maxY, maxY))
}

/**
 * استوديو القص: معاينة بملء الشاشة مع إطار بنسبة ثابتة، تدوير 90°، قلب أفقي،
 * شريط تكبير 0.5x..3x، سحب للتحريك باللمس، وطبقة تلوين اختيارية.
 * الناتج صورة بنسبة aspect وبعرض أقصى 1200 بكسل.
 */
@Composable
fun CropStudio(
    bitmap: Bitmap,
    aspect: Float = 1.586f,
    onCancel: () -> Unit,
    onDone: (Bitmap) -> Unit,
    circleMask: Boolean = false,
    onDelete: (() -> Unit)? = null,
    title: String = "قص الصورة",
) {
    // وضع أيقونة البنك (circleMask) مربع دائمًا ويُقص دائرة شفافة في الناتج.
    val safeAspect = if (circleMask) 1f else if (aspect > 0f) aspect else 1f
    var working by remember(bitmap) { mutableStateOf(bitmap) }
    var zoom by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var previewSize by remember { mutableStateOf(IntSize.Zero) }
    var tintEnabled by remember { mutableStateOf(false) }
    var tintColor by remember { mutableStateOf(TINT_PRESETS[0]) }
    var tintAlpha by remember { mutableStateOf(DEFAULT_TINT_ALPHA) }

    val imageBitmap: ImageBitmap = remember(working) { working.asImageBitmap() }

    val boxW = previewSize.width.toFloat()
    val boxH = previewSize.height.toFloat()
    val hasPreview = boxW > 0f && boxH > 0f

    // إطار القص: 88% من العرض و82% من الارتفاع كحد أقصى، بنسبة aspect.
    val frameSize = remember(boxW, boxH, safeAspect) {
        if (boxW <= 0f || boxH <= 0f) {
            Pair(0f, 0f)
        } else {
            var fw = boxW * 0.88f
            var fh = fw / safeAspect
            if (fh > boxH * 0.82f) {
                fh = boxH * 0.82f
                fw = fh * safeAspect
            }
            Pair(fw, fh)
        }
    }
    val frameW = frameSize.first
    val frameH = frameSize.second
    val frameLeft = (boxW - frameW) / 2f
    val frameTop = (boxH - frameH) / 2f

    val bw = working.width.toFloat().coerceAtLeast(1f)
    val bh = working.height.toFloat().coerceAtLeast(1f)
    val baseFit = if (frameW > 0f && frameH > 0f) {
        max(frameW / bw, frameH / bh)
    } else {
        1f
    }
    val baseW = bw * baseFit
    val baseH = bh * baseFit

    val clampedOffset = clampOffset(offset, zoom, baseW, baseH, frameW, frameH)
    val dispW = baseW * zoom
    val dispH = baseH * zoom
    val imgLeft = boxW / 2f + clampedOffset.x - dispW / 2f
    val imgTop = boxH / 2f + clampedOffset.y - dispH / 2f

    val exportBitmap: () -> Bitmap? = {
        if (!hasPreview || dispW <= 0f || dispH <= 0f) {
            null
        } else {
            val srcLeft = (frameLeft - imgLeft) / dispW * bw
            val srcTop = (frameTop - imgTop) / dispH * bh
            val srcRight = (frameLeft + frameW - imgLeft) / dispW * bw
            val srcBottom = (frameTop + frameH - imgTop) / dispH * bh
            val cropped = CropBitmapOps.cropRegionToAspect(
                source = working,
                left = srcLeft,
                top = srcTop,
                right = srcRight,
                bottom = srcBottom,
                aspect = safeAspect,
                maxWidth = CardImageStore.OUTPUT_MAX_WIDTH,
            )
            val tinted = if (tintEnabled) {
                CropBitmapOps.tintBitmap(cropped, tintColor.toArgb(), tintAlpha)
            } else {
                cropped
            }
            if (circleMask) CropBitmapOps.circleMask(tinted) else tinted
        }
    }

    Dialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = Color.Black) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onCancel) {
                        Text("إلغاء", color = Color.White)
                    }
                    Text(
                        text = title,
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = {
                        if (hasPreview) {
                            val result = exportBitmap()
                            if (result != null) onDone(result)
                        }
                    }) {
                        Text("حفظ", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clipToBounds()
                        .background(Color.Black)
                        .onSizeChanged { previewSize = it }
                        .pointerInput(working, frameW, frameH, boxW, boxH) {
                            detectTransformGestures { _, pan, gestureZoom, _ ->
                                val cur = clampOffset(offset, zoom, baseW, baseH, frameW, frameH)
                                val nextZoom = (zoom * gestureZoom).coerceIn(ZOOM_MIN, ZOOM_MAX)
                                zoom = nextZoom
                                offset = clampOffset(
                                    cur + pan, nextZoom, baseW, baseH, frameW, frameH,
                                )
                            }
                        },
                ) {
                    if (hasPreview) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawImage(
                                image = imageBitmap,
                                dstOffset = IntOffset(
                                    imgLeft.roundToInt(),
                                    imgTop.roundToInt(),
                                ),
                                dstSize = IntSize(
                                    dispW.roundToInt().coerceAtLeast(1),
                                    dispH.roundToInt().coerceAtLeast(1),
                                ),
                            )
                        }
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val dim = Color.Black.copy(alpha = 0.55f)
                            // تعتيم كل ما هو خارج إطار القص بأربعة مستطيلات.
                            drawRect(
                                color = dim,
                                topLeft = Offset.Zero,
                                size = Size(boxW, frameTop),
                            )
                            drawRect(
                                color = dim,
                                topLeft = Offset(0f, frameTop + frameH),
                                size = Size(boxW, (boxH - frameTop - frameH).coerceAtLeast(0f)),
                            )
                            drawRect(
                                color = dim,
                                topLeft = Offset(0f, frameTop),
                                size = Size(frameLeft, frameH),
                            )
                            drawRect(
                                color = dim,
                                topLeft = Offset(frameLeft + frameW, frameTop),
                                size = Size(
                                    (boxW - frameLeft - frameW).coerceAtLeast(0f),
                                    frameH,
                                ),
                            )
                            if (tintEnabled) {
                                drawRect(
                                    color = tintColor.copy(alpha = tintAlpha),
                                    topLeft = Offset(frameLeft, frameTop),
                                    size = Size(frameW, frameH),
                                )
                            }
                            if (circleMask) {
                                drawCircle(
                                    color = Color.White,
                                    radius = frameW / 2f,
                                    center = Offset(
                                        frameLeft + frameW / 2f,
                                        frameTop + frameH / 2f,
                                    ),
                                    style = Stroke(width = 2.dp.toPx()),
                                )
                            } else {
                                drawRect(
                                    color = Color.White,
                                    topLeft = Offset(frameLeft, frameTop),
                                    size = Size(frameW, frameH),
                                    style = Stroke(width = 2.dp.toPx()),
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(onClick = {
                            working = CropBitmapOps.rotateBitmap(working, 90f)
                            zoom = 1f
                            offset = Offset.Zero
                        }) {
                            Text("↻ تدوير", color = Color.White)
                        }
                        TextButton(onClick = {
                            working = CropBitmapOps.flipBitmap(working, true)
                            offset = clampOffset(offset, zoom, baseW, baseH, frameW, frameH)
                        }) {
                            Text("⇋ قلب", color = Color.White)
                        }
                        TextButton(onClick = { tintEnabled = !tintEnabled }) {
                            Text(
                                text = if (tintEnabled) "🎨 تلوين ✓" else "🎨 تلوين",
                                color = Color.White,
                            )
                        }
                        if (onDelete != null) {
                            TextButton(onClick = onDelete) {
                                Text("🗑 حذف", color = Color.White)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "0.5x",
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                        )
                        Slider(
                            value = zoom.coerceIn(ZOOM_MIN, ZOOM_MAX),
                            onValueChange = { value ->
                                val next = value.coerceIn(ZOOM_MIN, ZOOM_MAX)
                                zoom = next
                                offset = clampOffset(
                                    offset, next, baseW, baseH, frameW, frameH,
                                )
                            },
                            valueRange = ZOOM_MIN..ZOOM_MAX,
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = Color.White,
                                inactiveTrackColor = Color.White.copy(alpha = 0.3f),
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp),
                        )
                        Text(
                            text = "3x",
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }

                    if (tintEnabled) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TINT_PRESETS.forEach { color ->
                                val selected = tintColor == color
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                        .border(
                                            width = if (selected) 3.dp else 1.dp,
                                            color = if (selected) {
                                                Color.White
                                            } else {
                                                Color.White.copy(alpha = 0.6f)
                                            },
                                            shape = CircleShape,
                                        )
                                        .clickable { tintColor = color },
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "شدة التلوين",
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                            )
                            Slider(
                                value = tintAlpha,
                                onValueChange = { tintAlpha = it },
                                valueRange = 0f..0.7f,
                                colors = SliderDefaults.colors(
                                    thumbColor = Color.White,
                                    activeTrackColor = Color.White,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.3f),
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 8.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                }
            }
        }
    }
}
