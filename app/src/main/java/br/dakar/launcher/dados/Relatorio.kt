package br.dakar.launcher.dados

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.content.FileProvider
import br.dakar.launcher.R
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Relatório de trips, consumo e manutenção para enviar por e-mail. O Dakar só monta o texto e a
 * planilha e abre o Gmail já preenchido: quem envia é você, tocando em Enviar.
 */
object Relatorio {
    private val br = Locale("pt", "BR")
    private val dia = SimpleDateFormat("dd/MM/yyyy", br)
    private val diaHora = SimpleDateFormat("dd/MM/yyyy HH:mm", br)
    private val mesAno = SimpleDateFormat("MM/yyyy", br)
    // Mesmo arredondamento da tela (11,25 vira 11,2 nos dois lugares).
    private val uma = java.text.DecimalFormat("0.0", java.text.DecimalFormatSymbols(br))
    private fun n1(v: Double) = uma.format(v)

    fun texto(): String = buildString {
        appendLine("Dakar: relatório de ${diaHora.format(Date())}")
        appendLine()
        appendLine("TRIPS")
        for (i in 0..2) {
            val t = Trips.lista[i]
            append("Trip ${Trips.nomes[i]}: ${Trips.textoKm(t)}")
            if (t.segundos > 0) append("  ·  ${Trips.textoTempo(t.segundos)}")
            if (t.mediaKmh > 0) append("  ·  média ${Trips.textoVel(t.mediaKmh)}")
            if (t.maxKmh > 0) append("  ·  máx ${Trips.textoVel(t.maxKmh)}")
            appendLine(if (t.ativo) "  (contando)" else "")
        }
        appendLine()
        appendLine("CONSUMO (trip C)")
        Trips.mediaGeral?.let { appendLine("Média geral: ${Trips.textoKmL(it)}") }
        if (Trips.historico.isEmpty()) appendLine("Nenhum abastecimento registrado.")
        for (a in Trips.historico) {
            appendLine("${dia.format(Date(a.quando))}: ${n1(a.km)} km  ·  ${n1(a.litros)} L  ·  ${Trips.textoKmL(a.kmPorLitro)}")
        }
        appendLine()
        appendLine("MANUTENÇÃO")
        for (i in 0..2) {
            val t = Manutencao.itens[i]
            append("${Manutencao.nomes[i]}: a cada ${Trips.textoKmInteiro(t.intervaloKm.toDouble())}")
            append("  ·  rodou ${Trips.textoKmInteiro(t.kmRodados)}")
            append(if (t.faltamKm > 0) "  ·  faltam ${Trips.textoKmInteiro(t.faltamKm)}" else "  ·  PASSOU ${Trips.textoKmInteiro(-t.faltamKm)}")
            t.venceEm?.let { append("  ·  prazo até ${mesAno.format(Date(it))}") }
            appendLine()
        }
        if (!Manutencao.ligada) appendLine("(lembretes desligados)")
        appendLine()
        appendLine("A planilha anexa tem todos os abastecimentos (abre no Excel ou no Google Planilhas).")
    }

    /** Planilha dos abastecimentos, separada por ponto e vírgula (o Excel em português abre direto). */
    fun planilha(): String = buildString {
        append('\uFEFF') // acentos certos no Excel
        appendLine("Data;Km;Litros;Km por litro")
        for (a in Trips.historico.reversed()) {
            appendLine("${dia.format(Date(a.quando))};${n1(a.km)};${n1(a.litros)};${n1(a.kmPorLitro)}")
        }
    }

    fun enviar(c: Context) {
        Trips.carregar(c); Manutencao.carregar(c)
        val hoje = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val pasta = File(c.cacheDir, "relatorio").apply { mkdirs(); listFiles()?.forEach { it.delete() } }
        val arquivo = File(pasta, "dakar-consumo-$hoje.csv").apply { writeText(planilha()) }
        val uri = FileProvider.getUriForFile(c, "br.dakar.launcher.arquivos", arquivo)
        val email = c.getString(R.string.email_carro)
        val i = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            if (email.isNotBlank()) putExtra(Intent.EXTRA_EMAIL, arrayOf(email))
            putExtra(Intent.EXTRA_SUBJECT, "Dakar: relatório de ${dia.format(Date())}")
            putExtra(Intent.EXTRA_TEXT, texto())
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri("planilha", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            // Na tela dividida, o Gmail abre à esquerda (junto do painel); senão, em tela cheia.
            if ((c as? Activity)?.isInMultiWindowMode != true) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val gmail = Intent(i).setPackage("com.google.android.gm")
        try {
            if (gmail.resolveActivity(c.packageManager) != null) c.startActivity(gmail)
            else c.startActivity(Intent.createChooser(i, "Enviar por e-mail").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: Exception) {
            Toast.makeText(c, "Nenhum app de e-mail encontrado na central.", Toast.LENGTH_LONG).show()
        }
    }
}
