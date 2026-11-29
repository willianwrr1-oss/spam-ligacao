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
        val completo: String,
        /** 1, 2… (posição do chip no aparelho); 0 se desconhecido */
        val slot: Int = 0,
        /** Número do chip já formatado; vazio se nem o Android nem o usuário informaram */
        val numero: String = "",
        /** Identificadores que o registro de chamadas pode usar para este chip */
        val ids: Set<String> = emptySet()
    ) {
        val nome: String get() = if (slot > 0) "Chip $slot" else curto
        /** Texto do botão no teclado: "Chip 1 · (19) 99999-9999" ou, sem número, o nome completo. */
        val teclado: String get() = if (numero.isNotBlank()) "$nome · $numero" else curto
    }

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
            val manuais = numerosManuais()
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
                var numero: String? = try {
                    info?.number
                } catch (e: Exception) {
                    null
                }
                if (numero.isNullOrBlank() && info != null && Build.VERSION.SDK_INT >= 33) {
                    numero = try {
                        ctx.getSystemService(SubscriptionManager::class.java).getPhoneNumber(info.subscriptionId)
                    } catch (e: Exception) {
                        null
                    }
                }
                if (numero.isNullOrBlank() && info != null) {
                    numero = try {
                        tel.createForSubscriptionId(info.subscriptionId).line1Number
                    } catch (e: Exception) {
                        null
                    }
                }
                if (numero.isNullOrBlank()) numero = manuais[chave(h)]
                val bonito = if (!numero.isNullOrBlank()) PhoneUtil.pretty(numero, false) else ""
                val completo = if (bonito.isNotBlank()) "$curto · $bonito" else curto
                val ids = HashSet<String>()
                ids.add(h.id)
                if (info != null) {
                    ids.add(info.subscriptionId.toString())
                    try {
                        info.iccId?.let { ids.add(it) }
                    } catch (e: Exception) {
                    }
                }
                Chip(h, chave(h), curto, completo, if (info != null) info.simSlotIndex + 1 else 0, bonito, ids)
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun numerosManuais(): Map<String, String> = try {
        val o = org.json.JSONObject(Store.settings.value.numerosChips.ifBlank { "{}" })
        o.keys().asSequence().associateWith { o.optString(it, "") }
    } catch (e: Exception) {
        emptyMap()
    }

    /** Guarda o número que o usuário digitou para um chip (vazio apaga). */
    fun salvarNumero(chave: String, numero: String) {
        val o = try {
            org.json.JSONObject(Store.settings.value.numerosChips.ifBlank { "{}" })
        } catch (e: Exception) {
            org.json.JSONObject()
        }
        if (numero.isBlank()) o.remove(chave) else o.put(chave, numero.trim())
        Store.updateSettings { it.copy(numerosChips = o.toString()) }
    }

    /** Chip a que o registro de chamadas se refere (componente + id da conta), se for reconhecido. */
    fun chipDe(chips: List<Chip>, componente: String?, id: String?): Chip? {
        if (id.isNullOrBlank() || chips.size < 2) return null
        chips.firstOrNull { !componente.isNullOrBlank() && it.chave == "$componente|$id" }?.let { return it }
        return chips.firstOrNull { id in it.ids }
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
