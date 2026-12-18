package com.example.service

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner

/**
 * Lifecycle owners for a Compose panel hosted by WindowManager rather than an Activity.
 * The owner is attached before the view enters the window and moved through the normal
 * CREATED -> STARTED -> RESUMED sequence only after the overlay has been attached.
 */
class OverlayLifecycleOwner : LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {
  private val registry = LifecycleRegistry(this)
  private val savedStateController = SavedStateRegistryController.create(this)
  private var attached = false
  private var destroyed = false

  override val viewModelStore = ViewModelStore()
  override val lifecycle: Lifecycle
    get() = registry
  override val savedStateRegistry: SavedStateRegistry
    get() = savedStateController.savedStateRegistry

  fun onCreate() {
    check(!destroyed) { "Overlay lifecycle owner is already destroyed" }
    if (attached) return
    savedStateController.performAttach()
    savedStateController.performRestore(null)
    registry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
    attached = true
  }

  fun onStart() {
    if (!attached || destroyed || registry.currentState.isAtLeast(Lifecycle.State.STARTED)) return
    registry.handleLifecycleEvent(Lifecycle.Event.ON_START)
  }

  fun onResume() {
    if (!attached || destroyed || registry.currentState == Lifecycle.State.RESUMED) return
    if (registry.currentState == Lifecycle.State.CREATED) onStart()
    registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
  }

  fun onDestroy() {
    if (!attached || destroyed) return
    destroyed = true
    if (registry.currentState == Lifecycle.State.RESUMED) {
      registry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
    }
    if (registry.currentState.isAtLeast(Lifecycle.State.STARTED)) {
      registry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
    }
    registry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
    viewModelStore.clear()
  }
}
