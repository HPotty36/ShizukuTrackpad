package com.shizukutrackpad.app.data

import android.content.Context
import android.graphics.Point
import android.hardware.display.DisplayManager
import android.os.Handler
import android.os.Looper
import android.view.Display
import android.view.Surface
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class DisplayTarget(
    val displayId: Int,
    val name: String,
    val width: Int,
    val height: Int,
    val isExternal: Boolean
)

class DisplayRepository(context: Context) {

    private val displayManager =
        context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager

    private val _displays = MutableStateFlow<List<DisplayTarget>>(emptyList())
    val displays: StateFlow<List<DisplayTarget>> = _displays.asStateFlow()

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = refreshDisplays()
        override fun onDisplayRemoved(displayId: Int) = refreshDisplays()
        override fun onDisplayChanged(displayId: Int) = refreshDisplays()
    }

    init {
        refreshDisplays()
        displayManager.registerDisplayListener(
            displayListener,
            Handler(Looper.getMainLooper())
        )
    }

    fun refreshDisplays() {
        val list = displayManager.displays
            .map { display -> toDisplayTarget(display) }
            .sortedWith(
                compareByDescending<DisplayTarget> { it.isExternal }
                    .thenBy { it.displayId }
            )
        _displays.value = list
    }

    fun release() {
        displayManager.unregisterDisplayListener(displayListener)
    }

    @Suppress("DEPRECATION")
    private fun toDisplayTarget(display: Display): DisplayTarget {
        // Logical size in the current rotation: what injected coordinates are measured in,
        // and it honours resolution overrides (wm size, desktop-mode scaling).
        val size = Point()
        display.getRealSize(size)
        var safeWidth = size.x
        var safeHeight = size.y
        if (safeWidth <= 0 || safeHeight <= 0) {
            val mode = display.mode
            safeWidth = mode?.physicalWidth ?: 0
            safeHeight = mode?.physicalHeight ?: 0
            val rotation = display.rotation
            if (rotation == Surface.ROTATION_90 || rotation == Surface.ROTATION_270) {
                val tmp = safeWidth
                safeWidth = safeHeight
                safeHeight = tmp
            }
        }
        safeWidth = safeWidth.coerceAtLeast(1)
        safeHeight = safeHeight.coerceAtLeast(1)
        val displayId = display.displayId
        val rawName = display.name?.takeIf { it.isNotBlank() }
            ?: if (displayId == Display.DEFAULT_DISPLAY) "Built-in Display" else "External Display"

        return DisplayTarget(
            displayId = displayId,
            name = rawName,
            width = safeWidth,
            height = safeHeight,
            isExternal = displayId != Display.DEFAULT_DISPLAY
        )
    }
}
