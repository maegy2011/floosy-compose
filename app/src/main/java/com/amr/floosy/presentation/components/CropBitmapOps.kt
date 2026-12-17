package com.amr.floosy.presentation.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * أدوات معالجة صور استوديو القص: تدوير، قلب، قص بنسبة، وتلوين.
 * كل الدوال تُعيد Bitmap جديدًا ولا تعدّل المصدر.
 */
object CropBitmapOps {

    const val MAX_OUTPUT_WIDTH = 1200

    /** تدوير الصورة بدرجات (90 خطوات في الاستديو) مع تصحيح الأبعاد. */
    fun rotateBitmap(source: Bitmap, degrees: Float = 90f): Bitmap {
        val normalized = ((degrees % 360f) + 360f) % 360f
        if (normalized == 0f) return source
        val matrix = Matrix()
        matrix.postRotate(normalized)
        return Bitmap.createBitmap(
            source, 0, 0, source.width, source.height, matrix, true,
        )
    }

    /** قلب أفقي (horizontal=true) أو رأسي للصورة. */
    fun flipBitmap(source: Bitmap, horizontal: Boolean = true): Bitmap {
        val matrix = Matrix()
        if (horizontal) matrix.postScale(-1f, 1f) else matrix.postScale(1f, -1f)
        return Bitmap.createBitmap(
            source, 0, 0, source.width, source.height, matrix, true,
        )
    }

    /** قص مركزي للنسبة المطلوبة ثم تصغيرها بحيث لا يتجاوز أكبر بُعد maxWidth. */
    fun cropToAspect(
        source: Bitmap,
        aspect: Float,
        maxWidth: Int = MAX_OUTPUT_WIDTH,
    ): Bitmap {
        val safeAspect = if (aspect > 0f) aspect else 1f
        val bw = source.width.toFloat()
        val bh = source.height.toFloat()
        var w = bw
        var h = w / safeAspect
        if (h > bh) {
            h = bh
            w = h * safeAspect
        }
        val left = (bw - w) / 2f
        val top = (bh - h) / 2f
        return cropRegionToAspect(
            source, left, top, left + w, top + h, safeAspect, maxWidth,
        )
    }

    /**
     * قص منطقة بإحداثيات بكسلات المصدر إلى صورة بنسبة aspect.
     * المنطقة تُقصّ داخل حدود الصورة، والناتج لا يتجاوز أكبر بُعد فيه maxWidth.
     */
    fun cropRegionToAspect(
        source: Bitmap,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        aspect: Float,
        maxWidth: Int = MAX_OUTPUT_WIDTH,
    ): Bitmap {
        val safeAspect = if (aspect > 0f) aspect else 1f
        val bw = source.width
        val bh = source.height
        val l = left.coerceIn(0f, max(0, bw - 1).toFloat())
        val t = top.coerceIn(0f, max(0, bh - 1).toFloat())
        val r = right.coerceIn(l + 1f, bw.toFloat())
        val b = bottom.coerceIn(t + 1f, bh.toFloat())

        val lI = l.toInt().coerceIn(0, max(0, bw - 1))
        val tI = t.toInt().coerceIn(0, max(0, bh - 1))
        val rI = r.roundToInt().coerceIn(lI + 1, bw)
        val bI = b.roundToInt().coerceIn(tI + 1, bh)

        val limit = if (maxWidth > 0) maxWidth else MAX_OUTPUT_WIDTH
        val srcW = max(1, rI - lI)
        var outW = srcW
        var outH = (outW / safeAspect).roundToInt().coerceAtLeast(1)
        if (max(outW, outH) > limit) {
            if (outW >= outH) {
                outW = limit
                outH = (outW / safeAspect).roundToInt().coerceAtLeast(1)
            } else {
                outH = limit
                outW = (outH * safeAspect).roundToInt().coerceAtLeast(1)
            }
        }

        val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawBitmap(
            source,
            android.graphics.Rect(lI, tI, rI, bI),
            android.graphics.RectF(0f, 0f, outW.toFloat(), outH.toFloat()),
            Paint(Paint.FILTER_BITMAP_FLAG),
        )
        return out
    }

    /** تغطية الصورة بلون شفاف بدرجة alpha (0..1) — طبقة التلوين الاختيارية. */
    fun tintBitmap(source: Bitmap, color: Int, alpha: Float): Bitmap {
        val a = (alpha.coerceIn(0f, 1f) * 255f).roundToInt()
        if (a <= 0) return source
        val out = source.copy(Bitmap.Config.ARGB_8888, true) ?: source
        val paint = Paint()
        paint.color = android.graphics.Color.argb(
            a,
            android.graphics.Color.red(color),
            android.graphics.Color.green(color),
            android.graphics.Color.blue(color),
        )
        Canvas(out).drawRect(0f, 0f, out.width.toFloat(), out.height.toFloat(), paint)
        return out
    }

    /**
     * قص دائرة مركزية على خلفية شفافة — وضع «أيقونة البنك» القديم (CropSaver mode=1):
     * القطر = أصغر بُعد، والزوايا خارج الدائرة تبقى شفافة.
     */
    fun circleMask(source: Bitmap): Bitmap {
        val w = source.width.coerceAtLeast(1)
        val h = source.height.coerceAtLeast(1)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val path = android.graphics.Path()
        path.addCircle(
            w / 2f,
            h / 2f,
            minOf(w, h) / 2f,
            android.graphics.Path.Direction.CW,
        )
        canvas.clipPath(path)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(source, 0f, 0f, paint)
        return out
    }
}
