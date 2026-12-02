package com.example.forcestopmacro

import android.Manifest
import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.KeyEvent
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(80, 80, 80, 80)
        }
        val info = TextView(this).apply {
            textSize = 20f
            text = "1) Activa el servicio de accesibilidad.\n" +
                    "2) Elige el botón del control (por defecto: botón ROJO).\n" +
                    "3) En cualquier app, pulsa ese botón: se fuerza su detención."
        }
        val btnAccess = Button(this).apply {
            text = "Abrir ajustes de accesibilidad"
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        }
        val btnLearn = Button(this).apply {
            text = "Elegir botón del control"
            setOnClickListener {
                getSharedPreferences("cfg", MODE_PRIVATE).edit().putBoolean("learn", true).apply()
                text = "Pulsa ahora el botón deseado en el control... (sal de la app primero)"
            }
        }
        layout.addView(info); layout.addView(btnAccess); layout.addView(btnLearn)
        setContentView(layout)
        tryEnableService(this)
    }

    companion object {
        // Si se concedió WRITE_SECURE_SETTINGS por ADB, se auto-habilita el servicio
        fun tryEnableService(ctx: Context) {
            if (ctx.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) != PackageManager.PERMISSION_GRANTED) return
            val me = ComponentName(ctx, MacroService::class.java).flattenToString()
            val cur = Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: ""
            if (!cur.contains(me)) {
                Settings.Secure.putString(ctx.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
                    if (cur.isEmpty()) me else "$cur:$me")
                Settings.Secure.putInt(ctx.contentResolver, Settings.Secure.ACCESSIBILITY_ENABLED, 1)
            }
        }
    }
}
