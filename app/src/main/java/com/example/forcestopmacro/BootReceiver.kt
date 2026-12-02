package com.example.forcestopmacro

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

// El servicio de accesibilidad se reinicia solo al encender el TV si está habilitado.
// Este receiver solo asegura que el proceso de la app se cargue en el arranque.
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        MainActivity.tryEnableService(context)
    }
}
