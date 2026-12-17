package com.amr.floosy.presentation.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs

/** أقل سرعة (بيكسل/ثانية) تعتبر فلينج — تقابل minFling القديم (×4). */
private const val MIN_FLING_VELOCITY = 600f

/** نسبة من عرض الكارت تكفي لاعتبار السحبة تبديلًا حتى بدون فلينج. */
private const val COMMIT_FRACTION = 0.3f

private const val COMMIT_DURATION_MS = 280
private const val SETTLE_DURATION_MS = 240

/** حجم الكارت المجاور في الخلفية عند بداية السحب (parallax). */
private const val UNDER_REST_SCALE = 0.94f

/** لف لا نهائي للفهرس داخل [0, n). */
private fun wrapIndex(i: Int, n: Int): Int {
    if (n <= 0) return 0
    return ((i % n) + n) % n
}

/**
 * كوكتينة كروت — استعادة CardDeckView/CardDeckMotion/CardDeckCache القديمة.
 *
 * سحب بإصبع واحد: الكارت الحالي يتبع الصباع، والكارت المجاور يظهر خلفه
 * بتكبير خفيف (parallax) مع فلينج/رجوع ناعم ولف لا نهائي.
 * الفهرس مُدار من الخارج (controlled): [index] هو المعروض، و[onIndexChanged]
 * يُنادى بعد اكتمال التبديل. تغيير [index] خارجيًا (مثلًا من النقاط) يعرض
 * الكارت الجديد فورًا. [content] تُستدعى لرسم الكارت بالتكرار المطلوب.
 *
 * @param count عدد الكروت. صفر/سالب = لا شيء يُرسم.
 * @param index فهرس الكارت الظاهر (يُقصّ داخل المدى).
 * @param modifier يُطبَّق على الحاوية؛ عادةً fillMaxSize داخل كارت له ارتفاع ثابت.
 * @param onIndexChanged يُنادى بالفهرس الجديد بعد إكمال السحبة.
 * @param content محتوى الكارت؛ يُرسم للكارت الحالي وللكارت الخلفي المجاور.
 */
@Composable
fun CardDeck(
    count: Int,
    index: Int,
    modifier: Modifier = Modifier,
    onIndexChanged: (Int) -> Unit = {},
    content: @Composable (Int) -> Unit,
) {
    if (count <= 0) return
    val safeIndex = index.coerceIn(0, count - 1)
    val currentIndex by rememberUpdatedState(safeIndex)
    val onChanged by rememberUpdatedState(onIndexChanged)

    // إزاحة الكارت الحالي بالبيكسل: 0 = ثابت، سالب = يسحب للتالي، موجب = للسابق.
    var dragX by remember { mutableFloatStateOf(0f) }
    var width by remember { mutableIntStateOf(0) }
    // اتجاه السحبة مثبّت من أول الحركة — الكارت الخلفي ما يتغيّرش في نص السحب.
    var dragDir by remember { mutableIntStateOf(1) }
    var lastNanos by remember { mutableLongStateOf(0L) }
    var velocity by remember { mutableFloatStateOf(0f) }
    var animJob by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()

    // لو تغيّر الفهرس من برّه في نص أي إزاحة متبقية، ارجع للصفر.
    LaunchedEffect(safeIndex) {
        if (dragX != 0f) dragX = 0f
    }

    Box(
        modifier = modifier
            .onSizeChanged { width = it.width }
            .pointerInput(count) {
                if (count < 2) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = {
                        animJob?.cancel()
                        animJob = null
                        dragX = 0f
                        dragDir = 1
                        lastNanos = 0L
                        velocity = 0f
                    },
                    onDragEnd = {
                        val w = width.coerceAtLeast(1).toFloat()
                        val prog = dragX / w
                        val v = velocity
                        val fling = abs(v) > MIN_FLING_VELOCITY &&
                            prog != 0f && ((v < 0f) == (prog < 0f))
                        val far = abs(prog) > COMMIT_FRACTION
                        val commit = fling || far
                        val dir = when {
                            fling -> if (v < 0f) 1 else -1
                            far -> dragDir
                            else -> 1
                        }
                        animJob?.cancel()
                        animJob = scope.launch {
                            val target = if (commit) (if (dir > 0) -w else w) else 0f
                            animate(
                                initialValue = dragX,
                                targetValue = target,
                                animationSpec = tween(
                                    durationMillis = if (commit) COMMIT_DURATION_MS
                                    else SETTLE_DURATION_MS,
                                    easing = FastOutSlowInEasing
                                )
                            ) { value, _ ->
                                dragX = value
                            }
                            if (commit) {
                                val n = count.coerceAtLeast(1)
                                val next = wrapIndex(currentIndex + dir, n)
                                dragX = 0f
                                if (next != currentIndex) onChanged(next)
                            } else {
                                dragX = 0f
                            }
                            dragDir = 1
                        }
                    },
                    onDragCancel = {
                        animJob?.cancel()
                        animJob = scope.launch {
                            animate(
                                initialValue = dragX,
                                targetValue = 0f,
                                animationSpec = tween(
                                    durationMillis = SETTLE_DURATION_MS,
                                    easing = FastOutSlowInEasing
                                )
                            ) { value, _ ->
                                dragX = value
                            }
                            dragX = 0f
                            dragDir = 1
                        }
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        val now = System.nanoTime()
                        if (lastNanos != 0L) {
                            val dt = ((now - lastNanos) / 1_000_000_000f)
                                .coerceAtLeast(0.001f)
                            velocity = dragAmount / dt
                        }
                        lastNanos = now
                        if (dragX == 0f && dragAmount != 0f) {
                            dragDir = if (dragAmount < 0f) 1 else -1
                        }
                        val w = width.coerceAtLeast(1).toFloat()
                        dragX = (dragX + dragAmount).coerceIn(-w, w)
                    }
                )
            }
    ) {
        if (count > 1) {
            // الكارت اللي ورا: ثابت الاتجاه، بيتكبّر شوية كل ما السحب يقرب من التبديل.
            val neighbor = wrapIndex(currentIndex + dragDir, count)
            val progress = (abs(dragX) / width.coerceAtLeast(1).toFloat())
                .coerceIn(0f, 1f)
            val underScale = UNDER_REST_SCALE + (1f - UNDER_REST_SCALE) * progress
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = underScale
                        scaleY = underScale
                    }
            ) {
                content(neighbor)
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = dragX
                }
        ) {
            content(currentIndex)
        }
    }
}
