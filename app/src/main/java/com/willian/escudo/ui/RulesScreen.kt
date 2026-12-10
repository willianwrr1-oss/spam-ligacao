package com.willian.escudo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Science
import androidx.compose.foundation.border
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.willian.escudo.data.Action
import com.willian.escudo.data.Rule
import com.willian.escudo.data.RuleType
import com.willian.escudo.data.Store
import com.willian.escudo.data.horaTexto
import com.willian.escudo.data.newId
import com.willian.escudo.engine.PhoneUtil
import java.util.regex.Pattern

@Composable
fun RulesScreen() {
    val rules by Store.rules.collectAsState()
    var escolhendo by remember { mutableStateOf(false) }
    var editando by remember { mutableStateOf<Rule?>(null) }
    var novo by remember { mutableStateOf(false) }
    var testando by remember { mutableStateOf(false) }
    var filtroAcao by remember { mutableStateOf<Action?>(null) }
    var soDesativadas by remember { mutableStateOf(false) }
    var abertos by remember { mutableStateOf(setOf<RuleType>()) }
    val visiveis = rules.filter { r ->
        if (soDesativadas) !r.enabled else (filtroAcao == null || r.action == filtroAcao)
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                val cs0 = MaterialTheme.colorScheme
                ScreenHeader(
                    "Motor de regras",
                    "${rules.count { it.enabled }} ${if (rules.count { it.enabled } == 1) "filtro ativo" else "filtros ativos"} · liberar vence bloquear",
                    actions = {
                        Row(
                            Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(cs0.primary.copy(alpha = 0.14f))
                                .border(1.dp, cs0.primary.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                                .clickable { testando = true }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Science, contentDescription = null, tint = cs0.primary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Testar", color = cs0.primary, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                    }
                )
            }
            item {
                val cs0 = MaterialTheme.colorScheme
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(cs0.primary)
                        .clickable { escolhendo = true }
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = cs0.onPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text("Criar nova regra ou máscara", color = cs0.onPrimary, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
            item {
                val cs = MaterialTheme.colorScheme
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    @Composable
                    fun Aba(texto: String, sel: Boolean, aoClicar: () -> Unit) {
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (sel) cs.primary else cs.surfaceContainerHigh)
                                .clickable(onClick = aoClicar)
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                texto,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (sel) cs.onPrimary else cs.onSurfaceVariant
                            )
                        }
                    }
                    Aba("Todas (${rules.size})", filtroAcao == null && !soDesativadas) { filtroAcao = null; soDesativadas = false }
                    Action.entries.forEach { a ->
                        Aba("${a.titulo} (${rules.count { it.action == a }})", filtroAcao == a && !soDesativadas) {
                            filtroAcao = a; soDesativadas = false
                        }
                    }
                    Aba("Desativadas (${rules.count { !it.enabled }})", soDesativadas) { soDesativadas = true }
                }
            }
            if (visiveis.isEmpty()) {
                item {
                    Text(
                        if (rules.isEmpty()) "Nenhuma regra ainda. Toque em \"Nova regra\" para começar."
                        else "Nenhuma regra neste filtro.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            // Tipos com mais de uma regra ficam agrupados (recolhidos) para não encher a tela de linhas.
            visiveis.groupBy { it.type }.forEach { (tipo, doTipo) ->
                if (doTipo.size == 1) {
                    val r = doTipo[0]
                    item(key = r.id) {
                        CartaoRegra(
                            r,
                            aoLigar = { v -> Store.upsertRule(r.copy(enabled = v)) },
                            aoAbrir = { novo = false; editando = r }
                        )
                    }
                } else {
                    val aberto = tipo in abertos
                    item(key = "grupo_${tipo.name}") {
                        CabecalhoGrupo(tipo, doTipo, aberto) {
                            abertos = if (aberto) abertos - tipo else abertos + tipo
                        }
                    }
                    if (aberto) {
                        items(doTipo, key = { it.id }) { r ->
                            Box(Modifier.padding(start = 14.dp)) {
                                CartaoRegra(
                                    r,
                                    aoLigar = { v -> Store.upsertRule(r.copy(enabled = v)) },
                                    aoAbrir = { novo = false; editando = r }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (escolhendo) {
        AlertDialog(
            onDismissRequest = { escolhendo = false },
            title = { Text("Tipo de regra") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    RuleType.entries.forEach { t ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    escolhendo = false
                                    novo = true
                                    editando = Rule(
                                        id = newId(),
                                        type = t,
                                        name = t.titulo,
                                        value = when (t) {
                                            RuleType.LINE -> "FIXO"
                                            RuleType.SIM -> "1"
                                            else -> ""
                                        },
                                        count = when (t) {
                                            RuleType.CALLED_BEFORE -> 7
                                            RuleType.SIM -> 0
                                            else -> 3
                                        },
                                        action = if (t == RuleType.CALLED_BEFORE) Action.ALLOW else Action.BLOCK
                                    )
                                }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(t.icone(), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(t.titulo, fontWeight = FontWeight.SemiBold)
                                Text(
                                    t.descricao,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { escolhendo = false }) { Text("Cancelar") } }
        )
    }

    if (testando) TestarNumeroDialog { testando = false }

    editando?.let { inicial ->
        EditorRegra(
            inicial = inicial,
            ehNova = novo,
            aoSalvar = { Store.upsertRule(it); editando = null },
            aoExcluir = { Store.deleteRule(inicial.id); editando = null },
            aoFechar = { editando = null }
        )
    }
}

@Composable
private fun CabecalhoGrupo(tipo: RuleType, regras: List<Rule>, aberto: Boolean, aoToque: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val forma = RoundedCornerShape(22.dp)
    val ativas = regras.count { it.enabled }
    val ocorrencias = regras.sumOf { it.hits }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(forma)
            .background(cs.surfaceContainer)
            .border(1.dp, if (aberto) cs.primary.copy(alpha = 0.5f) else cs.outlineVariant, forma)
            .clickable(onClick = aoToque)
            .padding(start = 16.dp, end = 12.dp, top = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(cs.primary.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(tipo.icone(), contentDescription = null, tint = cs.primary, modifier = Modifier.size(21.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(tipo.titulo, fontWeight = FontWeight.Bold, color = cs.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "${regras.size} regras · $ativas ${if (ativas == 1) "ativa" else "ativas"} · $ocorrencias ${if (ocorrencias == 1) "ocorrência" else "ocorrências"}",
                style = MaterialTheme.typography.labelMedium,
                color = cs.onSurfaceVariant
            )
        }
        Icon(
            if (aberto) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
            contentDescription = if (aberto) "Recolher" else "Expandir",
            tint = cs.onSurfaceVariant
        )
    }
}

@Composable
private fun CartaoRegra(r: Rule, aoLigar: (Boolean) -> Unit, aoAbrir: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val cor = r.action.cor(cs)
    val forma = RoundedCornerShape(22.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(forma)
            .background(cs.surfaceContainer)
            .border(1.dp, cs.outlineVariant, forma)
            .clickable(onClick = aoAbrir)
            .padding(start = 16.dp, end = 12.dp, top = 14.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(cor.copy(alpha = if (r.enabled) 0.16f else 0.07f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                r.type.icone(),
                contentDescription = null,
                tint = if (r.enabled) cor else cs.outline,
                modifier = Modifier.size(21.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                r.name,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (r.enabled) cs.onSurface else cs.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(cor.copy(alpha = if (r.enabled) 0.18f else 0.08f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        r.action.titulo.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (r.enabled) cor else cs.outline
                    )
                }
                Box(
                    Modifier
                        .weight(1f, fill = false)
                        .clip(RoundedCornerShape(8.dp))
                        .background(cs.surfaceContainerHigh)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        r.resumo(),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        color = cs.onSurface
                    )
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Switch(checked = r.enabled, onCheckedChange = aoLigar)
            Text(
                "${r.hits} ${if (r.hits == 1) "ocorrência" else "ocorrências"}",
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant
            )
        }
    }
}

/** Sandbox: digita um número e mostra o que as regras de hoje fariam com ele. */
@Composable
private fun TestarNumeroDialog(aoFechar: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    var numero by remember { mutableStateOf("") }
    var naAgenda by remember { mutableStateOf(false) }
    val digitos = numero.filter { it.isDigit() }
    val ctxTeste = androidx.compose.ui.platform.LocalContext.current
    val saida = remember(digitos) {
        if (digitos.length >= 8) com.willian.escudo.data.CallLogRepo.ultimaSaida(ctxTeste, numero) else 0L
    }
    val d = if (digitos.length < 8) null else {
        com.willian.escudo.engine.RuleEngine.decide(
            com.willian.escudo.engine.CallInfo(
                numero, false, false, naAgenda, System.currentTimeMillis(), true, saida, 0
            ),
            Store.rules.value, Store.log.value, Store.settings.value
        )
    }
    AlertDialog(
        onDismissRequest = aoFechar,
        title = { Text("Testar um número") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Digite um número e veja o que as suas regras fariam com uma ligação dele.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
                OutlinedTextField(
                    value = numero,
                    onValueChange = { numero = it },
                    label = { Text("Número com DDD") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                SwitchRow(title = "Está na minha agenda", checked = naAgenda, onChange = { naAgenda = it })
                if (d != null) {
                    val cor = d.action.cor(cs)
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(cor.copy(alpha = 0.14f))
                            .padding(12.dp)
                    ) {
                        Text(
                            when (d.action) {
                                Action.BLOCK -> "Seria bloqueada"
                                Action.SILENCE -> "Tocaria sem som"
                                Action.ALLOW -> "Seria liberada"
                            },
                            fontWeight = FontWeight.Bold,
                            color = cor
                        )
                        Text(d.reason, style = MaterialTheme.typography.bodySmall, color = cs.onSurface)
                    }
                    Text(
                        "O teste usa o histórico real e não conta como ocorrência.",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = aoFechar) { Text("Fechar") } }
    )
}

@Composable
private fun EditorRegra(
    inicial: Rule,
    ehNova: Boolean,
    aoSalvar: (Rule) -> Unit,
    aoExcluir: () -> Unit,
    aoFechar: () -> Unit
) {
    val meuNumero = Store.settings.value.myNumber
    var nome by remember(inicial.id) { mutableStateOf(inicial.name) }
    var valor by remember(inicial.id) {
        mutableStateOf(
            if (inicial.type == RuleType.SAME_AS_MINE && inicial.value.isBlank()) meuNumero else inicial.value
        )
    }
    var digitos by remember(inicial.id) { mutableStateOf(inicial.digits) }
    var qtd by remember(inicial.id) { mutableStateOf(inicial.count) }
    var minutos by remember(inicial.id) { mutableStateOf(inicial.minutes) }
    var inicio by remember(inicial.id) { mutableStateOf(inicial.start) }
    var fim by remember(inicial.id) { mutableStateOf(inicial.end) }
    var acao by remember(inicial.id) { mutableStateOf(inicial.action) }
    var numBase by remember(inicial.id) {
        mutableStateOf(if (inicial.type == RuleType.PREFIX && inicial.value.filter { it.isDigit() }.length >= 10) inicial.value else "")
    }
    var faixaA by remember(inicial.id) { mutableStateOf(inicial.value.split("|").getOrElse(0) { "" }) }
    var faixaB by remember(inicial.id) { mutableStateOf(inicial.value.split("|").getOrElse(1) { "" }) }
    var erro by remember(inicial.id) { mutableStateOf<String?>(null) }

    val tipo = inicial.type
    val ctxEditor = androidx.compose.ui.platform.LocalContext.current

    fun validar(): String? = when (tipo) {
        RuleType.DDD ->
            if (valor.filter { it.isDigit() }.length < 2) "Informe ao menos um DDD (ex.: 11, 21)." else null
        RuleType.PREFIX ->
            if (valor.filter { it.isDigit() }.length < 2) "Informe o início do número (ex.: 11 99123)." else null
        RuleType.EXACT ->
            if (valor.filter { it.isDigit() }.length < 8) "Informe o número completo." else null
        RuleType.SAME_AS_MINE ->
            if (valor.filter { it.isDigit() }.length < 8) "Informe o seu número." else null
        RuleType.RANGE -> {
            val a = PhoneUtil.parse(faixaA).national
            val b = PhoneUtil.parse(faixaB).national
            if (a.length < 10 || b.length < 10) "Informe os dois números com DDD."
            else if ((a.toLongOrNull() ?: 0L) > (b.toLongOrNull() ?: 0L)) "O primeiro número deve ser menor que o segundo."
            else null
        }
        RuleType.SIM ->
            if (valor.trim() != "1" && valor.trim() != "2") "Escolha o chip." else null
        RuleType.REGEX ->
            if (valor.isBlank()) "Informe a expressão."
            else try { Pattern.compile(valor); null } catch (e: Exception) { "Expressão inválida." }
        else -> null
    }

    AlertDialog(
        onDismissRequest = aoFechar,
        title = { Text(if (ehNova) "Nova regra" else "Editar regra") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "${tipo.titulo}: ${tipo.descricao}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = nome,
                    onValueChange = { nome = it },
                    label = { Text("Nome") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                when (tipo) {
                    RuleType.DDD -> OutlinedTextField(
                        value = valor, onValueChange = { valor = it },
                        label = { Text("DDDs separados por vírgula") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth()
                    )
                    RuleType.PREFIX -> {
                        OutlinedTextField(
                            value = valor, onValueChange = { valor = it },
                            label = { Text("DDD + primeiros dígitos") },
                            supportingText = { Text("Ex.: 11 99123 bloqueia tudo que começa assim") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = numBase, onValueChange = { numBase = it },
                            label = { Text("Ou digite um número e escolha o grupo") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier.fillMaxWidth()
                        )
                        val nb = PhoneUtil.parse(numBase).national
                        if (nb.length in 10..11) {
                            val dv = valor.filter { it.isDigit() }
                            val f = if (dv.isNotEmpty() && nb.startsWith(dv)) dv.length else minOf(7, nb.length - 1)
                            MascaraNumero(
                                nacional = nb, fixos = f, minimo = 3, modo = 0,
                                aoMudar = { v -> valor = nb.take(v) }
                            )
                        }
                    }
                    RuleType.EXACT -> OutlinedTextField(
                        value = valor, onValueChange = { valor = it },
                        label = { Text("Número com DDD") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth()
                    )
                    RuleType.REGEX -> OutlinedTextField(
                        value = valor, onValueChange = { valor = it },
                        label = { Text("Expressão (sobre dígitos sem DDI)") },
                        supportingText = { Text("Ex.: ^11(9\\d{8})\$") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    RuleType.SIMILAR -> {
                        OutlinedTextField(
                            value = numBase, onValueChange = { numBase = it },
                            label = { Text("Digite um número para escolher o grupo") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier.fillMaxWidth()
                        )
                        val nb = PhoneUtil.parse(numBase).national
                        if (nb.length in 10..11) {
                            MascaraNumero(
                                nacional = nb, fixos = digitos, minimo = 5, modo = 1, qtd = qtd, minutos = minutos,
                                aoMudar = { v -> digitos = v.coerceIn(5, 10) }
                            )
                        }
                        Stepper("Dígitos iniciais iguais", digitos, 5, 10) { digitos = it }
                        Stepper("Números diferentes", qtd, 2, 10) { qtd = it }
                        Stepper("Janela de tempo", minutos, 5, 240, 5, { "$it min" }) { minutos = it }
                    }
                    RuleType.REPEAT -> {
                        Stepper("Ligações do mesmo número", qtd, 2, 10) { qtd = it }
                        Stepper("Janela de tempo", minutos, 5, 240, 5, { "$it min" }) { minutos = it }
                    }
                    RuleType.SAME_AS_MINE -> {
                        OutlinedTextField(
                            value = valor, onValueChange = { valor = it },
                            label = { Text("Seu número com DDD") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier.fillMaxWidth()
                        )
                        val meu = PhoneUtil.parse(valor).national
                        if (meu.length in 10..11) {
                            MascaraNumero(
                                nacional = meu, fixos = digitos, minimo = 5, modo = 2,
                                aoMudar = { v -> digitos = v.coerceIn(5, 10) }
                            )
                        }
                        Stepper("Dígitos iniciais iguais", digitos, 5, 10) { digitos = it }
                    }
                    RuleType.CALLED_BEFORE -> {
                        Stepper("Considerar ligações dos últimos", qtd.coerceIn(1, 90), 1, 90, 1, { "$it dias" }) { qtd = it }
                        Text(
                            "Só vale para números que você chamou por este telefone; usa o registro de chamadas do aparelho.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    RuleType.RANGE -> {
                        OutlinedTextField(
                            value = faixaA, onValueChange = { faixaA = it; valor = "$it|$faixaB" },
                            label = { Text("Do número (com DDD)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = faixaB, onValueChange = { faixaB = it; valor = "$faixaA|$it" },
                            label = { Text("Até o número (com DDD)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    RuleType.SIM -> {
                        Text("Chip", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        val chips = remember { com.willian.escudo.data.SimRepo.listar(ctxEditor) }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("1", "2").forEach { n ->
                                val det = chips.firstOrNull { it.slot.toString() == n }?.detalhe.orEmpty()
                                Chip(if (det.isNotBlank()) "Chip $n · $det" else "Chip $n", valor.trim() == n, { valor = n })
                            }
                        }
                        Text("Contatos da agenda", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Chip("Poupar contatos", qtd != 1, { qtd = 0 })
                            Chip("Valer para todos", qtd == 1, { qtd = 1 })
                        }
                        Text(
                            "A regra bloqueia/silencia as ligações RECEBIDAS neste chip. Não desliga o chip nem impede chamadas feitas por você.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    RuleType.UNKNOWN -> {
                        Text("Valer para qual chip?", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        val chipsU = remember { com.willian.escudo.data.SimRepo.listar(ctxEditor) }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Chip("Ambos", valor.isBlank(), { valor = "" })
                            listOf("1", "2").forEach { n ->
                                val det = chipsU.firstOrNull { it.slot.toString() == n }?.detalhe.orEmpty()
                                Chip(if (det.isNotBlank()) "Chip $n · $det" else "Chip $n", valor.trim() == n, { valor = n })
                            }
                        }
                        Text(
                            "Com um chip escolhido, só as ligações recebidas nele são afetadas; no outro chip, números fora da agenda continuam chegando normalmente.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    RuleType.TIME -> {
                        Stepper("Começa às", inicio / 60, 0, 23, 1, { horaTexto(it * 60) }) { inicio = it * 60 }
                        Stepper("Termina às", fim / 60, 0, 23, 1, { horaTexto(it * 60) }) { fim = it * 60 }
                    }
                    RuleType.LINE -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Chip("Fixo", valor == "FIXO", { valor = "FIXO" })
                        Chip("Celular", valor == "MOVEL", { valor = "MOVEL" })
                    }
                    else -> {}
                }

                Text("O que fazer", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Action.entries.forEach { a ->
                        Chip(a.titulo, acao == a, { acao = a }, color = a.cor(MaterialTheme.colorScheme))
                    }
                }
                AppCard(color = MaterialTheme.colorScheme.secondaryContainer) {
                    Text(
                        "Exemplo prático",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        exemploRegra(DadosRegra(tipo, valor, digitos, qtd, minutos, inicio, fim, acao)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                if (erro != null) {
                    Text(erro ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val e = validar()
                if (e != null) {
                    erro = e
                } else {
                    aoSalvar(
                        inicial.copy(
                            name = nome.ifBlank { tipo.titulo },
                            value = valor.trim(),
                            digits = digitos,
                            count = if (tipo == RuleType.SIM) (if (qtd == 1) 1 else 0) else qtd,
                            minutes = minutos,
                            start = inicio,
                            end = fim,
                            action = acao
                        )
                    )
                }
            }) { Text("Salvar") }
        },
        dismissButton = {
            Row {
                if (!ehNova) {
                    TextButton(onClick = aoExcluir) {
                        Text("Excluir", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = aoFechar) { Text("Cancelar") }
            }
        }
    )
}
