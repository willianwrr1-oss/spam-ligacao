package com.willian.escudo.call

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.app.NotificationCompat
import androidx.core.app.Person
import com.willian.escudo.R
import com.willian.escudo.data.ContactsRepo
import com.willian.escudo.data.Store
import com.willian.escudo.engine.PhoneUtil
import com.willian.escudo.ui.EscudoTheme
import com.willian.escudo.ui.SimulacaoScreen

/** Simula uma ligação recebida (notificação e tela cheia) para conferir como fica. */
object Simulacao {
    private const val CANAL = "simulacao"
    private const val ID = 4243
    const val EXTRA_NUMERO = "numero"
    const val EXTRA_ATENDIDA = "atendida"
    const val A_ATENDER = "com.willian.escudo.SIM_ATENDER"
    const val A_RECUSAR = "com.willian.escudo.SIM_RECUSAR"

    private fun telaIntent(ctx: Context, numero: String, atendida: Boolean): Intent =
        Intent(ctx, SimulacaoActivity::class.java)
            .putExtra(EXTRA_NUMERO, numero)
            .putExtra(EXTRA_ATENDIDA, atendida)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)

    private fun acao(ctx: Context, nome: String, numero: String): PendingIntent =
        PendingIntent.getBroadcast(
            ctx, nome.hashCode(),
            Intent(ctx, SimulacaoReceiver::class.java).setAction(nome).putExtra(EXTRA_NUMERO, numero),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

    /** [telaCheia] true = notificação com intenção de tela cheia (como a real) e abre a tela direto. */
    fun iniciar(ctx: Context, numero: String, telaCheia: Boolean, atrasoSeg: Int) {
        val app = ctx.applicationContext
        Handler(Looper.getMainLooper()).postDelayed({
            try {
                notificar(app, numero, telaCheia)
                if (telaCheia) app.startActivity(telaIntent(app, numero, false))
            } catch (e: Exception) {
            }
        }, atrasoSeg * 1000L)
    }

    private fun notificar(ctx: Context, numero: String, telaCheia: Boolean) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CANAL, "Simulação de chamada", NotificationManager.IMPORTANCE_HIGH).apply {
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setSound(null, null)
            }
        )
        val oculto = numero.isBlank()
        val nome = ContactsRepo.nomePara(ctx, numero) ?: PhoneUtil.pretty(numero, oculto)
        val tela = PendingIntent.getActivity(
            ctx, 11, telaIntent(ctx, numero, false),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val origem = PhoneUtil.origem(numero)?.removePrefix("Origem provável: ")
        val b = NotificationCompat.Builder(ctx, CANAL)
            .setSmallIcon(R.drawable.ic_stat_shield)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setOngoing(true)
            .setContentIntent(tela)
            .setStyle(
                NotificationCompat.CallStyle.forIncomingCall(
                    Person.Builder().setName("$nome (simulação)").setImportant(true).build(),
                    acao(ctx, A_RECUSAR, numero), acao(ctx, A_ATENDER, numero)
                )
            )
        if (!origem.isNullOrBlank()) b.setSubText(origem)
        if (telaCheia) b.setFullScreenIntent(tela, true)
        nm.notify(ID, b.build())
    }

    fun limpar(ctx: Context) {
        ctx.getSystemService(NotificationManager::class.java).cancel(ID)
    }
}

class SimulacaoReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val numero = intent.getStringExtra(Simulacao.EXTRA_NUMERO) ?: ""
        Simulacao.limpar(context)
        if (intent.action == Simulacao.A_ATENDER) {
            context.startActivity(
                Intent(context, SimulacaoActivity::class.java)
                    .putExtra(Simulacao.EXTRA_NUMERO, numero)
                    .putExtra(Simulacao.EXTRA_ATENDIDA, true)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            )
        }
    }
}

class SimulacaoActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val numero = intent.getStringExtra(Simulacao.EXTRA_NUMERO) ?: ""
        val atendida = intent.getBooleanExtra(Simulacao.EXTRA_ATENDIDA, false)
        Simulacao.limpar(this)
        setContent {
            val st by Store.settings.collectAsState()
            EscudoTheme(st) {
                SimulacaoScreen(numero, atendida, aoFechar = { finish() })
            }
        }
    }
}
