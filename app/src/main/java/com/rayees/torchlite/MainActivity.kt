package com.rayees.torchlite

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var cameraManager: CameraManager
    private var cameraId: String? = null
    private var torchOn = false
    private var maxStrength = 1
    private var strength = 1
    private lateinit var powerButton: Button
    private lateinit var statusText: TextView
    private lateinit var strengthLabel: TextView
    private lateinit var strengthSlider: SeekBar
    private lateinit var strengthHint: TextView

    private val bg = Color.rgb(16, 18, 22)
    private val panel = Color.rgb(29, 32, 38)
    private val amber = Color.rgb(255, 193, 75)
    private val muted = Color.rgb(165, 171, 182)

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(id: String, enabled: Boolean) {
            if (id == cameraId) {
                torchOn = enabled
                runOnUiThread { updateUi() }
            }
        }

        override fun onTorchModeUnavailable(id: String) {
            if (id == cameraId) {
                torchOn = false
                runOnUiThread {
                    statusText.text = "Flash temporarily unavailable"
                    updateUi()
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        window.decorView.systemUiVisibility = 0
        cameraManager = getSystemService(CAMERA_SERVICE) as CameraManager
        buildUi()
        cameraManager.registerTorchCallback(torchCallback, null)
        detectFlash()
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(28), dp(24), dp(28), dp(24))
            setBackgroundColor(bg)
        }

        val title = TextView(this).apply {
            text = "TORCH LITE"
            textSize = 14f
            letterSpacing = 0.22f
            setTextColor(amber)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        root.addView(title, matchWrap())

        val subtitle = TextView(this).apply {
            text = "Simple. Bright. Ready."
            textSize = 14f
            setTextColor(muted)
            gravity = Gravity.CENTER
        }
        val subParams = matchWrap().apply { topMargin = dp(8); bottomMargin = dp(44) }
        root.addView(subtitle, subParams)

        powerButton = Button(this).apply {
            text = "POWER"
            textSize = 19f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(25, 25, 25))
            setBackgroundTintList(android.content.res.ColorStateList.valueOf(amber))
            isAllCaps = false
            setOnClickListener { toggleTorch() }
        }
        val powerParams = LinearLayout.LayoutParams(dp(190), dp(190)).apply {
            gravity = Gravity.CENTER
            bottomMargin = dp(30)
        }
        root.addView(powerButton, powerParams)

        statusText = TextView(this).apply {
            text = "Checking flashlight…"
            textSize = 15f
            setTextColor(muted)
            gravity = Gravity.CENTER
        }
        root.addView(statusText, matchWrap())

        val strengthCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(18), dp(20), dp(18))
            setBackgroundColor(panel)
        }
        val cardParams = matchWrap().apply { topMargin = dp(42) }
        root.addView(strengthCard, cardParams)

        val strengthRow = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
        }
        strengthLabel = TextView(this).apply {
            text = "Brightness"
            textSize = 16f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
        }
        strengthRow.addView(strengthLabel, LinearLayout.LayoutParams(0, dp(32), 1f))
        strengthCard.addView(strengthRow, matchWrap())

        strengthSlider = SeekBar(this).apply {
            max = 100
            progress = 100
            progressTintList = android.content.res.ColorStateList.valueOf(amber)
            thumbTintList = android.content.res.ColorStateList.valueOf(amber)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (fromUser && maxStrength > 1) {
                        strength = 1 + (progress * (maxStrength - 1) / 100)
                        strengthLabel.text = "Brightness  ·  ${progress.coerceAtLeast(1)}%"
                        if (torchOn) setStrength()
                    }
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }
        strengthCard.addView(strengthSlider, matchWrap())

        strengthHint = TextView(this).apply {
            text = "Brightness control depends on device support."
            textSize = 12f
            setTextColor(muted)
        }
        val hintParams = matchWrap().apply { topMargin = dp(6) }
        strengthCard.addView(strengthHint, hintParams)

        val footer = TextView(this).apply {
            text = "Uses your phone's built-in camera flash"
            textSize = 12f
            setTextColor(muted)
            gravity = Gravity.CENTER
        }
        val footerParams = matchWrap().apply { topMargin = dp(34) }
        root.addView(footer, footerParams)

        setContentView(root)
    }

    private fun detectFlash() {
        try {
            cameraId = cameraManager.cameraIdList.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id)
                    .get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            val id = cameraId
            if (id == null) {
                statusText.text = "No flashlight found on this device"
                powerButton.isEnabled = false
                setBrightnessAvailable(false)
                return
            }
            if (Build.VERSION.SDK_INT >= 33) {
                val characteristics = cameraManager.getCameraCharacteristics(id)
                maxStrength = characteristics.get(
                    android.hardware.camera2.CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL
                ) ?: 1
            }
            setBrightnessAvailable(maxStrength > 1 && Build.VERSION.SDK_INT >= 33)
            updateUi()
        } catch (_: CameraAccessException) {
            statusText.text = "Unable to access flashlight"
        } catch (_: SecurityException) {
            requestCameraPermission()
        }
    }

    private fun setBrightnessAvailable(available: Boolean) {
        strengthSlider.isEnabled = available
        strengthSlider.alpha = if (available) 1f else 0.45f
        strengthHint.text = if (available) {
            "Adjustable on this device"
        } else {
            "This device supports on/off only; brightness control is unavailable."
        }
    }

    private fun toggleTorch() {
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestCameraPermission()
            return
        }
        val id = cameraId ?: return
        try {
            if (torchOn) {
                cameraManager.setTorchMode(id, false)
            } else if (Build.VERSION.SDK_INT >= 33 && maxStrength > 1) {
                cameraManager.turnOnTorchWithStrengthLevel(id, strength.coerceIn(1, maxStrength))
            } else {
                cameraManager.setTorchMode(id, true)
            }
        } catch (_: CameraAccessException) {
            statusText.text = "Flashlight is busy. Try again."
        } catch (_: IllegalArgumentException) {
            statusText.text = "Brightness level is not supported."
        } catch (_: SecurityException) {
            requestCameraPermission()
        }
    }

    private fun setStrength() {
        val id = cameraId ?: return
        if (Build.VERSION.SDK_INT < 33 || maxStrength <= 1) return
        try {
            cameraManager.turnOnTorchWithStrengthLevel(id, strength)
        } catch (_: Exception) {
            statusText.text = "Could not change brightness"
        }
    }

    private fun requestCameraPermission() {
        requestPermissions(arrayOf(Manifest.permission.CAMERA), 41)
    }

    @Deprecated("Deprecated by Android; retained for broad device compatibility")
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 41) {
            if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
                detectFlash()
                toggleTorch()
            } else {
                statusText.text = "Camera permission is needed to use the flashlight."
            }
        }
    }

    private fun updateUi() {
        if (!::statusText.isInitialized) return
        statusText.text = if (torchOn) "FLASHLIGHT ON" else "FLASHLIGHT OFF"
        statusText.setTextColor(if (torchOn) amber else muted)
        powerButton.text = if (torchOn) "ON" else "OFF"
        powerButton.setBackgroundTintList(
            android.content.res.ColorStateList.valueOf(if (torchOn) amber else Color.rgb(75, 80, 90))
        )
        powerButton.setTextColor(if (torchOn) Color.rgb(25, 25, 25) else Color.WHITE)
        if (maxStrength > 1) {
            strengthLabel.text = "Brightness  ·  ${(strength * 100 / maxStrength)}%"
        }
    }

    override fun onDestroy() {
        cameraManager.unregisterTorchCallback(torchCallback)
        if (torchOn) {
            try { cameraId?.let { cameraManager.setTorchMode(it, false) } } catch (_: Exception) {}
        }
        super.onDestroy()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
    private fun matchWrap() = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT
    )
}
