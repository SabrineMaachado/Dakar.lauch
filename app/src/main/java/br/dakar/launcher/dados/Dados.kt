package br.dakar.launcher.dados

import android.content.Context

/**
 * Dados que os widgets mostram: música (sessão de mídia), clima (Open-Meteo) e velocidade (GPS).
 * A navegação do mapa ainda é de exemplo (etapa 3).
 */
class Dados(ctx: Context) {
    val midia = Midia(ctx)
    val clima = Clima(ctx)
    val gps = Gps(ctx)

    // Navegação (exemplo, até a etapa 3)
    val instrucao = "400 m"
}
