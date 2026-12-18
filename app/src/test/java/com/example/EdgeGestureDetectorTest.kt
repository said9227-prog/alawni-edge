package com.example

import com.example.domain.model.EdgeGestureType
import com.example.domain.model.HandleSide
import com.example.service.EdgeGestureDetector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EdgeGestureDetectorTest {

  private val threshold = 50f

  @Test
  fun `right edge swipe left classifies as swipe in`() {
    val result = EdgeGestureDetector.classifySwipe(-80f, 10f, HandleSide.RIGHT, threshold)
    assertEquals(EdgeGestureType.SWIPE_IN, result)
  }

  @Test
  fun `right edge swipe right classifies as swipe out`() {
    val result = EdgeGestureDetector.classifySwipe(80f, -5f, HandleSide.RIGHT, threshold)
    assertEquals(EdgeGestureType.SWIPE_OUT, result)
  }

  @Test
  fun `left edge swipe right classifies as swipe in`() {
    val result = EdgeGestureDetector.classifySwipe(80f, 12f, HandleSide.LEFT, threshold)
    assertEquals(EdgeGestureType.SWIPE_IN, result)
  }

  @Test
  fun `left edge swipe left classifies as swipe out`() {
    val result = EdgeGestureDetector.classifySwipe(-80f, 0f, HandleSide.LEFT, threshold)
    assertEquals(EdgeGestureType.SWIPE_OUT, result)
  }

  @Test
  fun `vertical swipes classify as swipe up and swipe down`() {
    assertEquals(
      EdgeGestureType.SWIPE_UP,
      EdgeGestureDetector.classifySwipe(10f, -90f, HandleSide.RIGHT, threshold),
    )
    assertEquals(
      EdgeGestureType.SWIPE_DOWN,
      EdgeGestureDetector.classifySwipe(-10f, 90f, HandleSide.LEFT, threshold),
    )
  }

  @Test
  fun `small movement below threshold returns null`() {
    assertNull(EdgeGestureDetector.classifySwipe(15f, -20f, HandleSide.RIGHT, threshold))
  }
}
