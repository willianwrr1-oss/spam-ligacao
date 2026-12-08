package com.willian.escudo.ui

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.willian.escudo.data.Action
import com.willian.escudo.data.LogEntry
import com.willian.escudo.data.Rule
import com.willian.escudo.data.RuleType
import com.willian.escudo.data.Store
import com.willian.escudo.data.newId
import com.willian.escudo.engine.PhoneUtil

@Composable
fun HistoryScreen() {
    val ctx = LocalContext.current
    val log by Store.log.collectAsState()
    var filtro by remember { mutableStateOf(0) }
    var alvo by remember { mutableStateOf<LogEntry?>(null) }
    var confirmarLimpar by remember { mutableStateOf(false) }

    val lista = when (filtro) {
        1 -> log.filter { it.outcome == Action.BLOCK }
        2 -> log.filter { it.outcome == Action.SILENCE }
        3 -> log.filter { it.outcome == Action.ALLOW }
        else -> log
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        item {
            ScreenHeader("Histórico", "${log.size} chamadas registradas") {
                if (log.isNotEmpty()) {
                    IconButton(onClick = { confirmarLimpar = true }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Limpar histórico")
                    }
                }
            }
        }
        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Chip("Todas", filtro == 0, { filtro = 0 })
                Chip("Bloqueadas", filtro == 1, { filtro = 1 }, color = Action.BLOCK.cor(MaterialTheme.colorScheme))
                Chip("Silenciadas", filtro == 2, { filtro = 2 }, color = Action.SILENCE.cor(MaterialTheme.colorScheme))
                Chip("Liberadas", filtro == 3, { filtro = 3 }, color = Action.ALLOW.cor(MaterialTheme.colorScheme))
            }
        }
        if (lista.isEmpty()) {
            item {
                Text(
                    "Nada por aqui ainda.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            }
        }
        items(lista) { e -> LogItem(e) { alvo = e } }
    }

    alvo?.let { e ->
        val p = PhoneUtil.parse(e.number)
        fun criar(r: Rule) {
            Store.upsertRule(r)
            Toast.makeText(ctx, "Regra criada", Toast.LENGTH_SHORT).show()
            alvo = null
        }
        AlertDialog(
            onDismissRequest = { alvo = null },
            title = {
                val nomeAgenda = if (e.hidden) null else com.willian.escudo.data.NomesCache.guardado(ctx, e.number)
                Column {
                    Text(nomeAgenda ?: PhoneUtil.pretty(e.number, e.hidden))
                    if (nomeAgenda != null) {
                        Text(
                            PhoneUtil.pretty(e.number, false),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            text = {
                Column {
                    Text(
                        e.reason,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    if (e.hidden || p.national.isEmpty()) {
                        Text(
                            "Número oculto não tem dígitos para criar regra. Use a regra \"Número oculto\" na aba Regras.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    } else {
                        Opcao("Bloquear este número", Action.BLOCK.icone(), Action.BLOCK.cor(MaterialTheme.colorScheme)) {
                            criar(Rule(newId(), RuleType.EXACT, "Bloqueio: ${PhoneUtil.pretty(e.number, false)}", p.national, action = Action.BLOCK))
                        }
                        if (p.ddd.isNotEmpty()) {
                            val inicio = p.ddd + p.local.take(5)
                            Opcao("Bloquear início ${p.ddd} ${p.local.take(5)}…", Action.BLOCK.icone(), Action.BLOCK.cor(MaterialTheme.colorScheme)) {
                                criar(Rule(newId(), RuleType.PREFIX, "Início $inicio", inicio, action = Action.BLOCK))
                            }
                            Opcao("Bloquear todo o DDD ${p.ddd}", Action.BLOCK.icone(), Action.BLOCK.cor(MaterialTheme.colorScheme)) {
                                criar(Rule(newId(), RuleType.DDD, "DDD ${p.ddd}", p.ddd, action = Action.BLOCK))
                            }
                        }
                        Opcao("Liberar este número", Action.ALLOW.icone(), Action.ALLOW.cor(MaterialTheme.colorScheme)) {
                            criar(Rule(newId(), RuleType.EXACT, "Liberado: ${PhoneUtil.pretty(e.number, false)}", p.national, action = Action.ALLOW))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { alvo = null }) { Text("Fechar") } }
        )
    }

    if (confirmarLimpar) {
        AlertDialog(
            onDismissRequest = { confirmarLimpar = false },
            title = { Text("Limpar histórico?") },
            text = { Text("Isso apaga o registro do Chamadas PRO. As regras não mudam.") },
            confirmButton = {
                TextButton(onClick = { Store.clearLog(); confirmarLimpar = false }) { Text("Limpar") }
            },
            dismissButton = { TextButton(onClick = { confirmarLimpar = false }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun Opcao(
    texto: String,
    icone: ImageVector,
    cor: androidx.compose.ui.graphics.Color,
    aoClicar: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = aoClicar)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icone, contentDescription = null, tint = cor)
        Spacer(Modifier.width(12.dp))
        Text(texto, fontWeight = FontWeight.Medium)
    }
}
