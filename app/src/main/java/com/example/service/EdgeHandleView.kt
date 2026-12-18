package com.example.service

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import com.example.domain.model.EdgeGestureType
import com.example.domain.model.EdgeSettings
import com.example.domain.model.HandleShape
import com.example.domain.model.HandleSide
import kotlin.math.abs

/**
 * Ultra-lightweight native View for the idle floating edge handle.
 * Draws directly on Canvas without keeping a Compose runtime alive while idle.
 */
@SuppressLint("ViewConstructor")
class EdgeHandleView(
  context: Context,
  private val onGesture: (EdgeGestureType) -> Unit,
) : View(context) {

  private val mainHandler = Handler(Looper.getMainLooper())
  private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()
  private val swipeThresholdPx = 28f * resources.displayMetrics.density
  private val longPressTimeoutMs = 420L
  private val doubleTapTimeoutMs = 240L

  private var settings: EdgeSettings = EdgeSettings()

  private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
  private val strokePaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = 1.2f * resources.displayMetrics.density
    }
  private val innerLinePaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeCap = Paint.Cap.ROUND
      strokeWidth = 2f * resources.displayMetrics.density
    }
  private val drawRect = RectF()
  private val exclusionRects = listOf(Rect())

  private var downX = 0f
  private var downY = 0f
  private var downTime = 0L
  private var gestureHandled = false
  private var awaitingDoubleTap = false

  private val longPressRunnable = Runnable {
    if (!gestureHandled) {
      gestureHandled = true
      awaitingDoubleTap = false
      onGesture(EdgeGestureType.LONG_PRESS)
    }
  }

  private val singleTapRunnable = Runnable {
    if (awaitingDoubleTap) {
      awaitingDoubleTap = false
      onGesture(EdgeGestureType.TAP)
    }
  }

  fun applySettings(newSettings: EdgeSettings) {
    settings = newSettings
    val baseColor = newSettings.handleColorArgb.toInt()
    val alphaInt = (newSettings.handleOpacity.coerceIn(0.25f, 1f) * 255).toInt()
    fillPaint.color = (baseColor and 0x00FFFFFF) or (alphaInt shl 24)
    strokePaint.color = 0x55FFFFFF
    innerLinePaint.color = 0xCCFFFFFF.toInt()
    invalidate()
  }

  override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
    super.onLayout(changed, left, top, right, bottom)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      exclusionRects[0].set(0, 0, width, height)
      systemGestureExclusionRects = exclusionRects
    }
  }

  override fun onDraw(canvas: Canvas) {
    super.onDraw(canvas)
    val w = width.toFloat()
    val h = height.toFloat()
    if (w <= 0f || h <= 0f) return

    val pad = 1.5f * resources.displayMetrics.density
    when (settings.handleShape) {
      HandleShape.PILL -> {
        drawRect.set(pad, pad, w - pad, h - pad)
        val radius = w / 2f
        canvas.drawRoundRect(drawRect, radius, radius, fillPaint)
        canvas.drawRoundRect(drawRect, radius, radius, strokePaint)
        val lineInsetY = h * 0.28f
        canvas.drawLine(w / 2f, lineInsetY, w / 2f, h - lineInsetY, innerLinePaint)
      }
      HandleShape.CAPSULE -> {
        val barWidth = (w * 0.45f).coerceAtLeast(3f * resources.displayMetrics.density)
        val barLeft =
          if (settings.handleSide == HandleSide.RIGHT) w - barWidth - pad else pad
        drawRect.set(barLeft, pad, barLeft + barWidth, h - pad)
        val radius = barWidth / 2f
        canvas.drawRoundRect(drawRect, radius, radius, fillPaint)
      }
      HandleShape.TAB -> {
        val radius = w * 0.75f
        if (settings.handleSide == HandleSide.RIGHT) {
          drawRect.set(pad, pad, w + radius, h - pad)
        } else {
          drawRect.set(-radius, pad, w - pad, h - pad)
        }
        canvas.drawRoundRect(drawRect, radius, radius, fillPaint)
        canvas.drawRoundRect(drawRect, radius, radius, strokePaint)
        val cx = if (settings.handleSide == HandleSide.RIGHT) w * 0.42f else w * 0.58f
        canvas.drawLine(cx, h * 0.3f, cx, h * 0.7f, innerLinePaint)
      }
    }
  }

  @SuppressLint("ClickableViewAccessibility")
  override fun onTouchEvent(event: MotionEvent): Boolean {
    when (event.actionMasked) {
      MotionEvent.ACTION_DOWN -> {
        downX = event.rawX
        downY = event.rawY
        downTime = System.currentTimeMillis()
        gestureHandled = false
        mainHandler.postDelayed(longPressRunnable, longPressTimeoutMs)
        return true
      }
      MotionEvent.ACTION_MOVE -> {
        if (gestureHandled) return true
        val dx = event.rawX - downX
        val dy = event.rawY - downY
        if (abs(dx) > touchSlop || abs(dy) > touchSlop) {
          mainHandler.removeCallbacks(longPressRunnable)
        }
        val swipe = EdgeGestureDetector.classifySwipe(dx, dy, settings.handleSide, swipeThresholdPx)
        if (swipe != null) {
          gestureHandled = true
          awaitingDoubleTap = false
          mainHandler.removeCallbacks(singleTapRunnable)
          onGesture(swipe)
        }
        return true
      }
      MotionEvent.ACTION_UP -> {
        mainHandler.removeCallbacks(longPressRunnable)
        if (!gestureHandled) {
          val dx = event.rawX - downX
          val dy = event.rawY - downY
          val swipe = EdgeGestureDetector.classifySwipe(dx, dy, settings.handleSide, swipeThresholdPx)
          if (swipe != null) {
            awaitingDoubleTap = false
            mainHandler.removeCallbacks(singleTapRunnable)
            onGesture(swipe)
          } else if (abs(dx) <= touchSlop * 2 && abs(dy) <= touchSlop * 2) {
            if (awaitingDoubleTap) {
              awaitingDoubleTap = false
              mainHandler.removeCallbacks(singleTapRunnable)
              onGesture(EdgeGestureType.DOUBLE_TAP)
            } else {
              awaitingDoubleTap = true
              mainHandler.postDelayed(singleTapRunnable, doubleTapTimeoutMs)
            }
          }
        }
        return true
      }
      MotionEvent.ACTION_CANCEL -> {
        mainHandler.removeCallbacks(longPressRunnable)
        return true
      }
    }
    return super.onTouchEvent(event)
  }

  override fun onDetachedFromWindow() {
    mainHandler.removeCallbacksAndMessages(null)
    super.onDetachedFromWindow()
  }
}
