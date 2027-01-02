package br.dakar.launcher.diagnostico

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.SystemClock
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import java.security.cert.CertificateException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.net.ssl.SSLException
import javax.net.ssl.SSLHandshakeException

/**
 * Teste de internet do Dakar: explica por que o mapa ou o clima não carregam.
 * Só roda quando se toca em "Testar a internet". Não envia nada sobre o carro nem a posição:
 * o clima é consultado com um ponto fixo de exemplo (centro de São Paulo).
 */
object Rede {

    /** Últimos erros, em memória, para mostrar nos widgets e no teste. */
    @Volatile var erroMapa: String? = null
    @Volatile var erroClima: String? = null

    private val alvos = listOf(
        "Internet em geral (Google)" to "http://connectivitycheck.gstatic.com/generate_204",
        "Mapa (OpenFreeMap)" to "https://tiles.openfreemap.org/styles/liberty",
        "Clima (Open-Meteo)" to "https://api.open-meteo.com/v1/forecast?latitude=-23.55&longitude=-46.63&current=temperature_2m",
    )

    /** Motivo curto, em português, para um erro de conexão. */
    fun motivo(e: Throwable): String {
        val msg = (e.message ?: "").take(140)
        val causa = generateSequence(e) { it.cause }.toList()
        return when {
            causa.any { it is SecurityException } || msg.contains("EPERM") || msg.contains("EACCES") ->
                "o Android não liberou a internet do Dakar depois da atualização. Reinicie a central ($msg)"
            causa.any { it is UnknownHostException } -> "endereço não encontrado, DNS ($msg)"
            causa.any { it is SSLHandshakeException || it is CertificateException } ->
                "certificado de segurança recusado; confira a data e a hora da central ($msg)"
            causa.any { it is SSLException } -> "falha na conexão segura ($msg)"
            causa.any { it is SocketTimeoutException } -> "sem resposta, tempo esgotado"
            causa.any { it is NoRouteToHostException } -> "sem rota até o site ($msg)"
            causa.any { it is ConnectException } -> "conexão recusada ($msg)"
            else -> "${e.javaClass.simpleName}: $msg"
        }
    }

    /** Mesmo que [motivo], para a mensagem de erro em texto que o mapa devolve. */
    fun motivoTexto(msg: String): String = when {
        msg.contains("EPERM") || msg.contains("EACCES") || msg.contains("Permission denied") ->
            "o Android não liberou a internet do Dakar depois da atualização. Reinicie a central (segure o botão de ligar e toque em Reiniciar)"
        msg.contains("resolve host", true) || msg.contains("UnknownHost") -> "endereço não encontrado (DNS)"
        msg.contains("SSL", true) || msg.contains("certificate", true) || msg.contains("CertPath") ->
            "certificado de segurança recusado; confira a data e a hora da central"
        msg.contains("timeout", true) || msg.contains("timed out", true) -> "sem resposta, tempo esgotado"
        else -> msg.take(120)
    }

    /** Roda o teste (demora alguns segundos; chame fora da tela principal). */
    fun testar(ctx: Context): List<Pair<String, String>> {
        val linhas = mutableListOf<Pair<String, String>>()
        val utc = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
        linhas += "Data e hora (UTC) / fuso" to "${utc.format(Date())} / ${TimeZone.getDefault().id}"
        linhas += "Conexão" to conexao(ctx)
        System.getProperty("http.proxyHost")?.takeIf { it.isNotBlank() }?.let {
            linhas += "Proxy" to "$it:${System.getProperty("http.proxyPort")}"
        }
        linhas += "Permissão de internet por app (o que o Android registra)" to permissoes(ctx)
        linhas += "Criar conexão (teste direto)" to try {
            java.net.DatagramSocket().close()
            "permitido"
        } catch (e: Throwable) {
            "bloqueado: ${motivo(e)}"
        }
        linhas += "Número do app no Android (uid)" to android.os.Process.myUid().toString()
        for ((nome, endereco) in alvos) {
            val host = URL(endereco).host
            val dns = try {
                val ips = InetAddress.getAllByName(host)
                val v4 = ips.count { it is Inet4Address }
                val v6 = ips.count { it is Inet6Address }
                "DNS ok ($v4 IPv4, $v6 IPv6)"
            } catch (e: Throwable) {
                "DNS falhou: ${motivo(e)}"
            }
            val http = try {
                val t0 = SystemClock.elapsedRealtime()
                val c = URL(endereco).openConnection() as HttpURLConnection
                c.connectTimeout = 10_000
                c.readTimeout = 10_000
                c.setRequestProperty("User-Agent", "DakarLauncher")
                try {
                    val code = c.responseCode
                    val ms = SystemClock.elapsedRealtime() - t0
                    if (code in 200..299) "funciona (resposta $code, $ms ms)" else "o site respondeu $code"
                } finally {
                    c.disconnect()
                }
            } catch (e: Throwable) {
                "falhou: ${motivo(e)}"
            }
            linhas += nome to "$dns\n$http"
        }
        linhas += "Ajustes da central ligados a rede (só leitura)" to ajustesDeRede(ctx)
        linhas += "Propriedades do sistema ligadas a rede (só leitura)" to propriedadesDeRede()
        linhas += "Tela dividida: últimos passos" to br.dakar.launcher.sistema.Dividir.passos()
        linhas += "Ao ligar a central: últimos passos" to br.dakar.launcher.dados.TocarAoLigar.passos()
        linhas += "Último erro do mapa" to (erroMapa ?: "nenhum")
        linhas += "Último erro do clima" to (erroClima ?: "nenhum")
        return linhas
    }

    private val apps = listOf(
        "Dakar" to "br.dakar.launcher",
        "Waze" to "com.waze",
        "Google Maps" to "com.google.android.apps.maps",
        "Spotify" to "com.spotify.music",
        "AGAMA" to "altergames.carlauncher",
    )

    /** Se o Android considera que cada app tem a permissão de internet (e de localização). */
    private fun permissoes(ctx: Context): String {
        val pm = ctx.packageManager
        return apps.joinToString("\n") { (nome, pkg) ->
            try {
                pm.getPackageInfo(pkg, 0)
                val net = pm.checkPermission(android.Manifest.permission.INTERNET, pkg) == android.content.pm.PackageManager.PERMISSION_GRANTED
                val gps = pm.checkPermission(android.Manifest.permission.ACCESS_FINE_LOCATION, pkg) == android.content.pm.PackageManager.PERMISSION_GRANTED
                val info = pm.getApplicationInfo(pkg, 0)
                val sistema = (info.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0
                @Suppress("DEPRECATION") val instalador = try { pm.getInstallerPackageName(pkg) } catch (_: Throwable) { null }
                "$nome: internet ${if (net) "sim" else "NÃO"}, localização ${if (gps) "sim" else "NÃO"}, " +
                    (if (sistema) "do sistema" else "instalado por ${instalador ?: "arquivo/desconhecido"}") + ", uid ${info.uid}"
            } catch (_: Throwable) {
                "$nome: não instalado"
            }
        }
    }

    private val chaveDeRede = Regex("white|black|firewall|internet|netctrl|net_?control|network_?(access|control|perm|manage)|traffic|flow|data_?(control|limit|permission)|uid_?net", RegexOption.IGNORE_CASE)

    /** Ajustes (Settings) cujo nome fala de rede, lista branca ou bloqueio. Só lê. */
    private fun ajustesDeRede(ctx: Context): String {
        val achados = mutableListOf<String>()
        for (tabela in listOf("system", "global", "secure")) {
            try {
                ctx.contentResolver.query(android.net.Uri.parse("content://settings/$tabela"), arrayOf("name", "value"), null, null, null)?.use { c ->
                    while (c.moveToNext()) {
                        val nome = c.getString(0) ?: continue
                        if (chaveDeRede.containsMatchIn(nome)) achados += "$tabela.$nome = ${(c.getString(1) ?: "").take(90)}"
                    }
                }
            } catch (_: Throwable) {
                achados += "$tabela: não consegui ler"
            }
        }
        return achados.take(20).joinToString("\n").ifEmpty { "nenhum" }
    }

    /** Propriedades do sistema (getprop) que falam de rede, lista branca ou bloqueio. Só lê. */
    private fun propriedadesDeRede(): String = try {
        val p = Runtime.getRuntime().exec(arrayOf("getprop"))
        val linhas = p.inputStream.bufferedReader().readLines()
        p.destroy()
        linhas.filter { chaveDeRede.containsMatchIn(it) || (it.contains("nwd", true) && it.contains("net", true)) }
            .take(20).joinToString("\n") { it.take(110) }.ifEmpty { "nenhuma" }
    } catch (e: Throwable) {
        "não consegui ler (${e.javaClass.simpleName})"
    }

    private fun conexao(ctx: Context): String = try {
        val cm = ctx.getSystemService(ConnectivityManager::class.java)
        val rede = cm.activeNetwork
        if (rede == null) {
            "o Android diz que não há conexão ativa"
        } else {
            val cap = cm.getNetworkCapabilities(rede)
            val tipo = when {
                cap == null -> "desconhecida"
                cap.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
                cap.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "chip (dados móveis)"
                cap.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "cabo/USB"
                cap.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
                else -> "outra"
            }
            val validada = cap?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
            val lp = cm.getLinkProperties(rede)
            val v4 = lp?.linkAddresses?.any { it.address is Inet4Address } == true
            val v6 = lp?.linkAddresses?.any { it.address is Inet6Address && !it.address.isLinkLocalAddress } == true
            val dns = lp?.dnsServers?.joinToString { it.hostAddress ?: "" } ?: "?"
            "$tipo; " + (if (validada) "internet confirmada pelo Android" else "Android NÃO confirmou a internet") +
                "; endereço " + listOfNotNull(if (v4) "IPv4" else null, if (v6) "IPv6" else null).ifEmpty { listOf("nenhum") }.joinToString("+") +
                "; DNS $dns"
        }
    } catch (e: Throwable) {
        "não consegui ler (${e.javaClass.simpleName})"
    }
}
