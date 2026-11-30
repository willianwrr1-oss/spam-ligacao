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
        if (nome == A_ATENDER) PendingIntent.getActivity(
            ctx, 12, telaIntent(ctx, numero, true),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        ) else PendingIntent.getBroadcast(
            ctx, nome.hashCode(),
            Intent(ctx, SimulacaoReceiver::class.java).setAction(nome).putExtra(EXTRA_NUMERO, numero),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

    /** [telaCheia] true = notificação com intenção de tela cheia (como a real) e abre a tela direto. */
    fun iniciar(ctx: Context, numero: String, telaCheia: Boolean, atrasoSeg: Int) {
        val app = ctx.applicationContext
        // Mantém o processador acordado durante a espera; sem isso, com a tela bloqueada, o atraso estica.
        val trava: android.os.PowerManager.WakeLock? = if (atrasoSeg > 0) {
            try {
                val pm = app.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
                pm.newWakeLock(android.os.PowerManager.PARTIAL_WAKE_LOCK, "escudo:simulacao")
                    .also { it.acquire((atrasoSeg + 5) * 1000L) }
            } catch (e: Exception) {
                null
            }
        } else null
        Handler(Looper.getMainLooper()).postDelayed({
            try {
                notificar(app, numero, telaCheia)
                vibrar(app)
                if (telaCheia) app.startActivity(telaIntent(app, numero, false))
            } catch (e: Exception) {
                android.widget.Toast.makeText(app, "Não consegui mostrar a simulação: " + (e.message ?: "erro"), android.widget.Toast.LENGTH_LONG).show()
            } finally {
                try { if (trava?.isHeld == true) trava.release() } catch (e: Exception) { }
            }
        }, atrasoSeg * 1000L)
    }

    @Suppress("DEPRECATION")
    private fun vibrador(ctx: Context): android.os.Vibrator? {
        if (android.os.Build.VERSION.SDK_INT >= 31) {
            val vm = ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? android.os.VibratorManager
            return vm?.defaultVibrator
        }
        return ctx.getSystemService(Context.VIBRATOR_SERVICE) as? android.os.Vibrator
    }

    /** Vibra no ritmo de toque de chamada, repetindo até parar (ou 30 s). */
    fun vibrar(ctx: Context) {
        try {
            val v = vibrador(ctx) ?: return
            v.vibrate(android.os.VibrationEffect.createWaveform(longArrayOf(0, 900, 700), 0))
            Handler(Looper.getMainLooper()).postDelayed({ parar(ctx) }, 30_000L)
        } catch (e: Exception) {
        }
    }

    fun parar(ctx: Context) {
        try {
            vibrador(ctx.applicationContext)?.cancel()
        } catch (e: Exception) {
        }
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

        if (telaCheia) {
            // O estilo de chamada do Android exige tela cheia (ou serviço de chamada) para ser aceito.
            b.setStyle(
                NotificationCompat.CallStyle.forIncomingCall(
                    Person.Builder().setName("$nome (simulação)").setImportant(true).build(),
                    acao(ctx, A_RECUSAR, numero), acao(ctx, A_ATENDER, numero)
                )
            )
        } else {
            b.setContentTitle("$nome (simulação)")
                .setContentText("Chamada recebida" + (if (!origem.isNullOrBlank()) " · $origem" else ""))
                .addAction(0, "Recusar", acao(ctx, A_RECUSAR, numero))
                .addAction(0, "Atender", acao(ctx, A_ATENDER, numero))
        }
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
        Simulacao.parar(context)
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
        if (atendida) Simulacao.parar(this)
        setContent {
            val st by Store.settings.collectAsState()
            EscudoTheme(st) {
                SimulacaoScreen(numero, atendida, aoFechar = { Simulacao.parar(this); finish() }, aoAtender = { Simulacao.parar(this) })
            }
        }
    }

    override fun onDestroy() {
        Simulacao.parar(this)
        super.onDestroy()
    }
}
