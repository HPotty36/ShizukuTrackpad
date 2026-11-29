package com.shizukutrackpad.app

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.Gravity
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import android.window.OnBackInvokedDispatcher
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.shizukutrackpad.app.ui.TrackpadScreen
import com.shizukutrackpad.app.ui.TrackpadViewModel
import com.shizukutrackpad.app.ui.theme.ShizukuTrackpadTheme
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: TrackpadViewModel by viewModels()

    /** Small focusable window that takes the phone's keys while the main window passes focus on. */
    private var keySink: View? = null
    private var focusPassThrough = false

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
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState
                    .map { it.shizuku.isTouchpadActive && it.shizuku.isKeyboardOnPhone }
                    .distinctUntilChanged()
                    .collect(::setFocusPassThrough)
            }
        }
    }

    // While the pad drives a monitor whose keyboard opens on the phone, this window behaves like the
    // touchpad it imitates: touching it must not take focus away from the app on the monitor, or
    // the text field there would lose the keyboard on every swipe. A window that cannot take focus
    // leaves focus where it is.
    //
    // Android still sends keys aimed at the phone screen (Back, a hardware key) to this activity
    // and waits for one of its windows to take them; with none focusable that wait ends in "not
    // responding". A 1 px window that cannot be touched takes those keys instead: touches on the
    // pad never focus it, so focus stays on the monitor until a key really targets the phone.
    private fun setFocusPassThrough(enabled: Boolean) {
        focusPassThrough = enabled
        if (enabled) {
            window.addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
            // The token exists only once the main window is attached.
            window.decorView.post { if (focusPassThrough) addKeySink() }
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
            removeKeySink()
        }
    }

    private fun addKeySink() {
        if (keySink != null || isFinishing) return
        val token = window.decorView.windowToken ?: return
        val sink = KeySinkView(this)
        val params = WindowManager.LayoutParams(
            1,
            1,
            WindowManager.LayoutParams.TYPE_APPLICATION_PANEL,
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSPARENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            this.token = token
            title = "ShizukuTrackpadKeySink"
        }
        runCatching { windowManager.addView(sink, params) }.onSuccess {
            keySink = sink
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                // Back gesture while this window holds focus
                sink.findOnBackInvokedDispatcher()?.registerOnBackInvokedCallback(
                    OnBackInvokedDispatcher.PRIORITY_DEFAULT
                ) { sink.onBack() }
            }
        }
    }

    private fun removeKeySink() {
        val sink = keySink ?: return
        keySink = null
        runCatching { windowManager.removeViewImmediate(sink) }
    }

    override fun onDestroy() {
        removeKeySink()
        super.onDestroy()
    }

    private inner class KeySinkView(context: Context) : View(context) {
        // The phone keyboard typing into the monitor is hosted by this window, so it sees it.
        private var imeVisible = false
        private var imeHiddenAt = 0L

        init {
            isFocusable = true
            isFocusableInTouchMode = true
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                setOnApplyWindowInsetsListener { _, insets ->
                    val visible = insets.isVisible(WindowInsets.Type.ime())
                    if (imeVisible && !visible) imeHiddenAt = SystemClock.uptimeMillis()
                    imeVisible = visible
                    insets
                }
            }
        }

        /**
         * Back closes the keyboard first, like Back on a phone. The key itself moves focus to the
         * phone screen, which may hide the keyboard just before the key arrives: a Back right
         * after the keyboard closed counts as having closed it.
         */
        fun onBack() {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                if (imeVisible) {
                    windowInsetsController?.hide(WindowInsets.Type.ime())
                    return
                }
                if (SystemClock.uptimeMillis() - imeHiddenAt < BACK_AFTER_IME_HIDE_MS) return
            }
            onBackPressedDispatcher.onBackPressed()
        }

        // Before the IME and the back-callback stage, so a Back key always reaches the activity.
        override fun dispatchKeyEventPreIme(event: KeyEvent): Boolean {
            if (event.keyCode != KeyEvent.KEYCODE_BACK) return super.dispatchKeyEventPreIme(event)
            if (event.action == KeyEvent.ACTION_UP && !event.isCanceled) onBack()
            return true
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

    private companion object {
        const val BACK_AFTER_IME_HIDE_MS = 500L
    }
}
