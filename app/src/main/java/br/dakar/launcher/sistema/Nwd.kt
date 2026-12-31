package br.dakar.launcher.sistema

import android.content.Context
import android.content.Intent
import android.provider.Settings

/**
 * Comunicação com o sistema da central NWD.
 *
 * O sistema NWD guarda o launcher que abre ao ligar na propriedade
 * persist.nwd.launcher.default. Um app comum não pode gravar propriedades "persist.*";
 * a central oferece um caminho: gravar "nome=valor" em Settings.System "nwd_system_prop"
 * e enviar o broadcast com.nwd.action.ACTION_SET_SYSTEM_PROP, que um serviço da NWD aplica.
 *
 * Esse protocolo foi documentado pelo projeto garagemdomadeira/gdm-launcher-k4811.
 * Aqui só usamos os nomes do protocolo; o código é próprio.
 */
object Nwd {
    const val PROP_LAUNCHER = "persist.nwd.launcher.default"
    private const val ACTION_SET_PROP = "com.nwd.action.ACTION_SET_SYSTEM_PROP"
    private const val SETTING_PROP = "nwd_system_prop"

    /** Lê uma propriedade do sistema. Devolve "" se não existir. */
    fun prop(key: String): String {
        try {
            val c = Class.forName("android.os.SystemProperties")
            val v = c.getMethod("get", String::class.java, String::class.java).invoke(null, key, "") as String
            if (v.isNotEmpty()) return v
        } catch (_: Throwable) {
        }
        return try {
            val p = Runtime.getRuntime().exec(arrayOf("getprop", key))
            p.inputStream.bufferedReader().use { it.readText() }.trim()
        } catch (_: Throwable) {
            ""
        }
    }

    /** Pede à central para mudar a propriedade. Confira o resultado depois com [prop]. */
    fun requestSet(context: Context, key: String, value: String): String {
        val notes = StringBuilder()
        try {
            Settings.System.putString(context.contentResolver, SETTING_PROP, "$key=$value")
            notes.append("configuração gravada; ")
        } catch (e: Throwable) {
            notes.append("configuração recusada (${e.javaClass.simpleName}); ")
        }
        try {
            val i = Intent(ACTION_SET_PROP)
            i.putExtra("extra_prop_name", key)
            i.putExtra("extra_prop_value", value)
            context.sendBroadcast(i)
            notes.append("pedido enviado")
        } catch (e: Throwable) {
            notes.append("pedido falhou (${e.javaClass.simpleName})")
        }
        return notes.toString()
    }
}
