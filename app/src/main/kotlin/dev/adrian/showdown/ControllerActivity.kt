package dev.adrian.showdown

import android.app.Activity
import android.os.Bundle
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout

/**
 * Hosts the controller deck on a second display that cannot take a Presentation window, such as the
 * default (lower, touch) screen of a dual-screen handheld whose battle scene runs on the other screen.
 */
class ControllerActivity : Activity() {
    private var frame: FrameLayout? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val host = MainActivity.activeInstance()
        if (host == null) {
            finish()
            return
        }
        val content = host.attachControllerActivity(this)
        frame = content
        content.isFocusable = true
        content.isFocusableInTouchMode = true
        setContentView(content)
        configureImmersiveWindow()
        requestControllerFocus()
    }

    fun requestControllerFocus() {
        val content = frame ?: return
        window.decorView.post {
            if (isFinishing || isDestroyed) return@post
            configureImmersiveWindow()
            window.takeKeyEvents(true)
            window.decorView.requestFocusFromTouch()
            content.requestFocusFromTouch()
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) requestControllerFocus()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val host = MainActivity.activeInstance()
        if (host != null && host.dispatchControllerKeyFromCompanion(event)) return true
        // Never let the back button close the deck while the battle is running.
        if (event.keyCode == KeyEvent.KEYCODE_BACK) return true
        return super.dispatchKeyEvent(event)
    }

    override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean {
        val host = MainActivity.activeInstance()
        return if (host != null && host.dispatchControllerMotionFromCompanion(event)) true else super.dispatchGenericMotionEvent(event)
    }

    @Deprecated("Back is handled as a controller cancel press in dispatchKeyEvent")
    override fun onBackPressed() = Unit

    override fun onDestroy() {
        MainActivity.activeInstance()?.detachControllerActivity(this)
        super.onDestroy()
    }

    private fun configureImmersiveWindow() {
        window.statusBarColor = 0xFF071329.toInt()
        window.navigationBarColor = 0xFF071329.toInt()
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
    }
}
