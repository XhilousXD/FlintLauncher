package com.movtery.zalithlauncher.ui.theme.components

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Paint.ANTI_ALIAS_FLAG
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.animation.AccelerateDecelerateInterpolator
import androidx.core.animation.addListener
import androidx.core.graphics.createBitmap
import kotlin.math.hypot

object ThemeRevealOrigin {
    @Volatile
    var x: Float? = null

    @Volatile
    var y: Float? = null

    fun set(centerX: Float, centerY: Float) {
        x = centerX
        y = centerY
    }

    fun consume(): Pair<Float, Float>? {
        val cx = x
        val cy = y
        x = null
        y = null
        return if (cx != null && cy != null) cx to cy else null
    }
}

fun Context.activeMaskView(
    animTime: Long = 680L,
    maskComplete: () -> Unit,
    maskAnimFinish: () -> Unit
) {
    val activity = this as? Activity
    val windows = activity?.window
    val rootView = windows?.decorView?.rootView as? ViewGroup
    if (windows == null || rootView == null || rootView.width <= 0 || rootView.height <= 0) {
        ThemeRevealOrigin.consume()
        maskComplete()
        maskAnimFinish()
        return
    }

    val origin = ThemeRevealOrigin.consume()
    captureView(
        view = rootView,
        window = windows,
        bitmapCallback = { bitmap ->
            val ox = origin?.first ?: 0f
            val oy = origin?.second ?: (rootView.height / 2f)
            val maskView = MaskView(this, bitmap, ox, oy)
            rootView.addView(maskView)
            maskComplete()
            maskView.animActive(animTime) {
                rootView.removeView(maskView)
                if (!bitmap.isRecycled) {
                    bitmap.recycle()
                }
                maskAnimFinish()
            }
        },
        onError = {
            maskComplete()
            maskAnimFinish()
        }
    )
}

private fun captureView(
    view: View,
    window: Window,
    bitmapCallback: (Bitmap) -> Unit,
    onError: () -> Unit
) {
    if (view.width <= 0 || view.height <= 0) {
        onError()
        return
    }
    val bitmap = createBitmap(view.width, view.height)
    val location = IntArray(2)
    view.getLocationInWindow(location)
    runCatching {
        PixelCopy.request(
            window,
            Rect(location[0], location[1], location[0] + view.width, location[1] + view.height),
            bitmap,
            { result ->
                if (result == PixelCopy.SUCCESS) {
                    bitmapCallback.invoke(bitmap)
                } else {
                    if (!bitmap.isRecycled) bitmap.recycle()
                    onError()
                }
            },
            Handler(Looper.getMainLooper())
        )
    }.onFailure {
        if (!bitmap.isRecycled) bitmap.recycle()
        onError()
    }
}

@SuppressLint("ViewConstructor")
private class MaskView(
    context: Context,
    private var bitmap: Bitmap,
    private val originX: Float,
    private val originY: Float
) : View(context) {
    private var maskRadius = 0f
    private val paint = Paint(ANTI_ALIAS_FLAG)

    @SuppressLint("DrawAllocation")
    override fun onDraw(canvas: Canvas) = with(canvas) {
        if (bitmap.isRecycled) return@with
        val layer = saveLayer(0f, 0f, width.toFloat(), height.toFloat(), null)
        drawBitmap(bitmap, 0f, 0f, null)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        paint.maskFilter = BlurMaskFilter(64f, BlurMaskFilter.Blur.NORMAL)
        drawCircle(originX, originY, maskRadius, paint)
        paint.xfermode = null
        restoreToCount(layer)
    }

    fun animActive(animTime: Long, animFinish: () -> Unit) {
        val w = width.takeIf { it > 0 }?.toFloat() ?: rootView.width.toFloat()
        val h = height.takeIf { it > 0 }?.toFloat() ?: rootView.height.toFloat()
        val maxRadius = maxOf(
            hypot(originX, originY),
            hypot(w - originX, originY),
            hypot(originX, h - originY),
            hypot(w - originX, h - originY)
        ) + 80f

        ValueAnimator.ofFloat(0f, maxRadius).apply {
            duration = animTime
            interpolator = AccelerateDecelerateInterpolator()
            addUpdateListener { valueAnimator ->
                maskRadius = valueAnimator.animatedValue as Float
                invalidate()
            }
            addListener(onEnd = { animFinish() })
        }.start()
    }
}