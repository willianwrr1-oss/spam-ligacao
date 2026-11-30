package com.willian.escudo.call

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.telecom.Call
import android.telecom.DisconnectCause
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.app.NotificationCompat
import com.willian.escudo.R
import com.willian.escudo.data.Decisao
import com.willian.escudo.data.Ia
import com.willian.escudo.data.Store
import com.willian.escudo.data.Veredito
import com.willian.escudo.data.newId
import com.willian.escudo.engine.PhoneUtil
import com.willian.escudo.ui.AvisoSuspeitoScreen
import com.willian.escudo.ui.EscudoTheme

/** Avisa (janela + notificação) ou age sozinho, conforme os ajustes de cada IA. */
object Suspeita {
    private const val CANAL = "suspeitas"
    private const val ID = 4244
    private const val ID_AUTO = 4245

    const val EX_NUMERO = "numero"
    const val EX_NAC = "nac"
    const val EX_PREF = "pref"
    const val EX_NOTA = "nota"
    const val EX_MOTIVOS = "motivos"
    const val EX_X = "x"
    const val EX_ACAO = "acao"
    const val EX_REGRA = "regra"
    const val A_DESFAZER = "com.willian.escudo.IA_DESFAZER"
    const val A_DECIDIR = "com.willian.escudo.IA_DECIDIR"

    /** Chamado quando uma chamada recebida termina. */
    fun fimDaChamada(ctx: Context, c: Call, inicioToque: Long) {
        val app = ctx.applicationContext
        val d = c.details ?: run { CallManager.avaliando.value = false; return }
        val agora = System.currentTimeMillis()
        val conectou = d.connectTimeMillis
        val atendida = conectou > 0
        val causa = d.disconnectCause?.code
        val remoto = causa == DisconnectCause.REMOTE || causa == DisconnectCause.MISSED
        val fim = Ia.Fim(
            numero = CallManager.numero(c) ?: "",
            atendida = atendida,
            duracaoMs = if (atendida) agora - conectou else 0L,
            toqueMs = (if (atendida) conectou else agora) - inicioToque,
            causaRemota = remoto
        )
        Thread {
            try {
                Ia.avaliar(app, fim)?.let { mostrar(app, it) }
            } catch (e: Exception) {
            } finally {
                CallManager.avaliando.value = false
            }
        }.start()
    }

    private fun canal(nm: NotificationManager) {
        nm.createNotificationChannel(
            NotificationChannel(CANAL, "Ligações suspeitas", NotificationManager.IMPORTANCE_HIGH).apply {
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
        )
    }

    fun extras(v: Veredito): Bundle = Bundle().apply {
        putString(EX_NUMERO, v.numero)
        putString(EX_NAC, v.nacional)
        putString(EX_PREF, v.prefixo)
        putInt(EX_NOTA, v.nota)
        putString(EX_MOTIVOS, v.motivos.joinToString("\n"))
        putString(EX_X, v.x.joinToString(","))
    }

    fun mostrar(ctx: Context, v: Veredito) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        canal(nm)
        val bonito = PhoneUtil.pretty(v.numero, false)

        if (v.automatico != null) {
            val id = Decisao.aplicar(ctx, v.automatico, v.nacional, v.prefixo, v.x)
            val alvo = if (v.automatico == Decisao.PREF) "todos que começam com ${v.prefixo}" else bonito
            val b = NotificationCompat.Builder(ctx, CANAL)
                .setSmallIcon(R.drawable.ic_stat_shield)
                .setContentTitle("Bloqueei automaticamente")
                .setContentText("$alvo (nota ${v.nota})")
                .setStyle(NotificationCompat.BigTextStyle().bigText("$alvo\nNota ${v.nota}/100\n" + v.motivos.joinToString("\n")))
                .setAutoCancel(true)
            if (id != null) {
                val i = Intent(ctx, SuspeitaReceiver::class.java).setAction(A_DESFAZER)
                    .putExtras(extras(v)).putExtra(EX_REGRA, id)
                b.addAction(
                    0, "Desfazer",
                    PendingIntent.getBroadcast(ctx, 91, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
                )
            }
            nm.notify(ID_AUTO, b.build())
            return
        }

        // Pergunta: notificação com botões + janela
        fun acao(nome: String, cod: Int): PendingIntent {
            val i = Intent(ctx, SuspeitaReceiver::class.java).setAction(A_DECIDIR)
                .putExtras(extras(v)).putExtra(EX_ACAO, nome)
            return PendingIntent.getBroadcast(ctx, cod, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        }
        val janela = Intent(ctx, SuspeitaActivity::class.java).putExtras(extras(v))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val toque = PendingIntent.getActivity(ctx, 92, janela, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val b = NotificationCompat.Builder(ctx, CANAL)
            .setSmallIcon(R.drawable.ic_stat_shield)
            .setContentTitle("Ligação suspeita: $bonito")
            .setContentText("Nota ${v.nota}/100. Bloquear?")
            .setStyle(NotificationCompat.BigTextStyle().bigText("Nota ${v.nota}/100\n" + v.motivos.joinToString("\n")))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(toque)
            .setAutoCancel(true)
            .addAction(0, "Bloquear número", acao(Decisao.NUM, 93))
            .addAction(0, "Bloquear grupo", acao(Decisao.PREF, 94))
            .addAction(0, "Ignorar", acao(Decisao.IGNORAR, 95))
        // Se a tela de chamada ainda está aberta, a pergunta aparece nela; senão, em janelinha.
        val naChamada = CallManager.telaAberta
        if (naChamada) CallManager.pendente.value = v
        nm.notify(ID, b.build())
        if (!naChamada) {
            try {
                ctx.startActivity(janela)
            } catch (e: Exception) {
            }
        }
    }

    fun limpar(ctx: Context) {
        ctx.getSystemService(NotificationManager::class.java).apply { cancel(ID) }
    }

    fun doBundle(e: Bundle?): Triple<String, String, DoubleArray> {
        val nac = e?.getString(EX_NAC) ?: ""
        val pref = e?.getString(EX_PREF) ?: ""
        val x = (e?.getString(EX_X) ?: "").split(",").mapNotNull { it.toDoubleOrNull() }.toDoubleArray()
        return Triple(nac, pref, x)
    }
}

class SuspeitaReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val (nac, pref, x) = Suspeita.doBundle(intent.extras)
        when (intent.action) {
            Suspeita.A_DECIDIR -> {
                Decisao.aplicar(context, intent.getStringExtra(Suspeita.EX_ACAO) ?: Decisao.IGNORAR, nac, pref, x)
                Suspeita.limpar(context)
            }
            Suspeita.A_DESFAZER -> {
                intent.getStringExtra(Suspeita.EX_REGRA)?.let { Store.deleteRule(it) }
                Ia.aprender(context, x, pref, 0)
                context.getSystemService(NotificationManager::class.java).cancel(4245)
            }
        }
    }
}

/** Janelinha por cima de tudo perguntando se quer bloquear. */
class SuspeitaActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        val e = intent.extras
        val numero = e?.getString(Suspeita.EX_NUMERO) ?: ""
        val nota = e?.getInt(Suspeita.EX_NOTA) ?: 0
        val motivos = (e?.getString(Suspeita.EX_MOTIVOS) ?: "").split("\n").filter { it.isNotBlank() }
        val (nac, pref, x) = Suspeita.doBundle(e)
        setContent {
            val st by Store.settings.collectAsState()
            EscudoTheme(st) {
                AvisoSuspeitoScreen(
                    numero = numero, nota = nota, motivos = motivos, temGrupo = pref.length >= 7,
                    pref = pref,
                    aoDecidir = { acao ->
                        Decisao.aplicar(this, acao, nac, pref, x)
                        Suspeita.limpar(this)
                        finish()
                    }
                )
            }
        }
    }
}
