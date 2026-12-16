package com.willian.escudo.call

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telecom.Call
import androidx.core.app.NotificationCompat
import androidx.core.app.Person
import com.willian.escudo.R
import com.willian.escudo.data.ContactsRepo
import com.willian.escudo.data.SimRepo
import com.willian.escudo.engine.PhoneUtil

object CallNotifier {
    private const val CANAL = "chamadas"
    private const val CANAL_DISCRETO = "chamadas_discreta"
    private const val ID = 4242

    const val A_ATENDER = "com.willian.escudo.ATENDER"
    const val A_RECUSAR = "com.willian.escudo.RECUSAR"
    const val A_DESLIGAR = "com.willian.escudo.DESLIGAR"

    private fun acao(ctx: Context, nome: String): PendingIntent =
        PendingIntent.getBroadcast(
            ctx, nome.hashCode(),
            Intent(ctx, CallActionReceiver::class.java).setAction(nome),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

    /** Cria, atualiza ou remove a notificação conforme as chamadas ativas. */
    fun atualizar(ctx: Context) {
        try {
            val nm = ctx.getSystemService(NotificationManager::class.java)
            val c = CallManager.principal()
            if (c == null) {
                nm.cancel(ID)
                return
            }
            // Chamada tocando: canal alto, só a notificação (banner com o celular em uso, tela de bloqueio
            // quando bloqueado), com Atender/Recusar. Sem intent de tela cheia: a tela cheia abre ao tocar
            // na notificação ou ao desbloquear (CallService).
            nm.createNotificationChannel(
                NotificationChannel(CANAL, "Chamadas (tela cheia)", NotificationManager.IMPORTANCE_HIGH).apply {
                    lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                    setSound(null, null)
                }
            )
            // Chamada em andamento: canal discreto, só na cortina de notificações.
            nm.createNotificationChannel(
                NotificationChannel(CANAL_DISCRETO, "Chamadas (discreta)", NotificationManager.IMPORTANCE_LOW).apply {
                    lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                    setSound(null, null)
                    enableVibration(false)
                }
            )
            val numero = CallManager.numero(c)
            val oculto = numero.isNullOrBlank()
            val nome = ContactsRepo.nomePara(ctx, numero) ?: PhoneUtil.pretty(numero, oculto)
            val tela = PendingIntent.getActivity(
                ctx, 1,
                Intent(ctx, InCallActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val estado = CallManager.estado(c)
            val tocando = estado == Call.STATE_RINGING
            val b = NotificationCompat.Builder(ctx, if (tocando) CANAL else CANAL_DISCRETO)
                .setSmallIcon(R.drawable.ic_stat_shield)
                .setCategory(NotificationCompat.CATEGORY_CALL)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setContentIntent(tela)

            val origem = PhoneUtil.origem(numero)
            val chipTxt = SimRepo.rotuloDe(ctx, c.details?.accountHandle)
            val sub = listOfNotNull(origem?.removePrefix("Origem provável: "), chipTxt).joinToString(" · ")
            if (sub.isNotBlank()) b.setSubText(sub)

            if (estado == Call.STATE_RINGING) {
                val km = ctx.getSystemService(android.app.KeyguardManager::class.java)
                val pm = ctx.getSystemService(android.os.PowerManager::class.java)
                val emUso = !(km?.isKeyguardLocked ?: false) && (pm?.isInteractive ?: true)
                if (emUso) {
                    // Celular em uso: estilo de chamada COM intent de tela cheia. O Android não abre a tela
                    // cheia com o aparelho em uso; mostra o banner e o MANTÉM até você atender/recusar
                    // (sem o intent o banner some em poucos segundos).
                    val pessoa = Person.Builder().setName(nome).setImportant(true).build()
                    b.setStyle(
                        NotificationCompat.CallStyle.forIncomingCall(
                            pessoa, acao(ctx, A_RECUSAR), acao(ctx, A_ATENDER)
                        )
                    )
                        .setFullScreenIntent(tela, true)
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                } else {
                    // Bloqueado/tela apagada: notificação comum, sem tela cheia (abre ao tocar ou desbloquear).
                    b.setContentTitle(nome)
                        .setContentText("Chamada recebida")
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setColor(0xFF2E7D32.toInt())
                        .addAction(0, "Recusar", acao(ctx, A_RECUSAR))
                        .addAction(0, "Atender", acao(ctx, A_ATENDER))
                }
            } else {
                b.setContentTitle(nome)
                    .setContentText(if (estado == Call.STATE_HOLDING) "Em espera" else "Em chamada")
                    .addAction(0, "Desligar", acao(ctx, A_DESLIGAR))
            }
            nm.notify(ID, b.build())
        } catch (e: Exception) {
            // notificação é acessório; a tela de chamada continua funcionando
        }
    }
}

/** Recebe os botões Atender / Recusar / Desligar da notificação. */
class CallActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val c = CallManager.principal() ?: return
        when (intent.action) {
            CallNotifier.A_ATENDER -> CallManager.atender(c)
            CallNotifier.A_RECUSAR -> CallManager.recusar(c)
            CallNotifier.A_DESLIGAR -> CallManager.desligar(c)
        }
    }
}
