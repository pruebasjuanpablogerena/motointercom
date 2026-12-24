package co.radio

import com.motointercom.app.R
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder

/**
 * Mantiene la radio sonando aunque se salga de la pantalla de radio (al menú,
 * a la sala por internet o a otra app). Android exige para eso una
 * notificación fija, como la de Spotify: esa notificación trae un botón
 * "Apagar radio".
 *
 * Lo arranca y lo detiene ReproductorRadio; no hace falta llamarlo desde otro lado.
 */
class RadioService : Service() {

    companion object {
        private const val CANAL_ID = "moto_intercom_radio"
        private const val NOTI_ID = 5001
        private const val ACCION_PAUSA = "co.radio.PAUSA_RADIO"
        private const val ACCION_APAGAR = "co.radio.APAGAR_RADIO"

        fun iniciar(contexto: Context) {
            try {
                androidx.core.content.ContextCompat.startForegroundService(
                    contexto, Intent(contexto, RadioService::class.java)
                )
            } catch (e: Exception) {
                // Si Android no deja arrancarlo, la radio suena igual mientras la app esté abierta.
            }
        }

        fun detener(contexto: Context) {
            try { contexto.stopService(Intent(contexto, RadioService::class.java)) } catch (e: Exception) {}
        }

        /** Actualiza el texto de la notificación (qué emisora suena). */
        fun actualizar(contexto: Context, texto: String) {
            if (!ReproductorRadio.estaSonando()) return
            try {
                contexto.getSystemService(NotificationManager::class.java)
                    .notify(NOTI_ID, construirNotificacion(contexto, texto))
            } catch (e: Exception) {}
        }

        private fun construirNotificacion(contexto: Context, texto: String): Notification {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val canal = NotificationChannel(CANAL_ID, "Radio Fm Plus", NotificationManager.IMPORTANCE_LOW)
                contexto.getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
            }
            val abrirRadio = PendingIntent.getActivity(
                contexto, 0, Intent(contexto, Main::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val apagar = PendingIntent.getService(
                contexto, 1, Intent(contexto, RadioService::class.java).setAction(ACCION_APAGAR),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val pausa = PendingIntent.getService(
                contexto, 2, Intent(contexto, RadioService::class.java).setAction(ACCION_PAUSA),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val enPausa = ReproductorRadio.pausada
            @Suppress("DEPRECATION")
            val base = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(contexto, CANAL_ID) else Notification.Builder(contexto)
            base.style = Notification.MediaStyle().setMediaSession(Botones.sesion?.sessionToken).setShowActionsInCompactView(0, 1)
            Cancion.caratula?.let { base.setLargeIcon(it) }
            val cancion = Cancion.texto()
            return base
                .setContentTitle(if (cancion.isEmpty()) "📻 Radio Fm Plus" else cancion)
                .setContentText(texto)
                .setOnlyAlertOnce(true)
                .setSmallIcon(R.drawable.ic_visual)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setDeleteIntent(apagar)
                .setContentIntent(abrirRadio)
                .setOngoing(true)
                .addAction(
                    Notification.Action.Builder(
                        android.graphics.drawable.Icon.createWithResource(contexto, if (enPausa) android.R.drawable.ic_media_play else android.R.drawable.ic_media_pause),
                        if (enPausa) "Reanudar" else "Pausar", pausa
                    ).build()
                )
                .addAction(
                    Notification.Action.Builder(
                        android.graphics.drawable.Icon.createWithResource(contexto, R.drawable.ic_cerrar),
                        "Apagar radio", apagar
                    ).build()
                )
                .build()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Botones.iniciar(applicationContext)
        // Android exige mostrar la notificación de inmediato, también cuando se
        // toca "Apagar radio" (luego se quita sola al detener el servicio).
        val notificacion = construirNotificacion(this, ReproductorRadio.estado)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(NOTI_ID, notificacion, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
            } else {
                startForeground(NOTI_ID, notificacion)
            }
        } catch (e: Exception) {}

        if (intent?.action == ACCION_PAUSA && ReproductorRadio.estaSonando()) {
            if (ReproductorRadio.pausada) ReproductorRadio.reanudar() else ReproductorRadio.pausar()
            return START_STICKY
        }
        // El celular cerró la app para liberar memoria y Android revivió el servicio: sigue la emisora que sonaba.
        if (intent == null && !ReproductorRadio.estaSonando() && getSharedPreferences("uso", 0).getBoolean("sonando", false)) {
            Botones.ultima()
            if (ReproductorRadio.estaSonando()) return START_STICKY
        }
        if (intent?.action == ACCION_APAGAR || !ReproductorRadio.estaSonando()) {
            ReproductorRadio.detener()
            stopForeground(true)
            stopSelf()
        }
        return if (ReproductorRadio.estaSonando()) START_STICKY else START_NOT_STICKY
    }
}
