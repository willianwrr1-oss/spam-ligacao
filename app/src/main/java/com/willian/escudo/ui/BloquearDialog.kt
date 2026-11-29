package com.willian.escudo.ui

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.willian.escudo.data.Action
import com.willian.escudo.data.Rule
import com.willian.escudo.data.RuleType
import com.willian.escudo.data.Store
import com.willian.escudo.data.newId
import com.willian.escudo.engine.PhoneUtil

/**
 * Escolha de como bloquear: só este número, todos que começam igual (DDD + primeiros dígitos),
 * o DDD inteiro, linhas parecidas (empresa com vários números) ou internacionais.
 * Cria uma regra no filtro do Escudo.
 */
@Composable
fun BloquearDialog(numero: String, aoFechar: () -> Unit) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val p = remember(numero) { PhoneUtil.parse(numero) }
    val nac = p.national
    val temDdd = p.ddd.isNotEmpty()
    val bonito = remember(numero) { PhoneUtil.pretty(numero, false) }
    val uf = if (temDdd) PhoneUtil.ufDoDdd(p.ddd) else null

    val base = if (temDdd) 2 else 0
    val maxK = (nac.length - base - 1).coerceAtLeast(0)
    val podePrefixo = !p.international && maxK >= 2
    val podeParecidos = !p.international && nac.length >= 8
    val digitosParecidos = (nac.length - 3).coerceAtLeast(5)

    var opcao by remember { mutableStateOf(0) }
    var k by remember { mutableStateOf(if (maxK >= 5) 5 else maxK.coerceAtLeast(1)) }
    var acao by remember { mutableStateOf(Action.BLOCK) }

    fun prefixoBonito(n: Int): String {
        val v = nac.take(n)
        return if (temDdd && n > 2) "(${v.take(2)}) ${v.substring(2)}…" else "$v…"
    }

    fun criar() {
        val verbo = if (acao == Action.BLOCK) "Bloqueio" else "Silenciar"
        val regra: Rule = when (opcao) {
            1 -> Rule(
                newId(), RuleType.PREFIX, "$verbo: começa com ${prefixoBonito(base + k)}",
                nac.take(base + k), action = acao
            )
            2 -> Rule(
                newId(), RuleType.DDD, "$verbo: DDD ${p.ddd}" + (uf?.let { " ($it)" } ?: ""),
                p.ddd, action = acao
            )
            3 -> Rule(
                newId(), RuleType.SIMILAR, "$verbo: linhas parecidas com ${prefixoBonito(digitosParecidos)}",
                "", digits = digitosParecidos, count = 3, minutes = 60, action = acao
            )
            4 -> Rule(
                newId(), RuleType.INTERNATIONAL, "$verbo: números internacionais",
                "", action = acao
            )
            else -> Rule(
                newId(), RuleType.EXACT, "$verbo: $bonito",
                if (p.international) "+" + p.rawDigits else nac, action = acao
            )
        }
        val jaTem = Store.rules.value.any {
            it.type == regra.type && it.value == regra.value && it.digits == regra.digits && it.action == regra.action
        }
        if (jaTem) {
            Toast.makeText(ctx, "Essa regra já existe", Toast.LENGTH_SHORT).show()
        } else {
            Store.upsertRule(regra)
            val aviso = if (!Store.settings.value.masterOn) {
                "Regra criada, mas o filtro está desligado em Ajustes"
            } else {
                "Regra criada"
            }
            Toast.makeText(ctx, aviso, Toast.LENGTH_LONG).show()
        }
        aoFechar()
    }

    AlertDialog(
        onDismissRequest = aoFechar,
        title = { Text("Bloquear $bonito") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OpcaoRadio(
                    opcao == 0, "Somente este número",
                    bonito
                ) { opcao = 0 }

                if (podePrefixo) {
                    OpcaoRadio(
                        opcao == 1, "Números que começam igual",
                        "Começa com ${prefixoBonito(base + k)}"
                    ) { opcao = 1 }
                    if (opcao == 1) {
                        Text(
                            if (temDdd) "Quantos dígitos depois do DDD:" else "Quantos dígitos do início:",
                            style = MaterialTheme.typography.labelMedium,
                            color = cs.onSurfaceVariant,
                            modifier = Modifier.padding(start = 48.dp, top = 2.dp)
                        )
                        Row(
                            Modifier
                                .horizontalScroll(rememberScrollState())
                                .padding(start = 48.dp, bottom = 6.dp, top = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (v in 1..maxK) {
                                Chip(v.toString(), k == v, { k = v })
                            }
                        }
                    }
                }

                if (temDdd) {
                    OpcaoRadio(
                        opcao == 2, "Todo o DDD ${p.ddd}" + (uf?.let { " ($it)" } ?: ""),
                        "Qualquer número desse DDD. Use com cuidado: pega gente conhecida também."
                    ) { opcao = 2 }
                }

                if (podeParecidos) {
                    OpcaoRadio(
                        opcao == 3, "Linhas parecidas (empresa com vários números)",
                        "Quando 3 números começando com ${prefixoBonito(digitosParecidos)} ligarem em 1 hora."
                    ) { opcao = 3 }
                }

                if (p.international) {
                    OpcaoRadio(
                        opcao == 4, "Todas as ligações internacionais",
                        "Qualquer número de fora do Brasil"
                    ) { opcao = 4 }
                }

                Spacer(Modifier.height(10.dp))
                Text("O que fazer", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Row(
                    Modifier.padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Chip("Bloquear", acao == Action.BLOCK, { acao = Action.BLOCK })
                    Chip("Silenciar", acao == Action.SILENCE, { acao = Action.SILENCE })
                }
                Text(
                    if (acao == Action.BLOCK) "A ligação é recusada e não toca."
                    else "A ligação chega, mas sem tocar nem vibrar.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Text(
                    "Contatos da agenda continuam liberados enquanto essa opção estiver ligada em Ajustes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        },
        confirmButton = { TextButton(onClick = { criar() }) { Text("Criar regra") } },
        dismissButton = { TextButton(onClick = aoFechar) { Text("Cancelar") } }
    )
}

@Composable
private fun OpcaoRadio(selecionada: Boolean, titulo: String, descricao: String, aoClicar: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = aoClicar)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selecionada, onClick = aoClicar)
        Spacer(Modifier.width(4.dp))
        Column(Modifier.weight(1f)) {
            Text(titulo, fontWeight = FontWeight.Medium)
            Text(
                descricao,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
