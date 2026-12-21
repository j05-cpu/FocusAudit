package com.focusaudit.app.service

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import com.focusaudit.app.R
import com.focusaudit.app.data.model.PresetTags

class OverlayManager(private val context: Context) {

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private var overlayView: View? = null

    val isShowing: Boolean
        get() = overlayView != null

    @SuppressLint("InflateParams")
    fun showInterruption(
        appName: String,
        minutes: Int,
        onReasonSelected: (reason: String, reclassifyAsWork: Boolean) -> Unit,
        onStopAndClose: () -> Unit,
        onDismiss: () -> Unit
    ): Boolean {
        if (!Settings.canDrawOverlays(context)) {
            NotificationHelper.showFallbackInterruptionNotification(context, appName, minutes)
            return false
        }

        mainHandler.post {
            if (overlayView != null) {
                dismissImmediate()
            }

            val view = LayoutInflater.from(context).inflate(R.layout.overlay_interruption, null)
            val tvTitle = view.findViewById<TextView>(R.id.tv_overlay_title)
            tvTitle.text = "$minutes mins of Timepass on $appName!\nYeh kyun kar rahe ho?"

            val btnBore = view.findViewById<TextView>(R.id.btn_reason_bore)
            val btnStress = view.findViewById<TextView>(R.id.btn_reason_stress)
            val btnHabit = view.findViewById<TextView>(R.id.btn_reason_habit)
            val btnResearch = view.findViewById<TextView>(R.id.btn_reason_research)
            val btnStop = view.findViewById<TextView>(R.id.btn_stop_close)
            val btnSnooze = view.findViewById<TextView>(R.id.btn_overlay_snooze)

            btnBore.setOnClickListener {
                dismissImmediate()
                onReasonSelected("Bore ho raha hoon", false)
            }
            btnStress.setOnClickListener {
                dismissImmediate()
                onReasonSelected("Thak gaya hoon / Stress", false)
            }
            btnHabit.setOnClickListener {
                dismissImmediate()
                onReasonSelected("Aadat se khul gaya", false)
            }
            btnResearch.setOnClickListener {
                dismissImmediate()
                onReasonSelected(PresetTags.REASON_RESEARCH_RECLASSIFY, true)
            }
            btnStop.setOnClickListener {
                dismissImmediate()
                goHome()
                onStopAndClose()
            }
            btnSnooze.setOnClickListener {
                dismissImmediate()
                onDismiss()
            }

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                    WindowManager.LayoutParams.FLAG_DIM_BEHIND,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.CENTER
                dimAmount = 0.65f
            }

            val added = runCatching {
                windowManager.addView(view, params)
                overlayView = view
                true
            }.getOrDefault(false)

            if (!added) {
                NotificationHelper.showFallbackInterruptionNotification(context, appName, minutes)
            }
        }
        return true
    }

    fun dismiss() {
        mainHandler.post { dismissImmediate() }
    }

    private fun dismissImmediate() {
        val current = overlayView ?: return
        runCatching { windowManager.removeView(current) }
        overlayView = null
    }

    private fun goHome() {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        runCatching { context.startActivity(homeIntent) }
    }
}
