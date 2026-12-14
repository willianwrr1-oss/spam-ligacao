package com.willian.escudo.call

import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import android.telecom.VideoProfile
import kotlinx.coroutines.flow.MutableStateFlow

/** Guarda as chamadas ativas entregues pelo [CallService] e expõe as ações para a tela de chamada. */
object CallManager {
    val calls = MutableStateFlow<List<Call>>(emptyList())

    /** Muda a cada alteração de estado/detalhes, para a interface recompor. */
    val version = MutableStateFlow(0)

    val audio = MutableStateFlow<CallAudioState?>(null)

    @Volatile
    var service: InCallService? = null

    /** Pergunta da IA à espera de resposta, mostrada dentro da tela de chamada. */
    val pendente = MutableStateFlow<com.willian.escudo.data.Veredito?>(null)

    /** Verdadeiro enquanto a IA analisa a chamada que acabou de terminar. */
    val avaliando = MutableStateFlow(false)

    /** Verdadeiro enquanto a tela de chamada está visível. */
    @Volatile
    var telaAberta = false

    /** Chamada recebida que ainda não teve a tela cheia aberta (só o banner foi mostrado). */
    @Volatile
    var aguardandoAbrir = false

    private val callback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) {
            mudou()
        }

        override fun onDetailsChanged(call: Call, details: Call.Details) {
            mudou()
        }
    }

    private fun mudou() {
        version.value = version.value + 1
        service?.let { CallNotifier.atualizar(it) }
    }

    private val inicioToque = HashMap<Call, Long>()

    /** Quando uma chamada recebida termina, passa para a análise de suspeita. */
    fun fim(ctx: android.content.Context, c: Call) {
        val ini = inicioToque.remove(c) ?: return
        avaliando.value = true
        try {
            Suspeita.fimDaChamada(ctx, c, ini)
        } catch (e: Exception) {
            avaliando.value = false
        }
    }

    fun adicionar(c: Call) {
        if (estado(c) == Call.STATE_RINGING) inicioToque[c] = System.currentTimeMillis()
        pendente.value = null
        c.registerCallback(callback)
        calls.value = calls.value + c
        mudou()
    }

    fun remover(c: Call) {
        c.unregisterCallback(callback)
        calls.value = calls.value - c
        mudou()
    }

    @Suppress("DEPRECATION")
    fun estado(c: Call): Int = c.state

    fun numero(c: Call): String? = c.details?.handle?.schemeSpecificPart

    private fun prioridade(s: Int): Int = when (s) {
        Call.STATE_RINGING -> 0
        Call.STATE_DIALING, Call.STATE_CONNECTING, Call.STATE_PULLING_CALL -> 1
        Call.STATE_ACTIVE -> 2
        Call.STATE_HOLDING -> 3
        else -> 4
    }

    fun principal(): Call? = calls.value.minByOrNull { prioridade(estado(it)) }

    fun atender(c: Call) = c.answer(VideoProfile.STATE_AUDIO_ONLY)

    fun recusar(c: Call) = c.reject(false, null)

    fun desligar(c: Call) = c.disconnect()

    fun alternarEspera(c: Call) {
        if (estado(c) == Call.STATE_HOLDING) c.unhold() else c.hold()
    }

    @Suppress("DEPRECATION")
    fun mudo(ligado: Boolean) {
        service?.setMuted(ligado)
    }

    @Suppress("DEPRECATION")
    fun vivaVoz(ligado: Boolean) {
        service?.setAudioRoute(
            if (ligado) CallAudioState.ROUTE_SPEAKER else CallAudioState.ROUTE_WIRED_OR_EARPIECE
        )
    }
}
