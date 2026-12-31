package br.dakar.launcher.dados

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Serviço que o Android exige para entregar as sessões de mídia (música tocando) a um app.
 * Não lê nem guarda o conteúdo das notificações: só avisa a tela quando conecta.
 */
class Notificacoes : NotificationListenerService() {

    override fun onListenerConnected() {
        aoConectar?.invoke()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) = Unit
    override fun onNotificationRemoved(sbn: StatusBarNotification?) = Unit

    companion object {
        /** A tela inicial se registra aqui para atualizar a música assim que o acesso funciona. */
        @Volatile
        var aoConectar: (() -> Unit)? = null
    }
}
