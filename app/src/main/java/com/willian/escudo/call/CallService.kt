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

        // Abre a tela de chamada direto (inclusive chamada recebida). A notificação com tela cheia
        // cobre o caso de o Android bloquear a abertura direta.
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
