package com.willian.escudo.ui

import android.Manifest
import android.provider.CallLog
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallMade
import androidx.compose.material.icons.filled.CallMissed
import androidx.compose.material.icons.filled.CallReceived
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.willian.escudo.data.Action
import com.willian.escudo.data.CallLogRepo
import com.willian.escudo.data.Rule
import com.willian.escudo.data.RuleType
import com.willian.escudo.data.Store
import com.willian.escudo.data.newId
import com.willian.escudo.engine.PhoneUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

private fun tipoTexto(t: Int): String = when (t) {
    CallLog.Calls.INCOMING_TYPE -> "Recebida"
    CallLog.Calls.OUTGOING_TYPE -> "Feita"
    CallLog.Calls.MISSED_TYPE -> "Perdida"
    CallLog.Calls.REJECTED_TYPE -> "Recusada"
    CallLog.Calls.BLOCKED_TYPE -> "Bloqueada"
    CallLog.Calls.VOICEMAIL_TYPE -> "Correio de voz"
    else -> "Chamada"
}

private fun tipoIcone(t: Int): ImageVector = when (t) {
    CallLog.Calls.OUTGOING_TYPE -> Icons.Filled.CallMade
    CallLog.Calls.MISSED_TYPE, CallLog.Calls.REJECTED_TYPE, CallLog.Calls.BLOCKED_TYPE -> Icons.Filled.CallMissed
    else -> Icons.Filled.CallReceived
}

private fun duracaoTexto(s: Long): String =
    if (s <= 0) "" else " · " + String.format(Locale.US, "%d:%02d", s / 60, s % 60)

@Composable
fun RecentsScreen(tick: Int) {
    val ctx = LocalContext.current
    var tem by remember(tick) { mutableStateOf(temPermissao(ctx, Manifest.permission.READ_CALL_LOG)) }
    val permissao = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        tem = temPermissao(ctx, Manifest.permission.READ_CALL_LOG)
    }
    var lista by remember { mutableStateOf<List<CallLogRepo.Registro>>(emptyList()) }
    LaunchedEffect(tick, tem) {
        if (tem) lista = withContext(Dispatchers.IO) { CallLogRepo.recentes(ctx) }
    }
    var alvo by remember { mutableStateOf<CallLogRepo.Registro?>(null) }
    var salvando by remember { mutableStateOf<String?>(null) }
    val ligarPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) alvo?.let { ligar(ctx, limparNumero(it.numero)) }
    }

    val cs = MaterialTheme.colorScheme

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp)
    ) {
        item { ScreenHeader("Recentes", if (tem) "${lista.size} chamadas" else null) }

        if (!tem) {
            item {
                AppCard {
                    Text("Permita o acesso ao registro de chamadas para ver as ligações recentes.")
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { permissao.launch(Manifest.permission.READ_CALL_LOG) }) { Text("Permitir") }
                }
            }
        } else if (lista.isEmpty()) {
            item {
                Text(
                    "Nenhuma chamada no registro.",
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            }
        }

        items(lista) { r ->
            val oculto = r.numero.isBlank()
            val ruim = r.tipo == CallLog.Calls.MISSED_TYPE ||
                r.tipo == CallLog.Calls.REJECTED_TYPE || r.tipo == CallLog.Calls.BLOCKED_TYPE
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { alvo = r }
                    .padding(horizontal = 4.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background((if (ruim) cs.error else cs.primary).copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        tipoIcone(r.tipo),
                        contentDescription = null,
                        tint = if (ruim) cs.error else cs.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        r.nome ?: PhoneUtil.pretty(r.numero, oculto),
                        fontWeight = FontWeight.SemiBold,
                        color = if (ruim) cs.error else cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        tipoTexto(r.tipo) + duracaoTexto(r.duracao),
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
                Text(
                    fmtTime(r.data),
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant
                )
            }
        }
    }

    alvo?.let { r ->
        val oculto = r.numero.isBlank()
        AlertDialog(
            onDismissRequest = { alvo = null },
            title = { Text(r.nome ?: PhoneUtil.pretty(r.numero, oculto)) },
            text = {
                Column {
                    if (oculto) {
                        Text("Número oculto: não dá para ligar de volta nem criar regra por número.")
                    } else {
                        OpcaoLinha("Ligar", Icons.Filled.Call, Verde) {
                            if (temPermissao(ctx, Manifest.permission.CALL_PHONE)) {
                                ligar(ctx, limparNumero(r.numero))
                                alvo = null
                            } else {
                                ligarPerm.launch(Manifest.permission.CALL_PHONE)
                            }
                        }
                        if (r.nome == null) {
                            OpcaoLinha("Salvar nos contatos", Icons.Filled.PersonAdd, cs.primary) {
                                salvando = r.numero
                                alvo = null
                            }
                        }
                        OpcaoLinha("Bloquear este número", Icons.Filled.Block, cs.error) {
                            val p = PhoneUtil.parse(r.numero)
                            Store.upsertRule(
                                Rule(
                                    newId(), RuleType.EXACT,
                                    "Bloqueio: ${PhoneUtil.pretty(r.numero, false)}",
                                    p.national, action = Action.BLOCK
                                )
                            )
                            Toast.makeText(ctx, "Regra criada", Toast.LENGTH_SHORT).show()
                            alvo = null
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { alvo = null }) { Text("Fechar") } }
        )
    }

    salvando?.let { n ->
        NovoContatoDialog(numeroInicial = n, aoFechar = { salvando = null }, aoSalvo = { })
    }
}

@Composable
private fun OpcaoLinha(texto: String, icone: ImageVector, cor: androidx.compose.ui.graphics.Color, aoClicar: () -> Unit) {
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
