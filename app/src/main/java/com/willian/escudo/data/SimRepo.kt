package com.willian.escudo.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.telecom.PhoneAccount
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import com.willian.escudo.engine.PhoneUtil

/** Lista os chips (contas de telefone) do aparelho e resolve a escolha feita no teclado. */
object SimRepo {

    data class Chip(
        val handle: PhoneAccountHandle,
        val chave: String,
        /** Ex.: "Chip 2 · Claro" */
        val curto: String,
        /** Ex.: "Chip 2 · Claro · (11) 99999-9999" (número só quando o Android informa) */
        val completo: String
    )

    fun chave(h: PhoneAccountHandle): String = h.componentName.flattenToString() + "|" + h.id

    @Suppress("DEPRECATION", "MissingPermission")
    fun listar(ctx: Context): List<Chip> {
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_PHONE_STATE)
            != PackageManager.PERMISSION_GRANTED
        ) return emptyList()
        return try {
            val tm = ctx.getSystemService(TelecomManager::class.java)
            val tel = ctx.getSystemService(TelephonyManager::class.java)
            val subs = try {
                ctx.getSystemService(SubscriptionManager::class.java).activeSubscriptionInfoList
                    ?: emptyList()
            } catch (e: Exception) {
                emptyList()
            }
            tm.callCapablePhoneAccounts.mapNotNull { h ->
                val conta = tm.getPhoneAccount(h)
                if (conta != null && !conta.hasCapabilities(PhoneAccount.CAPABILITY_SIM_SUBSCRIPTION)) {
                    return@mapNotNull null
                }
                val subId = if (Build.VERSION.SDK_INT >= 30) tel.getSubscriptionId(h) else -1
                val info = subs.firstOrNull { it.subscriptionId == subId }
                val curto = if (info != null) {
                    "Chip ${info.simSlotIndex + 1} · ${info.displayName}"
                } else {
                    conta?.label?.toString() ?: "Chip"
                }
                val numero = try {
                    info?.number
                } catch (e: Exception) {
                    null
                }
                val completo = if (!numero.isNullOrBlank()) {
                    curto + " · " + PhoneUtil.pretty(numero, false)
                } else {
                    curto
                }
                Chip(h, chave(h), curto, completo)
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    /** Chip escolhido no teclado; null = deixar o Android decidir. */
    fun escolhido(ctx: Context): PhoneAccountHandle? {
        val k = Store.settings.value.simEscolhido
        if (k.isBlank()) return null
        return listar(ctx).firstOrNull { it.chave == k }?.handle
    }

    /** Descrição do chip de uma chamada, só quando o aparelho tem mais de um chip. */
    fun rotuloDe(ctx: Context, h: PhoneAccountHandle?): String? {
        if (h == null) return null
        val todos = listar(ctx)
        if (todos.size < 2) return null
        return todos.firstOrNull { it.chave == chave(h) }?.completo
    }
}
