package com.willian.escudo.ui

import android.os.Build
import android.provider.CallLog
import android.telecom.Call
import android.telecom.Connection
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.willian.escudo.data.Action
import com.willian.escudo.data.CallLogRepo
import com.willian.escudo.data.ContactsRepo
import com.willian.escudo.data.Store
import com.willian.escudo.engine.PhoneUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Tudo o que dá para saber, só com dados do próprio aparelho, sobre quem está ligando. */
data class Analise(val linhas: List<Pair<String, String>>, val alertas: List<String>)

private fun quando(t: Long): String = SimpleDateFormat("dd/MM HH:mm", Locale("pt", "BR")).format(Date(t))

private fun montarAnalise(ctx: android.content.Context, c: Call?, numero: String?, oculto: Boolean): Analise {
    val linhas = ArrayList<Pair<String, String>>()
    val alertas = ArrayList<String>()
    val agora = System.currentTimeMillis()

    if (oculto) {
        linhas.add("Número" to "Oculto (sem identificação)")
        alertas.add("Ligação sem número identificado")
    }
    val p = PhoneUtil.parse(numero)
    val nac = p.national

    if (!oculto) {
        val tipo = when {
            p.international -> "Internacional"
            p.lineType == "MOVEL" -> "Celular"
            p.lineType == "FIXO" -> "Fixo"
            else -> "Número de serviço ou formato incomum"
        }
        linhas.add("Tipo de linha" to tipo)
        if (p.international) alertas.add("Número de fora do Brasil")
    }

    // Operadora do chamador (identificação, quando a rede envia) e verificação
    try {
        val nomeOp = c?.details?.callerDisplayName
        if (!nomeOp.isNullOrBlank()) linhas.add("Nome informado pela rede" to nomeOp)
    } catch (e: Exception) {
    }
    if (Build.VERSION.SDK_INT >= 30) {
        try {
            when (c?.details?.callerNumberVerificationStatus) {
                Connection.VERIFICATION_STATUS_PASSED -> linhas.add("Verificação da operadora" to "Número verificado")
                Connection.VERIFICATION_STATUS_FAILED -> {
                    linhas.add("Verificação da operadora" to "FALHOU (pode ser número falsificado)")
                    alertas.add("A operadora indicou número possivelmente falsificado")
                }
                else -> linhas.add("Verificação da operadora" to "Não informada")
            }
        } catch (e: Exception) {
        }
    }

    // Agenda
    val contato = if (oculto) null else ContactsRepo.nomePara(ctx, numero ?: "")
    linhas.add("Agenda" to (contato ?: "Não está nos seus contatos"))

    if (!oculto && nac.isNotEmpty()) {
        // Histórico do aparelho
        val todas = CallLogRepo.recentes(ctx, 1500)
        val minhas = todas.filter { PhoneUtil.parse(it.numero).national == nac }
        if (minhas.isEmpty()) {
            linhas.add("Histórico" to "Primeira ligação deste número")
        } else {
            val atendidas = minhas.count { it.tipo == CallLog.Calls.INCOMING_TYPE && it.duracao > 0 }
            val perdidas = minhas.count { it.tipo == CallLog.Calls.MISSED_TYPE }
            val feitas = minhas.count { it.tipo == CallLog.Calls.OUTGOING_TYPE }
            linhas.add(
                "Histórico" to "${minhas.size} chamadas · $atendidas atendidas · $perdidas perdidas" +
                    (if (feitas > 0) " · $feitas feitas por você" else "")
            )
            linhas.add("Última vez" to quando(minhas.first().data))
            if (contato == null && perdidas >= 3 && atendidas == 0) {
                alertas.add("Ligou $perdidas vezes e você nunca atendeu")
            }
        }

        // Números parecidos nas últimas 24 h
        val inicio = nac.take(8)
        val parecidos = todas.filter {
            agora - it.data < 24 * 3_600_000L
        }.map { PhoneUtil.parse(it.numero).national }
            .filter { it.length >= 8 && it.startsWith(inicio) && it != nac }.distinct()
        if (parecidos.isNotEmpty()) {
            linhas.add("Números parecidos" to "${parecidos.size} com o mesmo início ($inicio…) nas últimas 24 h")
            if (parecidos.size >= 2) alertas.add("Vários números do mesmo bloco ligaram hoje")
        }

        // Parecido com o do usuário
        val meu = PhoneUtil.parse(Store.settings.value.myNumber).national
        if (meu.length >= 8 && nac != meu && nac.take(8) == meu.take(8)) {
            alertas.add("Começa igual ao seu próprio número")
        }

        // Filtro do app
        val reg = Store.log.value.filter { it.national == nac }
        if (reg.isNotEmpty()) {
            val bloq = reg.count { it.outcome == Action.BLOCK }
            val sil = reg.count { it.outcome == Action.SILENCE }
            linhas.add(
                "No filtro" to "${reg.size} ocorrências (" + bloq + " bloqueadas, " + sil + " silenciadas)"
            )
            reg.firstOrNull { it.outcome != Action.ALLOW }?.let { alertas.add("Já foi pego pelo filtro: ${it.reason}") }
        }
    }
    return Analise(linhas, alertas)
}

@Composable
fun AnaliseChamada(c: Call?, numero: String?, oculto: Boolean) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val a by produceState<Analise?>(null, numero) {
        value = withContext(Dispatchers.IO) {
            try {
                montarAnalise(ctx, c, numero, oculto)
            } catch (e: Exception) {
                null
            }
        }
    }
    val analise = a ?: return
    AppCard(color = if (analise.alertas.isEmpty()) cs.surfaceContainer else cs.errorContainer) {
        Column(
            Modifier.heightIn(max = 230.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            val cor = if (analise.alertas.isEmpty()) cs.onSurface else cs.onErrorContainer
            Text(
                if (analise.alertas.isEmpty()) "Nenhum sinal de alerta" else "Sinais de alerta (${analise.alertas.size})",
                fontWeight = FontWeight.SemiBold,
                color = cor
            )
            analise.alertas.forEach {
                Text("⚠ $it", style = MaterialTheme.typography.bodySmall, color = cor)
            }
            if (analise.alertas.isNotEmpty()) Spacer(Modifier.height(4.dp))
            analise.linhas.forEach { (k, v) ->
                Row(Modifier.fillMaxWidth()) {
                    Text(k, Modifier.width(118.dp), style = MaterialTheme.typography.labelSmall, color = cor.copy(alpha = 0.75f))
                    Text(v, style = MaterialTheme.typography.bodySmall, color = cor)
                }
            }
        }
    }
}
