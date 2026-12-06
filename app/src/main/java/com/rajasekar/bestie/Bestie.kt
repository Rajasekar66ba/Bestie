package com.rajasekar.bestie

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView

/** Bestie pops up over the home screen / any app with a speech bubble. */
object Bestie {
    fun show(ctx: Context, text: String) {
        if (!Settings.canDrawOverlays(ctx)) return
        val h = Handler(Looper.getMainLooper())
        h.post {
            val wm = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            val root = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.BOTTOM
                setPadding(24, 24, 24, 24)
            }
            val avatar = TextView(ctx).apply { this.text = "👩‍🦰"; textSize = 56f }
            val bubble = TextView(ctx).apply {
                this.text = text
                textSize = 15f
                setTextColor(Color.BLACK)
                setPadding(36, 26, 36, 26)
                maxWidth = (ctx.resources.displayMetrics.widthPixels * 0.62).toInt()
                background = GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = 44f
                    setStroke(3, Color.parseColor("#FF80AB"))
                }
            }
            root.addView(avatar)
            root.addView(bubble)
            val lp = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
            ).apply { gravity = Gravity.BOTTOM or Gravity.START; y = 220 }
            root.scaleX = 0f
            root.scaleY = 0f
            wm.addView(root, lp)
            root.animate().scaleX(1f).scaleY(1f).setDuration(350).start()
            val close = { runCatching { wm.removeView(root) }; Unit }
            root.setOnClickListener { close() }
            h.postDelayed({ close() }, 12000)
        }
    }
}
