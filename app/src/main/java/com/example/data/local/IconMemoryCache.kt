package com.example.data.local

import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Bounded LruCache for app launcher icons (max 4 MB) to prevent bulk icon loading
 * and keep memory footprint low on 720x1504 / MT6765 devices.
 */
class IconMemoryCache(maxSizeBytes: Int = 4 * 1024 * 1024) {
  private val cache =
    object : LruCache<String, Bitmap>(maxSizeBytes) {
      override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

  fun getIfCached(packageName: String): Bitmap? = cache.get(packageName)

  suspend fun loadIcon(
    packageName: String,
    packageManager: PackageManager,
    targetPx: Int = 96,
  ): Bitmap? {
    cache.get(packageName)?.let { return it }
    return withContext(Dispatchers.IO) {
      cache.get(packageName)?.let { return@withContext it }
      val bitmap =
        runCatching {
            val drawable = packageManager.getApplicationIcon(packageName)
            drawableToScaledBitmap(drawable, targetPx)
          }
          .getOrNull()
      if (bitmap != null) {
        cache.put(packageName, bitmap)
      }
      bitmap
    }
  }

  fun cachedCount(): Int = cache.size() // Note: approximate bytes if using byteCount; let's track count too

  fun trimToHalf() {
    cache.trimToSize(cache.maxSize() / 2)
  }

  fun evictAll() {
    cache.evictAll()
  }

  fun snapshotEntriesCount(): Int = cache.snapshot().size

  private fun drawableToScaledBitmap(drawable: Drawable, targetPx: Int): Bitmap {
    if (drawable is BitmapDrawable && drawable.bitmap != null) {
      val src = drawable.bitmap
      if (src.width <= targetPx && src.height <= targetPx) {
        return src
      }
      return Bitmap.createScaledBitmap(src, targetPx, targetPx, true)
    }
    val bmp = Bitmap.createBitmap(targetPx, targetPx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    drawable.setBounds(0, 0, targetPx, targetPx)
    drawable.draw(canvas)
    return bmp
  }
}
