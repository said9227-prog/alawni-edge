package com.example.service

import com.example.domain.model.EdgeGestureType
import com.example.domain.model.HandleSide
import kotlin.math.abs

/**
 * Pure, deterministic gesture classifier for the Edge Handle and Edge Panel.
 * Operates strictly on pointer deltas inside our own overlay windows.
 */
object EdgeGestureDetector {

  fun classifySwipe(
    dx: Float,
    dy: Float,
    handleSide: HandleSide,
    swipeThresholdPx: Float,
  ): EdgeGestureType? {
    val absX = abs(dx)
    val absY = abs(dy)
    if (absX < swipeThresholdPx && absY < swipeThresholdPx) return null

    return if (absX >= absY) {
      when (handleSide) {
        HandleSide.RIGHT -> if (dx < 0f) EdgeGestureType.SWIPE_IN else EdgeGestureType.SWIPE_OUT
        HandleSide.LEFT -> if (dx > 0f) EdgeGestureType.SWIPE_IN else EdgeGestureType.SWIPE_OUT
      }
    } else {
      if (dy < 0f) EdgeGestureType.SWIPE_UP else EdgeGestureType.SWIPE_DOWN
    }
  }
}
