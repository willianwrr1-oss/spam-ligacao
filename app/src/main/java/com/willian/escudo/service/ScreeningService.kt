package com.willian.escudo.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import android.telecom.Call
import android.telecom.CallScreeningService
import android.telecom.Connection
import android.telecom.TelecomManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.willian.escudo.MainActivity
import com.willian.escudo.R
import com.willian.escudo.data.Action
import com.willian.escudo.data.AppSettings
import com.willian.escudo.data.LogEntry
import com.willian.escudo.data.Store
import com.willian.escudo.engine.CallInfo
import com.willian.escudo.engine.Decision
import com.willian.escudo.engine.PhoneUtil
import com.willian.escudo.engine.RuleEngine

class ScreeningService : CallScreeningService() {

    override fun onScreenCall(details: Call.Details) {
        var response = CallResponse.Builder().build()
        var registro: LogEntry? = null
        var decisao: Decision? = null
        var aviso: String? = null
        var config: AppSettings? = null

        try {
            Store.init(applicationContext)
            if (details.callDirection == Call.Details.DIRECTION_INCOMING) {
                val s = Store.settings.value
                config = s
                val raw = details.handle?.schemeSpecificPart
                val hidden = raw.isNullOrBlank() ||
                    details.handlePresentation != TelecomManager.PRESENTATION_ALLOWED
                val falhou = Build.VERSION.SDK_INT >= 30 &&
                    details.callerNumberVerificationStatus == Connection.VERIFICATION_STATUS_FAILED
                val agenda = !hidden && estaNaAgenda(raw)
                val agora = System.currentTimeMillis()

                val agendaLegivel = androidx.core.content.ContextCompat.checkSelfPermission(
                    applicationContext, android.Manifest.permission.READ_CONTACTS
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                val regrasAtivas = Store.rules.value.filter { it.enabled }
                val saida = if (!hidden && raw != null &&
                    regrasAtivas.any { it.type == com.willian.escudo.data.RuleType.CALLED_BEFORE }
                ) com.willian.escudo.data.CallLogRepo.ultimaSaida(applicationContext, raw) else 0L
                var chip = 0
                if (regrasAtivas.any { it.type == com.willian.escudo.data.RuleType.SIM }) {
                    val h = details.accountHandle
                    if (h != null) {
                        chip = com.willian.escudo.data.SimRepo.listar(applicationContext)
                            .firstOrNull { it.chave == com.willian.escudo.data.SimRepo.chave(h) }?.slot ?: 0
                    }
                }
                val info = CallInfo(raw, hidden, falhou, agenda, agora, agendaLegivel, saida, chip)
                var d = RuleEngine.decide(info, Store.rules.value, Store.log.value, s)
                // Modo Rigoroso: sem regra aplicada e fora da agenda, silencia se a nota da IA for alta.
                if (s.nivelRigor == 1 && d.action == Action.ALLOW && d.rule == null && !hidden && !agenda && raw != null) {
                    try {
                        val pv = com.willian.escudo.data.Ia.previa(applicationContext, raw)
                        if (pv != null && pv.nota >= com.willian.escudo.data.IaConfig.limiteAuto(applicationContext)) {
                            d = Decision(Action.SILENCE, null, "Modo Rigoroso: nota ${pv.nota} da IA")
                        }
                    } catch (e: Exception) {
                    }
                }
                decisao = d
                response = montarResposta(d.action, s)
                registro = LogEntry(
                    time = agora,
                    number = raw ?: "",
                    national = PhoneUtil.parse(raw).national,
                    hidden = hidden,
                    outcome = d.action,
                    reason = d.reason
                )
                aviso = PhoneUtil.pretty(raw, hidden)
            }
        } catch (e: Exception) {
            // Em qualquer falha a chamada segue normal: nunca derrubar ligação por erro do app.
            response = CallResponse.Builder().build()
        }

        respondToCall(details, response)

        try {
            val d2 = decisao
            val av = aviso
            val reg = registro
            if (reg != null) Store.addLog(reg)
            if (d2 != null) {
                val regra = d2.rule
                if (regra != null) Store.addHit(regra.id)
                if (d2.action == Action.BLOCK && config?.notifyBlocked == true && av != null) {
                    notificarBloqueio(av, d2.reason)
                }
            }
        } catch (e: Exception) {
            // registro é secundário
        }
    }

    private fun montarResposta(a: Action, s: AppSettings): CallResponse = when (a) {
        Action.BLOCK -> CallResponse.Builder()
            .setDisallowCall(true)
            .setRejectCall(true)
            .setSkipCallLog(s.hideBlockedFromLog)
            .setSkipNotification(true)
            .build()
        Action.SILENCE -> CallResponse.Builder()
            .setSilenceCall(true)
            .build()
        Action.ALLOW -> CallResponse.Builder().build()
    }

    private fun estaNaAgenda(raw: String?): Boolean {
        if (raw.isNullOrBlank()) return false
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS)
            != PackageManager.PERMISSION_GRANTED
        ) return false
        return try {
            val uri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(raw)
            )
            contentResolver.query(uri, arrayOf(ContactsContract.PhoneLookup._ID), null, null, null)
                ?.use { it.count > 0 } ?: false
        } catch (e: Exception) {
            false
        }
    }

    private fun notificarBloqueio(numero: String, motivo: String) {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CANAL, "Chamadas bloqueadas", NotificationManager.IMPORTANCE_LOW)
        )
        if (!NotificationManagerCompat.from(this).areNotificationsEnabled()) return
        val toque = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(this, CANAL)
            .setSmallIcon(R.drawable.ic_stat_shield)
            .setContentTitle("Chamada bloqueada")
            .setContentText("$numero · $motivo")
            .setContentIntent(toque)
            .setAutoCancel(true)
            .build()
        nm.notify((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), n)
    }

    private companion object {
        const val CANAL = "bloqueios"
    }
}
