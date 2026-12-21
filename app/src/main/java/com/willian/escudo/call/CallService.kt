package com.willian.escudo.call

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService

/** Serviço que o Android aciona para o app que é o telefone padrão (ROLE_DIALER). */
class CallService : InCallService() {

    override fun onCreate() {
        super.onCreate()
        CallManager.service = this
        try {
            registerReceiver(aoDesbloquear, IntentFilter(Intent.ACTION_USER_PRESENT))
        } catch (e: Exception) {
        }
    }

    override fun onDestroy() {
        try {
            unregisterReceiver(aoDesbloquear)
        } catch (e: Exception) {
        }
        CallManager.service = null
        super.onDestroy()
    }

    @Suppress("DEPRECATION")
    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        try {
            CallManager.audio.value = callAudioState
        } catch (e: Exception) {
        }
        CallManager.adicionar(call)

        // Chamada RECEBIDA com o celular em uso (desbloqueado e tela ligada): só o banner da notificação,
        // com Atender e Recusar; a tela cheia abre ao tocar nele. Com o celular bloqueado ou a tela apagada,
        // e nas chamadas feitas por nós, abre a tela cheia direto (acende a tela por cima do bloqueio).
        val km = getSystemService(android.app.KeyguardManager::class.java)
        val pm = getSystemService(android.os.PowerManager::class.java)
        val emUso = !(km?.isKeyguardLocked ?: false) && (pm?.isInteractive ?: true)
        if (call.state == Call.STATE_RINGING && emUso) {
            CallManager.aguardandoAbrir = true
            return
        }
        abrirTela()
    }

    private fun abrirTela() {
        try {
            startActivity(
                Intent(this, InCallActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            )
        } catch (e: Exception) {
        }
    }

    /** Ao desbloquear com uma chamada recebida que ainda não abriu a tela cheia, abre agora. */
    private val aoDesbloquear = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (CallManager.aguardandoAbrir && !CallManager.telaAberta && CallManager.principal() != null) {
                abrirTela()
            }
        }
    }

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        CallManager.fim(this, call)
        CallManager.remover(call)
        if (CallManager.calls.value.isEmpty()) CallManager.aguardandoAbrir = false
    }

    @Deprecated("Deprecated in Java")
    override fun onCallAudioStateChanged(audioState: CallAudioState) {
        super.onCallAudioStateChanged(audioState)
        CallManager.audio.value = audioState
    }
}
