package com.willian.escudo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item { ScreenHeader("Regras", "Liberar vence bloquear; bloquear vence silenciar") }
            if (rules.isEmpty()) {
                item {
                    Text(
                        "Nenhuma regra ainda. Toque em \"Nova regra\" para começar.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            items(rules, key = { it.id }) { r ->
                CartaoRegra(
                    r,
                    aoLigar = { v -> Store.upsertRule(r.copy(enabled = v)) },
                    aoAbrir = { novo = false; editando = r }
                )
            }
        }

        ExtendedFloatingActionButton(
            onClick = { escolhendo = true },
            icon = { Icon(Icons.Filled.Add, contentDescription = null) },
            text = { Text("Nova regra") },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        )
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
                                        value = if (t == RuleType.LINE) "FIXO" else "",
                                        action = Action.BLOCK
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
private fun CartaoRegra(r: Rule, aoLigar: (Boolean) -> Unit, aoAbrir: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val cor = r.action.cor(cs)
    AppCard(onClick = aoAbrir) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(cor.copy(alpha = if (r.enabled) 0.16f else 0.07f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    r.type.icone(),
                    contentDescription = null,
                    tint = if (r.enabled) cor else cs.outline,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    r.name,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (r.enabled) cs.onSurface else cs.onSurfaceVariant
                )
                Text(
                    r.resumo(),
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        r.action.titulo,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = cor
                    )
                    Text(
                        "  ·  ${r.hits} ${if (r.hits == 1) "ocorrência" else "ocorrências"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Switch(checked = r.enabled, onCheckedChange = aoLigar)
        }
    }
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
    var erro by remember(inicial.id) { mutableStateOf<String?>(null) }

    val tipo = inicial.type

    fun validar(): String? = when (tipo) {
        RuleType.DDD ->
            if (valor.filter { it.isDigit() }.length < 2) "Informe ao menos um DDD (ex.: 11, 21)." else null
        RuleType.PREFIX ->
            if (valor.filter { it.isDigit() }.length < 2) "Informe o início do número (ex.: 11 99123)." else null
        RuleType.EXACT ->
            if (valor.filter { it.isDigit() }.length < 8) "Informe o número completo." else null
        RuleType.SAME_AS_MINE ->
            if (valor.filter { it.isDigit() }.length < 8) "Informe o seu número." else null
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
                            count = qtd,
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
