package br.dakar.launcher.dados

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

data class Musica(val titulo: String, val artista: String, val corFundo: Color, val corSol: Color)

data class Dia(val nome: String, val icone: String, val max: Int)

/**
 * Dados que os widgets mostram. Na etapa 1 são exemplos fixos; na etapa 2 cada parte passa a
 * vir de uma fonte real (sessão de mídia, AudioManager, Open-Meteo e GPS) sem mudar os widgets.
 */
class Dados {
    // Música (exemplo)
    val musicas = listOf(
        Musica("Estrada de Terra", "Banda Exemplo", Color(0xFF2F4858), Color(0xFFC9D6DC)),
        Musica("Luz da Serra", "Trio Amostra", Color(0xFF1F7A8C), Color(0xFFBFE3DD)),
        Musica("Domingo Cedo", "Dupla Modelo", Color(0xFF7D5BA6), Color(0xFFF3C4D8)),
    )
    var faixa by mutableIntStateOf(0)
    var tocando by mutableStateOf(true)
    var volume by mutableIntStateOf(60)
    val musica get() = musicas[faixa]

    fun anterior() { faixa = (faixa + musicas.size - 1) % musicas.size }
    fun proxima() { faixa = (faixa + 1) % musicas.size }
    fun tocarPausar() { tocando = !tocando }
    fun volumeMais() { volume = minOf(100, volume + 10) }
    fun volumeMenos() { volume = maxOf(0, volume - 10) }

    // Clima (exemplo)
    var temperatura by mutableStateOf<Int?>(27)
    val previsao = listOf(Dia("sex", "rain", 25), Dia("sáb", "cloud", 26), Dia("dom", "sun", 29), Dia("seg", "sun", 30))

    // Velocidade: o widget mostra o exemplo; a trava da edição usa [velocidadeReal], que só
    // existe quando o GPS estiver ligado (etapa 2). Sem ela, a edição fica liberada.
    var velocidadeExemplo by mutableIntStateOf(46)
    var velocidadeReal by mutableStateOf<Int?>(null)

    // Navegação (exemplo)
    val instrucao = "400 m"
}
