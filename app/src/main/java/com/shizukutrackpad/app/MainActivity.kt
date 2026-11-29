package com.shizukutrackpad.app

import android.graphics.Color
import android.os.Bundle
import android.view.InputDevice
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.shizukutrackpad.app.ui.TrackpadScreen
import com.shizukutrackpad.app.ui.TrackpadViewModel
import com.shizukutrackpad.app.ui.theme.ShizukuTrackpadTheme

class MainActivity : ComponentActivity() {

    private val viewModel: TrackpadViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            ShizukuTrackpadTheme {
                TrackpadScreen(viewModel = viewModel)
            }
        }
    }

    // This window is driven by fingers only. Mouse-like events reaching it are the app's own
    // output coming back: injected clicks when the phone screen is the target (they land on
    // this window and would re-trigger taps in an endless, vibrating loop), or the pointer of
    // our virtual touchpad (it would interrupt the finger stream being forwarded).
    override fun dispatchTouchEvent(ev: MotionEvent): Boolean =
        if (isOwnOutput(ev)) true else super.dispatchTouchEvent(ev)

    override fun dispatchGenericMotionEvent(ev: MotionEvent): Boolean =
        if (isOwnOutput(ev)) true else super.dispatchGenericMotionEvent(ev)

    // Injected events carry no reliable device marker, so every pointer event that is not a
    // finger or stylus is treated as our own output.
    private fun isOwnOutput(ev: MotionEvent): Boolean =
        !ev.isFromSource(InputDevice.SOURCE_TOUCHSCREEN) && !ev.isFromSource(InputDevice.SOURCE_STYLUS)
}
