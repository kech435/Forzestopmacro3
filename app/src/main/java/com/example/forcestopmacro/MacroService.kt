package com.example.forcestopmacro

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast

class MacroService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private var pending = false
    private var step = 0
    private var lastPkg: String? = null

    private val stopLabels = listOf("Force stop", "Forzar detención", "Forzar parada", "Forzar cierre", "Detener")
    private val okLabels = listOf("OK", "Aceptar", "Sí", "Yes")

    override fun onServiceConnected() {
        super.onServiceConnected()
        Toast.makeText(this, "Macro activa", Toast.LENGTH_SHORT).show()
    }

    // Detecta el botón del control remoto
    override fun onKeyEvent(e: KeyEvent): Boolean {
        val prefs = getSharedPreferences("cfg", MODE_PRIVATE)

        // Modo "aprender botón": el siguiente botón pulsado queda guardado
        if (prefs.getBoolean("learn", false)) {
            if (e.action == KeyEvent.ACTION_DOWN) {
                prefs.edit().putInt("key", e.keyCode).putBoolean("learn", false).apply()
                Toast.makeText(this, "Botón guardado: ${KeyEvent.keyCodeToString(e.keyCode)}", Toast.LENGTH_LONG).show()
            }
            return true
        }

        val trigger = prefs.getInt("key", KeyEvent.KEYCODE_PROG_RED)
        if (e.keyCode != trigger) return false
        if (e.action == KeyEvent.ACTION_DOWN && e.repeatCount == 0) runMacro()
        return true // consume el botón
    }

    private fun runMacro() {
        val pkg = rootInActiveWindow?.packageName?.toString() ?: lastPkg ?: return
        if (pkg == packageName || pkg == "com.android.settings") return

        pending = true
        step = 0
        startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        // Seguridad: cancela si algo falla
        handler.removeCallbacksAndMessages(null)
        handler.postDelayed({ pending = false }, 6000)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        val pkg = event.packageName?.toString()
        if (!pending) {
            if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
                pkg != null && pkg != "com.android.settings" && pkg != packageName &&
                !pkg.contains("systemui")
            ) lastPkg = pkg
            return
        }
        val root = rootInActiveWindow ?: return

        if (step == 0) {
            findClickable(root, stopLabels, "com.android.settings:id/right_button")?.let {
                if (it.isEnabled && it.performAction(AccessibilityNodeInfo.ACTION_CLICK)) step = 1
            }
        } else if (step == 1) {
            findClickable(root, okLabels, "android:id/button1")?.let {
                if (it.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                    pending = false
                    handler.postDelayed({ performGlobalAction(GLOBAL_ACTION_HOME) }, 300)
                }
            }
        }
    }

    private fun findClickable(root: AccessibilityNodeInfo, labels: List<String>, viewId: String): AccessibilityNodeInfo? {
        val candidates = mutableListOf<AccessibilityNodeInfo>()
        candidates += root.findAccessibilityNodeInfosByViewId(viewId)
        labels.forEach { candidates += root.findAccessibilityNodeInfosByText(it) }
        for (n in candidates) {
            var cur: AccessibilityNodeInfo? = n
            while (cur != null) {
                if (cur.isClickable) return cur
                cur = cur.parent
            }
        }
        return null
    }

    override fun onInterrupt() {}
}
