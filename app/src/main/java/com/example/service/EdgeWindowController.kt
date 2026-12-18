package com.example.service

import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.AppContainer
import com.example.MainActivity
import com.example.domain.model.EdgeGestureType
import com.example.domain.model.EdgePanelSection
import com.example.domain.model.EdgeSettings
import com.example.domain.model.HandleSide

class EdgeWindowController(
  private val context: Context,
  private val container: AppContainer,
  private val onHandleGesture: (EdgeGestureType) -> Unit,
) {
  private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

  private var handleView: EdgeHandleView? = null
  private var handleParams: WindowManager.LayoutParams? = null
  private var panelContainer: FrameLayout? = null
  private var panelLifecycleOwner: OverlayLifecycleOwner? = null
  private var currentSettings: EdgeSettings = EdgeSettings()

  fun attachHandleIfNeeded(settings: EdgeSettings) {
    currentSettings = settings
    if (settings.handleTemporarilyHidden) {
      detachHandle()
      return
    }
    if (handleView == null) {
      val view = EdgeHandleView(context, onHandleGesture).apply { applySettings(settings) }
      val params = buildHandleLayoutParams(settings)
      runCatching {
        windowManager.addView(view, params)
        handleView = view
        handleParams = params
      }
    } else {
      updateHandleParams(settings)
    }
  }

  fun updateSettings(settings: EdgeSettings) {
    currentSettings = settings
    if (settings.handleTemporarilyHidden) {
      detachHandle()
    } else if (handleView == null) {
      attachHandleIfNeeded(settings)
    } else {
      updateHandleParams(settings)
    }
  }

  /**
   * Open the Compose panel only after its WindowManager host and view-tree owners
   * are installed. This avoids Compose resolving a missing Activity lifecycle owner
   * during the first frame of a detached overlay view.
   */
  fun openPanel(section: EdgePanelSection) {
    if (panelContainer != null) return

    val density = context.resources.displayMetrics.density
    val displayHeight = resolveDisplayHeight()
    val owner = OverlayLifecycleOwner()
    val composeView = ComposeView(context)
    val wrapper =
      object : FrameLayout(context) {
        override fun onTouchEvent(event: MotionEvent): Boolean {
          if (event.action == MotionEvent.ACTION_OUTSIDE) {
            closePanel()
            return true
          }
          return super.onTouchEvent(event)
        }
      }

    wrapper.setViewTreeLifecycleOwner(owner)
    wrapper.setViewTreeViewModelStoreOwner(owner)
    wrapper.setViewTreeSavedStateRegistryOwner(owner)
    composeView.setViewTreeLifecycleOwner(owner)
    composeView.setViewTreeViewModelStoreOwner(owner)
    composeView.setViewTreeSavedStateRegistryOwner(owner)
    composeView.setViewCompositionStrategy(
      ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
    )
    wrapper.addView(
      composeView,
      FrameLayout.LayoutParams(
        FrameLayout.LayoutParams.MATCH_PARENT,
        FrameLayout.LayoutParams.MATCH_PARENT,
      ),
    )
    wrapper.setOnClickListener { /* Consume empty panel background without closing it. */ }

    val widthPx = (currentSettings.panelWidthDp.coerceIn(200, 340) * density).toInt()
    val heightPx = (displayHeight * currentSettings.panelHeightFraction.coerceIn(0.45f, 0.92f)).toInt()
    val gravity =
      Gravity.CENTER_VERTICAL or
        if (currentSettings.handleSide == HandleSide.RIGHT) Gravity.END else Gravity.START
    val params =
      WindowManager.LayoutParams(
        widthPx,
        heightPx,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
          WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
          WindowManager.LayoutParams.FLAG_DIM_BEHIND,
        PixelFormat.TRANSLUCENT,
      ).apply {
        this.gravity = gravity
        dimAmount = 0.28f
      }

    try {
      owner.onCreate()
      windowManager.addView(wrapper, params)
      panelContainer = wrapper
      panelLifecycleOwner = owner
      owner.onStart()
      owner.onResume()

      // Compose is started after the host is attached and all tree owners are discoverable.
      composeView.setContent {
        EdgePanelOverlayContent(
          container = container,
          initialSection = section,
          onClosePanel = ::closePanel,
          onOpenSettingsApp = {
            val intent =
              Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
              }
            context.startActivity(intent)
          },
        )
      }
    } catch (error: Throwable) {
      panelContainer = null
      panelLifecycleOwner = null
      owner.onDestroy()
      runCatching { windowManager.removeViewImmediate(wrapper) }
      android.util.Log.e("AlawniEdge", "Unable to open floating panel", error)
      throw error
    }
  }

  fun closePanel() {
    val view = panelContainer ?: return
    val owner = panelLifecycleOwner
    panelContainer = null
    panelLifecycleOwner = null
    owner?.onDestroy()
    runCatching { windowManager.removeViewImmediate(view) }
    if (currentSettings.lowPowerMode) {
      container.appDiscoveryRepository.clearIconCache()
    } else {
      container.appDiscoveryRepository.trimIconCache()
    }
  }

  fun detachHandle() {
    val view = handleView ?: return
    handleView = null
    handleParams = null
    runCatching { windowManager.removeViewImmediate(view) }
  }

  fun releaseAll() {
    closePanel()
    detachHandle()
  }

  private fun updateHandleParams(settings: EdgeSettings) {
    val view = handleView ?: return
    val params = buildHandleLayoutParams(settings)
    handleParams = params
    view.applySettings(settings)
    runCatching { windowManager.updateViewLayout(view, params) }
  }

  private fun buildHandleLayoutParams(settings: EdgeSettings): WindowManager.LayoutParams {
    val density = context.resources.displayMetrics.density
    val displayHeight = resolveDisplayHeight()
    val touchWidthPx = (settings.handleWidthDp.coerceAtLeast(14) * density).toInt()
    val heightPx = (settings.handleHeightDp * density).toInt()
    val usableTop = (displayHeight * 0.08f).toInt()
    val usableRange = (displayHeight * 0.78f - heightPx).coerceAtLeast(0f)
    val yOffset = usableTop + (usableRange * settings.handleVerticalPosition).toInt()
    val gravity =
      Gravity.TOP or
        if (settings.handleSide == HandleSide.RIGHT) Gravity.END else Gravity.START

    return WindowManager.LayoutParams(
      touchWidthPx,
      heightPx,
      WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
      WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
      PixelFormat.TRANSLUCENT,
    ).apply {
      this.gravity = gravity
      this.x = 0
      this.y = yOffset
    }
  }

  private fun resolveDisplayHeight(): Int =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      windowManager.maximumWindowMetrics.bounds.height()
    } else {
      context.resources.displayMetrics.heightPixels
    }
}
