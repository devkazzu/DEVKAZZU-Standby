package com.devkazzu.standby

import android.content.pm.ActivityInfo
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.devkazzu.standby.data.settings.DataStoreSettingsRepository
import com.devkazzu.standby.domain.model.OrientationChoice
import com.devkazzu.standby.feature.standby.StandbyApp

class MainActivity : ComponentActivity() {
    private val settingsRepository by lazy { DataStoreSettingsRepository(applicationContext) }
    private var immersiveEnabled = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.BLACK
        window.navigationBarColor = android.graphics.Color.BLACK
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        setContent { StandbyApp(settingsRepository) }
    }

    fun applyImmersiveMode(enabled: Boolean) {
        immersiveEnabled = enabled
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        if (enabled) {
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    fun setKeepScreenOn(enabled: Boolean) {
        if (enabled) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    /** Brightness is scoped to this app window. null restores the user's system setting. */
    fun setWindowBrightness(value: Float?) {
        val attributes = window.attributes
        attributes.screenBrightness = value?.coerceIn(0.02f, 1f)
            ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        window.attributes = attributes
    }

    fun setOrientation(choiceId: String) {
        requestedOrientation = when (OrientationChoice.fromId(choiceId)) {
            OrientationChoice.AUTO -> ActivityInfo.SCREEN_ORIENTATION_SENSOR
            OrientationChoice.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            OrientationChoice.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && immersiveEnabled) applyImmersiveMode(true)
    }
}
