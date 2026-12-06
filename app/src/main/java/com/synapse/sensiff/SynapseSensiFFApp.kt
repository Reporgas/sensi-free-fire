package com.synapse.sensiff

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build

class SynapseSensiFFApp : Application() {
    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "SynapseSensiFF Modo Ativo & Reverse",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Mantém o snapshot protegido e permite reverter para as configurações exatas anteriores em 1 toque."
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_ID = "synapse_active_channel"
    }
}
