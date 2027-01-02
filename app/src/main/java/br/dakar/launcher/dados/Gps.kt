package br.dakar.launcher.dados

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import br.dakar.launcher.sistema.Prefs
import kotlin.math.roundToInt

/**
 * Velocidade pelo GPS da central e a posição aproximada para a previsão do tempo.
 * Liga só enquanto a tela inicial está visível.
 */
class Gps(private val ctx: Context) : LocationListener {
    private val lm = ctx.getSystemService(LocationManager::class.java)
    private val prefs = ctx.getSharedPreferences(Prefs.ARQUIVO, Context.MODE_PRIVATE)
    private val handler = Handler(Looper.getMainLooper())

    /** km/h; null quando não há sinal do GPS nos últimos segundos. */
    var velocidade by mutableStateOf<Int?>(null)
        private set
    var permitido by mutableStateOf(false)
        private set

    /** Posição exata para o mapa. Fica só na memória: não é salva nem enviada. */
    var local by mutableStateOf<Location?>(null)
        private set

    /** Para onde o carro aponta (graus a partir do norte). Guarda o último rumo em movimento. */
    var rumo by mutableStateOf<Float?>(null)
        private set
    private var baseRumo: Location? = null

    private var anterior: Location? = null
    private var ultimoSinal = 0L
    private var ligado = false

    private val conferir = object : Runnable {
        override fun run() {
            if (SystemClock.elapsedRealtime() - ultimoSinal > SEM_SINAL_MS) velocidade = null
            if (ligado) handler.postDelayed(this, 2000)
        }
    }

    fun iniciar() {
        permitido = ctx.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!permitido || ligado) return
        try {
            lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, this, Looper.getMainLooper())
            ligado = true
            handler.postDelayed(conferir, 2000)
            for (p in listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)) {
                lm.getLastKnownLocation(p)?.let { if (local == null) local = it; guardarPosicao(it); return }
            }
        } catch (_: Exception) {
            // Sem GPS ou permissão retirada nas configurações: o app segue sem velocidade.
        }
    }

    fun parar() {
        if (!ligado) return
        try { lm.removeUpdates(this) } catch (_: Exception) { }
        ligado = false
        handler.removeCallbacks(conferir)
        velocidade = null
        anterior = null
    }

    override fun onLocationChanged(l: Location) {
        val a = anterior
        val kmh = when {
            l.hasSpeed() -> l.speed * 3.6
            a != null && l.time > a.time -> l.distanceTo(a) / ((l.time - a.time) / 1000.0) * 3.6
            else -> 0.0
        }
        // Abaixo de 4 km/h é o tremido do GPS com o carro parado: mostra 0.
        velocidade = if (kmh < 4.0) 0 else kmh.roundToInt()
        ultimoSinal = SystemClock.elapsedRealtime()
        anterior = l
        atualizarRumo(l)
        local = l
        guardarPosicao(l)
    }

    private fun atualizarRumo(l: Location) {
        if (l.hasBearing() && l.hasSpeed() && l.speed > 2f) {
            rumo = l.bearing
            baseRumo = l
            return
        }
        // GPS sem rumo: calcula pelo caminho percorrido (só depois de andar uns metros, para não tremer).
        val b = baseRumo
        if (b == null) baseRumo = l
        else if (b.distanceTo(l) > 12f) {
            rumo = (b.bearingTo(l) + 360f) % 360f
            baseRumo = l
        }
    }

    // No Android 10 estes métodos não têm implementação padrão: sem eles o app fecharia.
    @Deprecated("Exigido no Android 10")
    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
    override fun onProviderEnabled(provider: String) = Unit
    override fun onProviderDisabled(provider: String) {
        velocidade = null
    }

    /** Guarda só a posição aproximada (2 casas decimais, cerca de 1 km), usada para o clima. */
    private fun guardarPosicao(l: Location) {
        prefs.edit()
            .putFloat(Prefs.LAT, aproximar(l.latitude).toFloat())
            .putFloat(Prefs.LON, aproximar(l.longitude).toFloat())
            .apply()
    }

    /** Posição aproximada salva, ou null se o GPS nunca respondeu. */
    fun posicao(): Pair<Double, Double>? {
        if (!prefs.contains(Prefs.LAT)) return null
        return prefs.getFloat(Prefs.LAT, 0f).toDouble() to prefs.getFloat(Prefs.LON, 0f).toDouble()
    }

    companion object {
        const val SEM_SINAL_MS = 5000L
        fun aproximar(v: Double) = (v * 100).roundToInt() / 100.0
    }
}
