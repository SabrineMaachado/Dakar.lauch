package br.dakar.launcher.dados

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.IBinder
import android.os.Looper
import br.dakar.launcher.MainActivity
import br.dakar.launcher.R

/**
 * Conta os trips mesmo com o Waze em tela cheia ou o Dakar fechado. Só roda enquanto algum trip
 * está ligado. O Android exige um aviso fixo na barra de notificações enquanto ele roda.
 */
class TripServico : Service(), LocationListener {

    private val lm by lazy { getSystemService(LocationManager::class.java) }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        Trips.carregar(this)
        Manutencao.carregar(this)
        startForeground(ID, aviso())
        try {
            lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, this, Looper.getMainLooper())
        } catch (_: SecurityException) {
            stopSelf()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!Trips.precisaContar(this)) stopSelf()
        else getSystemService(NotificationManager::class.java).notify(ID, aviso())
        return START_STICKY
    }

    override fun onDestroy() {
        try { lm.removeUpdates(this) } catch (_: Exception) { }
        Trips.salvar(this)
        Manutencao.salvar(this)
        super.onDestroy()
    }

    override fun onLocationChanged(l: Location) {
        Trips.novaPosicao(this, l)
        if (!Trips.precisaContar(this)) stopSelf()
    }

    @Deprecated("Exigido no Android 10")
    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
    override fun onProviderEnabled(provider: String) = Unit
    override fun onProviderDisabled(provider: String) = Unit

    private fun aviso(): Notification {
        val nm = getSystemService(NotificationManager::class.java)
        nm.deleteNotificationChannel("trip") // canal antigo (versões até a 13)
        if (nm.getNotificationChannel(CANAL) == null) {
            // Importância mínima: fica recolhido embaixo das notificações, sem ícone na barra.
            nm.createNotificationChannel(
                NotificationChannel(CANAL, "Contagem de km", NotificationManager.IMPORTANCE_MIN).apply {
                    description = "Trips e lembretes de manutenção contando pelo GPS"
                    setShowBadge(false)
                }
            )
        }
        val trips = Trips.lista.indices.filter { Trips.lista[it].ativo }.joinToString(", ") { "trip " + Trips.nomes[it] }
        val quais = listOfNotNull(trips.ifEmpty { null }, if (Manutencao.ligada) "manutenção" else null).joinToString(" e ")
        val abrir = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), 0,
        )
        return Notification.Builder(this, CANAL)
            .setSmallIcon(R.drawable.ic_trip)
            .setContentTitle("Dakar: contando km")
            .setContentText(quais.ifEmpty { "trip" })
            .setOngoing(true)
            .setContentIntent(abrir)
            .build()
    }

    companion object {
        private const val CANAL = "contagem"
        private const val ID = 7

        /** Liga o serviço se algum trip está contando; senão, desliga. */
        fun atualizar(c: Context) {
            val i = Intent(c, TripServico::class.java)
            try {
                if (Trips.precisaContar(c)) c.startService(i) else c.stopService(i)
            } catch (_: Exception) {
            }
        }
    }
}
