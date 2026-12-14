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

        // Chamada RECEBIDA: aparece só a notificação do Android (banner / tela de bloqueio), com Atender e
        // Recusar. A tela cheia abre ao tocar na notificação ou ao desbloquear o celular com a chamada ainda
        // viva (ver [aoDesbloquear]). Chamadas feitas por nós abrem a tela cheia direto.
        if (call.state == Call.STATE_RINGING) {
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
