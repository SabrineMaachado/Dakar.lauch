package br.dakar.launcher.dados

import android.content.Context

/**
 * Dados que os widgets mostram: música (sessão de mídia), clima (Open-Meteo) e velocidade (GPS).
 * O mapa usa o GPS direto ([Gps.local]).
 */
class Dados(ctx: Context) {
    val midia = Midia(ctx)
    val clima = Clima(ctx)
    val gps = Gps(ctx)
}
