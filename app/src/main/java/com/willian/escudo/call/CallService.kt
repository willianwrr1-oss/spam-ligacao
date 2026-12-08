package com.willian.escudo.call

import android.content.Intent
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService

/** Serviço que o Android aciona para o app que é o telefone padrão (ROLE_DIALER). */
class CallService : InCallService() {

    override fun onCreate() {
        super.onCreate()
        CallManager.service = this
    }

    override fun onDestroy() {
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

        // Chamada RECEBIDA com o celular em uso (desbloqueado, tela ligada): não toma a tela (o usuário pode
        // estar em outra ligação, como no WhatsApp); aparece o banner da notificação com Atender/Recusar e
        // tocar nele abre a tela cheia. Com a tela bloqueada/apagada, e em chamadas feitas por nós, abre direto.
        val km = getSystemService(android.app.KeyguardManager::class.java)
        val pm = getSystemService(android.os.PowerManager::class.java)
        val emUso = !(km?.isKeyguardLocked ?: false) && (pm?.isInteractive ?: true)
        val recebida = call.state == Call.STATE_RINGING
        if (recebida && emUso) return
        try {
            startActivity(
                Intent(this, InCallActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            )
        } catch (e: Exception) {
        }
    }

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        CallManager.fim(this, call)
        CallManager.remover(call)
    }

    @Deprecated("Deprecated in Java")
    override fun onCallAudioStateChanged(audioState: CallAudioState) {
        super.onCallAudioStateChanged(audioState)
        CallManager.audio.value = audioState
    }
}
