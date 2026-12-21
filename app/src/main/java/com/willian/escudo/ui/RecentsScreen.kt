@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.willian.escudo.ui

import android.Manifest
import android.provider.CallLog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.IconButton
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import com.willian.escudo.data.FotoRepo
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
import androidx.compose.runtime.produceState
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
import com.willian.escudo.data.ContactsRepo
import com.willian.escudo.data.NomesCache
import com.willian.escudo.data.SimRepo
import com.willian.escudo.data.Rule
import com.willian.escudo.data.Store
import com.willian.escudo.engine.PhoneUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun tipoTexto(t: Int): String = when (t) {
    CallLog.Calls.INCOMING_TYPE -> "Recebida"
    CallLog.Calls.OUTGOING_TYPE -> "Efetuada"
    CallLog.Calls.MISSED_TYPE -> "Perdida"
    CallLog.Calls.REJECTED_TYPE -> "Recusada"
    CallLog.Calls.BLOCKED_TYPE -> "Bloqueada"
    CallLog.Calls.VOICEMAIL_TYPE -> "Correio de voz"
    else -> "Chamada"
}

/** Igual a [tipoTexto], mas diz "Bloqueada/Silenciada pelo filtro" quando o histórico do filtro tem essa chamada. */
private fun tipoTextoF(t: Int, numero: String, data: Long): String {
    if (t == CallLog.Calls.REJECTED_TYPE || t == CallLog.Calls.BLOCKED_TYPE || t == CallLog.Calls.MISSED_TYPE) {
        val nac = com.willian.escudo.engine.PhoneUtil.parse(numero).national
        val achou = if (nac.isEmpty()) null else com.willian.escudo.data.Store.log.value.firstOrNull {
            it.national == nac && kotlin.math.abs(it.time - data) <= 20_000L &&
                (it.outcome == com.willian.escudo.data.Action.BLOCK || it.outcome == com.willian.escudo.data.Action.SILENCE)
        }
        if (achou != null) {
            return if (achou.outcome == com.willian.escudo.data.Action.BLOCK) "Bloqueada pelo filtro" else "Silenciada pelo filtro"
        }
    }
    return tipoTexto(t)
}

private fun tipoIcone(t: Int): ImageVector = when (t) {
    CallLog.Calls.OUTGOING_TYPE -> Icons.Filled.CallMade
    CallLog.Calls.MISSED_TYPE, CallLog.Calls.REJECTED_TYPE, CallLog.Calls.BLOCKED_TYPE -> Icons.Filled.CallMissed
    else -> Icons.Filled.CallReceived
}

private fun duracaoTexto(s: Long): String =
    if (s <= 0) "" else " · " + String.format(Locale.US, "%d:%02d", s / 60, s % 60)

/** Data e horário em duas linhas: "01/12" e "11:22" (com o ano se não for o atual). */
private fun diaTexto(t: Long): String {
    val br = Locale("pt", "BR")
    val c = java.util.Calendar.getInstance().apply { timeInMillis = t }
    val mesmoAno = c.get(java.util.Calendar.YEAR) == java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
    val data = SimpleDateFormat(if (mesmoAno) "dd/MM" else "dd/MM/yy", br).format(Date(t))
    return data + "\n" + SimpleDateFormat("HH:mm", br).format(Date(t))
}

private fun casaFiltro(t: Int, f: Int): Boolean = when (f) {
    1 -> t == CallLog.Calls.INCOMING_TYPE
    2 -> t == CallLog.Calls.MISSED_TYPE || t == CallLog.Calls.REJECTED_TYPE
    3 -> t == CallLog.Calls.OUTGOING_TYPE
    4 -> t == CallLog.Calls.BLOCKED_TYPE
    else -> true
}

private fun grupoDia(t: Long): String {
    val hoje = java.util.Calendar.getInstance()
    val c = java.util.Calendar.getInstance().apply { timeInMillis = t }
    fun mesmoDia(a: java.util.Calendar, b: java.util.Calendar) =
        a.get(java.util.Calendar.YEAR) == b.get(java.util.Calendar.YEAR) &&
            a.get(java.util.Calendar.DAY_OF_YEAR) == b.get(java.util.Calendar.DAY_OF_YEAR)
    if (mesmoDia(c, hoje)) return "Hoje"
    hoje.add(java.util.Calendar.DAY_OF_YEAR, -1)
    if (mesmoDia(c, hoje)) return "Ontem"
    return SimpleDateFormat("EEEE, dd/MM", Locale("pt", "BR")).format(Date(t))
}

@Composable
fun RecentsScreen(tick: Int, aoEditar: (String) -> Unit) {
    val ctx = LocalContext.current
    var tem by remember(tick) { mutableStateOf(temPermissao(ctx, Manifest.permission.READ_CALL_LOG)) }
    val permissao = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        tem = temPermissao(ctx, Manifest.permission.READ_CALL_LOG)
    }
    var lista by remember { mutableStateOf<List<CallLogRepo.Registro>>(emptyList()) }
    LaunchedEffect(tick, tem) {
        if (!tem) return@LaunchedEffect
        // 1) o registro aparece na hora, já com os nomes que o aparelho guardou da última vez;
        // 2) depois a agenda é conferida em segundo plano e os nomes vão entrando na lista.
        val base = withContext(Dispatchers.IO) { CallLogRepo.recentes(ctx) }
        var atual = withContext(Dispatchers.IO) {
            base.map { reg ->
                if (reg.nome != null || reg.numero.isBlank()) reg
                else NomesCache.guardado(ctx, reg.numero)?.let { reg.copy(nome = it) } ?: reg
            }
        }
        lista = atual
        val indices = base.indices.filter { base[it].nome == null && base[it].numero.isNotBlank() }
        var i = 0
        while (i < indices.size) {
            val fim = minOf(i + 25, indices.size)
            val parte = indices.subList(i, fim)
            val achados = withContext(Dispatchers.IO) {
                val r = parte.map { k -> k to NomesCache.consultar(ctx, base[k].numero) }
                NomesCache.gravar(ctx)
                r
            }
            val novo = atual.toMutableList()
            var mudou = false
            for ((k, n) in achados) {
                if (n != atual[k].nome) {
                    novo[k] = base[k].copy(nome = n)
                    mudou = true
                }
            }
            if (mudou) {
                atual = novo
                lista = atual
            }
            i = fim
        }
    }
    val chips = remember(tick, tem) { SimRepo.listar(ctx) }
    var alvo by remember { mutableStateOf<CallLogRepo.Registro?>(null) }
    var salvando by remember { mutableStateOf<String?>(null) }
    var bloqueando by remember { mutableStateOf<String?>(null) }
    var ligarDireto by remember { mutableStateOf<String?>(null) }
    val ligarPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        val n = ligarDireto ?: alvo?.numero
        if (ok && n != null) ligar(ctx, limparNumero(n))
        ligarDireto = null
    }

    val cs = MaterialTheme.colorScheme
    var busca by remember { mutableStateOf("") }
    var tipoFiltro by remember { mutableStateOf(0) }
    val porBusca = remember(lista, busca) {
        val q = busca.trim().lowercase()
        val qd = q.filter { it.isDigit() }
        if (q.isEmpty()) lista else lista.filter {
            (it.nome ?: "").lowercase().contains(q) || (qd.isNotEmpty() && it.numero.filter { c -> c.isDigit() }.contains(qd))
        }
    }
    val filtrada = remember(porBusca, tipoFiltro) { porBusca.filter { casaFiltro(it.tipo, tipoFiltro) } }
    val linhas = remember(filtrada) {
        val out = ArrayList<Any>()
        var ult = ""
        for (r in filtrada) {
            val g = grupoDia(r.data)
            if (g != ult) { out.add(g); ult = g }
            out.add(r)
        }
        out
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 110.dp)
    ) {
        item { ScreenHeader("Ligações", null) }
        item {
            OutlinedTextField(
                value = busca,
                onValueChange = { busca = it },
                placeholder = { Text("Pesquisar nome ou número") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val nomes = listOf("Todas", "Recebidas", "Perdidas", "Efetuadas", "Bloqueadas")
                nomes.forEachIndexed { i, nome ->
                    val n = porBusca.count { casaFiltro(it.tipo, i) }
                    val sel = tipoFiltro == i
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (sel) cs.primary else cs.surfaceContainerHigh)
                            .clickable { tipoFiltro = i }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            "$nome ($n)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (sel) cs.onPrimary else cs.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }

        if (!tem) {
            item {
                AppCard {
                    Text("Permita o acesso ao registro de chamadas para ver as ligações recentes.")
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { permissao.launch(Manifest.permission.READ_CALL_LOG) }) { Text("Permitir") }
                }
            }
        } else if (filtrada.isEmpty()) {
            item {
                Text(
                    if (lista.isEmpty()) "Nenhuma chamada no registro." else "Nenhuma chamada neste filtro.",
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            }
        }

        items(linhas) { x ->
            if (x is String) {
                Text(
                    x.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(top = 14.dp, bottom = 6.dp, start = 4.dp)
                )
            } else if (x is CallLogRepo.Registro) {
                val r = x
                val oculto = r.numero.isBlank()
                val ruim = r.tipo == CallLog.Calls.MISSED_TYPE ||
                    r.tipo == CallLog.Calls.REJECTED_TYPE || r.tipo == CallLog.Calls.BLOCKED_TYPE
                val foto by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, r.numero) {
                    value = if (oculto) null else withContext(Dispatchers.IO) { FotoRepo.foto(ctx, r.numero)?.asImageBitmap() }
                }
                Row(
                    Modifier
                        .padding(vertical = 3.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(cs.surfaceContainer)
                        .clickable { alvo = r }
                        .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(if (ruim) cs.errorContainer else cs.surfaceContainerHigh),
                        contentAlignment = Alignment.Center
                    ) {
                        val img = foto
                        if (img != null) {
                            Image(img, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        } else {
                            val ini = r.nome?.firstOrNull()?.uppercaseChar()
                            if (ini != null && ini.isLetter()) {
                                Text(ini.toString(), fontWeight = FontWeight.Bold, color = if (ruim) cs.onErrorContainer else cs.onSurfaceVariant)
                            } else {
                                Icon(Icons.Filled.Person, contentDescription = null, tint = if (ruim) cs.onErrorContainer else cs.onSurfaceVariant)
                            }
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            r.nome ?: PhoneUtil.pretty(r.numero, oculto),
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (ruim) cs.error else cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                tipoIcone(r.tipo),
                                contentDescription = null,
                                tint = if (ruim) cs.error else cs.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                tipoTextoF(r.tipo, r.numero, r.data) + duracaoTexto(r.duracao) +
                                    (SimRepo.chipDe(chips, r.contaComp, r.contaId)?.let { " · ${it.teclado}" } ?: "") +
                                    (r.selo().takeIf { it.isNotEmpty() }?.let { " · $it" } ?: ""),
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Text(
                        diaTexto(r.data),
                        textAlign = androidx.compose.ui.text.style.TextAlign.End,
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                    if (!oculto) {
                        IconButton(onClick = {
                            if (temPermissao(ctx, Manifest.permission.CALL_PHONE)) {
                                ligar(ctx, limparNumero(r.numero))
                            } else {
                                ligarDireto = r.numero
                                ligarPerm.launch(Manifest.permission.CALL_PHONE)
                            }
                        }) {
                            Icon(Icons.Filled.Call, contentDescription = "Ligar", tint = Verde, modifier = Modifier.size(22.dp))
                        }
                    } else {
                        Spacer(Modifier.width(12.dp))
                    }
                }
            }
        }
    }

    alvo?.let { r ->
        val oculto = r.numero.isBlank()
        val p = remember(r.numero) { PhoneUtil.parse(r.numero) }
        val hist by produceState(listOf(r), r.numero) {
            value = if (oculto) {
                listOf(r)
            } else {
                withContext(Dispatchers.IO) { CallLogRepo.historico(ctx, r.numero).ifEmpty { listOf(r) } }
            }
        }
        val ocorrencias = remember(r.numero) {
            if (oculto) emptyList() else Store.log.value.filter { it.national == p.national && p.national.isNotEmpty() }
        }
        AlertDialog(
            onDismissRequest = { alvo = null },
            title = {
                Column {
                    val copiarNumero = {
                        if (!oculto) {
                            val txt = p.national.ifEmpty { r.numero }
                            try {
                                ctx.getSystemService(android.content.ClipboardManager::class.java)
                                    .setPrimaryClip(android.content.ClipData.newPlainText("número", txt))
                                android.widget.Toast.makeText(ctx, "Número copiado: $txt", android.widget.Toast.LENGTH_SHORT).show()
                            } catch (e: Exception) {
                            }
                        }
                    }
                    Text(
                        r.nome ?: PhoneUtil.pretty(r.numero, oculto),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.combinedClickable(onClick = {}, onLongClick = copiarNumero)
                    )
                    if (r.nome != null && !oculto) {
                        Text(
                            PhoneUtil.pretty(r.numero, false),
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant,
                            modifier = Modifier.combinedClickable(onClick = {}, onLongClick = copiarNumero)
                        )
                    }
                }
            },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    ResumoHistorico(hist, p.ddd, ocorrencias.size, ocorrencias.count { it.outcome == Action.BLOCK }, chips)
                    Spacer(Modifier.height(10.dp))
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
                        OpcaoLinha("Editar antes de ligar", Icons.Filled.Edit, cs.primary) {
                            aoEditar(
                                if (!p.international && p.national.isNotEmpty()) p.national
                                else limparNumero(r.numero)
                            )
                            alvo = null
                        }
                        if (r.nome == null) {
                            OpcaoLinha("Salvar nos contatos", Icons.Filled.PersonAdd, cs.primary) {
                                salvando = r.numero
                                alvo = null
                            }
                        }
                        OpcaoLinha("Bloquear…", Icons.Filled.Block, cs.error) {
                            bloqueando = r.numero
                            alvo = null
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { alvo = null }) { Text("Fechar") } }
        )
    }

    bloqueando?.let { n ->
        BloquearDialog(numero = n, aoFechar = { bloqueando = null })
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

private val formatoData = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("pt", "BR"))

private fun tempoLongo(seg: Long): String = when {
    seg <= 0 -> "nenhum"
    seg >= 3600 -> "${seg / 3600} h ${(seg % 3600) / 60} min"
    seg >= 60 -> "${seg / 60} min ${seg % 60} s"
    else -> "$seg s"
}

/** Resumo do histórico do número: totais por tipo, tempo falado, primeira/última chamada e últimas ligações. */
@Composable
private fun ResumoHistorico(hist: List<CallLogRepo.Registro>, ddd: String, ocorrencias: Int, bloqueadas: Int, chips: List<SimRepo.Chip>) {
    val cs = MaterialTheme.colorScheme
    val recebidas = hist.count { it.tipo == CallLog.Calls.INCOMING_TYPE }
    val feitas = hist.count { it.tipo == CallLog.Calls.OUTGOING_TYPE }
    val perdidas = hist.count { it.tipo == CallLog.Calls.MISSED_TYPE }
    val recusadas = hist.count {
        it.tipo == CallLog.Calls.REJECTED_TYPE || it.tipo == CallLog.Calls.BLOCKED_TYPE
    }
    val partes = ArrayList<String>()
    if (recebidas > 0) partes.add("$recebidas recebidas")
    if (feitas > 0) partes.add("$feitas feitas")
    if (perdidas > 0) partes.add("$perdidas perdidas")
    if (recusadas > 0) partes.add("$recusadas recusadas/bloqueadas")
    val uf = if (ddd.isNotEmpty()) PhoneUtil.ufDoDdd(ddd) else null

    AppCard {
        Text(
            if (hist.size == 1) "1 chamada no registro" else "${hist.size} chamadas no registro",
            fontWeight = FontWeight.SemiBold
        )
        if (partes.isNotEmpty()) {
            Text(partes.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        }
        Text(
            "Tempo falado: " + tempoLongo(hist.sumOf { it.duracao }),
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant
        )
        if (hist.isNotEmpty()) {
            val primeira = hist.minOf { it.data }
            val ultima = hist.maxOf { it.data }
            Text(
                "Última: ${formatoData.format(Date(ultima))}",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )
            if (hist.size > 1) {
                Text(
                    "Primeira: ${formatoData.format(Date(primeira))}",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }
        }
        if (ddd.isNotEmpty()) {
            Text(
                "Origem provável: " + (PhoneUtil.regiaoDoDdd(ddd) ?: "DDD $ddd" + (uf?.let { " ($it)" } ?: "")),
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )
        }
        if (ocorrencias > 0) {
            Text(
                "Filtro do app: $ocorrencias ocorrências" + if (bloqueadas > 0) " ($bloqueadas bloqueadas)" else "",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )
        }
    }
    if (hist.size > 1 || hist.firstOrNull()?.numero?.isNotBlank() == true) {
        Spacer(Modifier.height(8.dp))
        Text("Últimas chamadas", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        hist.take(6).forEach { h ->
            val ruim = h.tipo == CallLog.Calls.MISSED_TYPE ||
                h.tipo == CallLog.Calls.REJECTED_TYPE || h.tipo == CallLog.Calls.BLOCKED_TYPE
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    tipoIcone(h.tipo),
                    contentDescription = null,
                    tint = if (ruim) cs.error else cs.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    tipoTextoF(h.tipo, h.numero, h.data) + duracaoTexto(h.duracao) +
                        (SimRepo.chipDe(chips, h.contaComp, h.contaId)?.let { " · ${it.teclado}" } ?: "") +
                        (h.selo().takeIf { it.isNotEmpty() }?.let { " · $it" } ?: ""),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (ruim) cs.error else cs.onSurface
                )
                Text(
                    fmtTime(h.data),
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant
                )
            }
        }
        if (hist.size > 6) {
            Text(
                "e mais ${hist.size - 6} chamadas",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )
        }
    }
}

