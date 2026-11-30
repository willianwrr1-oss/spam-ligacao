package com.willian.escudo.ui

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.matchParentSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.willian.escudo.data.ContactsRepo
import com.willian.escudo.data.ContactsRepo.Rotulado
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val TIPOS_FONE = listOf(2 to "Celular", 1 to "Casa", 3 to "Trabalho", 12 to "Principal", 7 to "Outro")
private val TIPOS_EMAIL = listOf(1 to "Casa", 2 to "Trabalho", 3 to "Outro", 4 to "Celular")
private val TIPOS_END = listOf(1 to "Casa", 2 to "Trabalho", 3 to "Outro")

/** Tela cheia de edição de contato dentro do app (nome, telefones, e-mails, endereços, sites, aniversário, notas, favorito, toque). */
@Composable
fun EditarContatoDialog(
    contato: ContactsRepo.Contato,
    aoFechar: () -> Unit,
    aoSalvo: () -> Unit
) {
    val ctx = LocalContext.current
    val estado by produceState<Pair<Boolean, ContactsRepo.ContatoCompleto?>>(Pair(false, null), contato.id) {
        value = Pair(true, withContext(Dispatchers.IO) { ContactsRepo.carregar(ctx, contato.id) })
    }
    val completo = estado.second

    // Sem cadastro editável (ex.: contato só de mensageiro): abre o editor do sistema.
    LaunchedEffect(estado.first, completo) {
        if (estado.first && completo == null) {
            editarContato(ctx, contato.id, contato.lookup)
            aoFechar()
        }
    }

    if (completo == null) {
        if (!estado.first) {
            Dialog(
                onDismissRequest = aoFechar,
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }
        }
        return
    }
    Formulario(completo, aoFechar, aoSalvo)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Formulario(
    c: ContactsRepo.ContatoCompleto,
    aoFechar: () -> Unit,
    aoSalvo: () -> Unit
) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()

    var prefixo by remember { mutableStateOf(c.prefixo) }
    var nome by remember { mutableStateOf(c.nome) }
    var meio by remember { mutableStateOf(c.meio) }
    var sobrenome by remember { mutableStateOf(c.sobrenome) }
    var sufixo by remember { mutableStateOf(c.sufixo) }
    var apelido by remember { mutableStateOf(c.apelido) }
    var empresa by remember { mutableStateOf(c.empresa) }
    var cargo by remember { mutableStateOf(c.cargo) }
    var nota by remember { mutableStateOf(c.nota) }
    var aniversario by remember { mutableStateOf(c.aniversario) }
    var favorito by remember { mutableStateOf(c.favorito) }
    var toque by remember { mutableStateOf(c.toque) }
    val telefones = remember {
        mutableStateListOf<Rotulado>().also { l ->
            l.addAll(c.telefones.ifEmpty { listOf(Rotulado("", 2)) })
        }
    }
    val emails = remember { mutableStateListOf<Rotulado>().also { it.addAll(c.emails) } }
    val enderecos = remember { mutableStateListOf<Rotulado>().also { it.addAll(c.enderecos) } }
    val sites = remember { mutableStateListOf<Rotulado>().also { it.addAll(c.sites) } }

    var verPrefixo by remember { mutableStateOf(c.prefixo.isNotBlank()) }
    var verMeio by remember { mutableStateOf(c.meio.isNotBlank()) }
    var verSufixo by remember { mutableStateOf(c.sufixo.isNotBlank()) }
    var verApelido by remember { mutableStateOf(c.apelido.isNotBlank()) }
    var verEmpresa by remember { mutableStateOf(c.empresa.isNotBlank() || c.cargo.isNotBlank()) }
    var verAniversario by remember { mutableStateOf(c.aniversario.isNotBlank()) }
    var verNotas by remember { mutableStateOf(c.nota.isNotBlank()) }
    var verToque by remember { mutableStateOf(c.toque != null) }

    var erro by remember { mutableStateOf<String?>(null) }
    var descartar by remember { mutableStateOf(false) }
    var excluindo by remember { mutableStateOf(false) }
    var salvando by remember { mutableStateOf(false) }

    fun montar(): ContactsRepo.ContatoCompleto = c.copy(
        prefixo = prefixo.trim(), nome = nome.trim(), meio = meio.trim(),
        sobrenome = sobrenome.trim(), sufixo = sufixo.trim(),
        apelido = apelido.trim(), empresa = empresa.trim(), cargo = cargo.trim(),
        nota = nota.trim(), aniversario = aniversario.trim(),
        telefones = telefones.filter { it.valor.isNotBlank() }.map { it.copy(valor = it.valor.trim()) },
        emails = emails.filter { it.valor.isNotBlank() }.map { it.copy(valor = it.valor.trim()) },
        enderecos = enderecos.filter { it.valor.isNotBlank() }.map { it.copy(valor = it.valor.trim()) },
        sites = sites.filter { it.valor.isNotBlank() }.map { it.copy(valor = it.valor.trim()) },
        favorito = favorito, toque = toque
    )

    val mudou = montar() != c

    fun tentarFechar() {
        if (mudou) descartar = true else aoFechar()
    }

    fun salvar() {
        val novo = montar()
        if (novo.nome.isBlank() && novo.sobrenome.isBlank() && novo.empresa.isBlank()) {
            erro = "Informe ao menos o nome ou a empresa."
            return
        }
        if (novo.aniversario.isNotBlank() && !ContactsRepo.dataValida(novo.aniversario)) {
            erro = "Aniversário: use dd/mm/aaaa ou dd/mm."
            return
        }
        erro = null
        salvando = true
        scope.launch {
            val ok = withContext(Dispatchers.IO) { ContactsRepo.salvarCompleto(ctx, c, novo) }
            salvando = false
            if (ok) {
                Toast.makeText(ctx, "Contato salvo", Toast.LENGTH_SHORT).show()
                aoSalvo()
                aoFechar()
            } else {
                erro = "Não foi possível salvar. Confira a permissão de contatos."
            }
        }
    }

    val seletorToque = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK) {
            @Suppress("DEPRECATION")
            val u = r.data?.getParcelableExtra<Uri>(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            toque = u?.toString()
        }
    }

    fun nomeDoToque(): String {
        val t = toque ?: return "Padrão do sistema"
        return try {
            RingtoneManager.getRingtone(ctx, Uri.parse(t))?.getTitle(ctx) ?: "Personalizado"
        } catch (e: Exception) {
            "Personalizado"
        }
    }

    Dialog(
        onDismissRequest = { tentarFechar() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(Modifier.fillMaxSize(), color = cs.background) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { tentarFechar() }) {
                        Icon(Icons.Filled.Close, contentDescription = "Fechar")
                    }
                    Text(
                        "Editar contato",
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = { favorito = !favorito }) {
                        Icon(
                            if (favorito) Icons.Filled.Star else Icons.Filled.StarBorder,
                            contentDescription = "Favorito",
                            tint = if (favorito) Ambar else cs.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { salvar() },
                        enabled = !salvando,
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text(if (salvando) "Salvando…" else "Salvar", fontWeight = FontWeight.Bold)
                    }
                }

                Column(
                    Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        val ini = (nome.firstOrNull() ?: sobrenome.firstOrNull() ?: '#').uppercaseChar()
                        Box(
                            Modifier
                                .size(84.dp)
                                .clip(CircleShape)
                                .background(cs.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                if (ini.isLetter()) ini.toString() else "#",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = cs.onPrimaryContainer
                            )
                        }
                    }
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Row(
                            Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(cs.surfaceContainerHigh)
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Salvo em ${c.conta}",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                    if (c.outrosCadastros > 0) {
                        Text(
                            "Este contato tem mais ${c.outrosCadastros} cadastro(s) unido(s) (outra conta ou cópia). " +
                                "Aqui você edita o cadastro da conta acima.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }

                    Spacer(Modifier.height(4.dp))
                    Campo(nome, { nome = it }, "Nome")
                    Campo(sobrenome, { sobrenome = it }, "Sobrenome")
                    if (verPrefixo) Campo(prefixo, { prefixo = it }, "Prefixo (Dr., Sra....)")
                    if (verMeio) Campo(meio, { meio = it }, "Nome do meio")
                    if (verSufixo) Campo(sufixo, { sufixo = it }, "Sufixo (Jr., Filho...)")
                    if (verApelido) Campo(apelido, { apelido = it }, "Apelido")
                    telefones.forEachIndexed { i, t ->
                        LinhaRotulada(
                            t, "Telefone", TIPOS_FONE, KeyboardType.Phone,
                            { telefones[i] = it }, { telefones.removeAt(i) }, telefones.size > 1
                        )
                    }
                    BotaoAdicionar("Adicionar telefone") { telefones.add(Rotulado("", 2)) }

                    if (verEmpresa) {
                        Campo(empresa, { empresa = it }, "Empresa")
                        Campo(cargo, { cargo = it }, "Cargo")
                    }
                    if (emails.isNotEmpty()) {
                        emails.forEachIndexed { i, t ->
                            LinhaRotulada(
                                t, "E-mail", TIPOS_EMAIL, KeyboardType.Email,
                                { emails[i] = it }, { emails.removeAt(i) }
                            )
                        }
                        BotaoAdicionar("Adicionar e-mail") { emails.add(Rotulado("", 1)) }
                    }
                    if (enderecos.isNotEmpty()) {
                        enderecos.forEachIndexed { i, t ->
                            LinhaRotulada(
                                t, "Endereço", TIPOS_END, KeyboardType.Text,
                                { enderecos[i] = it }, { enderecos.removeAt(i) }
                            )
                        }
                        BotaoAdicionar("Adicionar endereço") { enderecos.add(Rotulado("", 1)) }
                    }
                    if (sites.isNotEmpty()) {
                        sites.forEachIndexed { i, t ->
                            LinhaRotulada(
                                t, "Site", emptyList(), KeyboardType.Uri,
                                { sites[i] = it }, { sites.removeAt(i) }
                            )
                        }
                        BotaoAdicionar("Adicionar site") { sites.add(Rotulado("", 1)) }
                    }
                    if (verAniversario) {
                        Campo(aniversario, { aniversario = it }, "dd/mm/aaaa ou dd/mm", KeyboardType.Number)
                    }
                    if (verNotas) {
                        OutlinedTextField(
                            value = nota,
                            onValueChange = { nota = it },
                            label = { Text("Notas") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (verToque) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("Toque personalizado", fontWeight = FontWeight.Medium)
                                Text(
                                    nomeDoToque(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = {
                                val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
                                    .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_RINGTONE)
                                    .putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Toque deste contato")
                                    .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                                    .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                                toque?.let { t -> intent.putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, Uri.parse(t)) }
                                try {
                                    seletorToque.launch(intent)
                                } catch (e: Exception) {
                                    Toast.makeText(ctx, "Seletor de toques indisponível", Toast.LENGTH_SHORT).show()
                                }
                            }) { Text("Escolher") }
                            if (toque != null) {
                                TextButton(onClick = { toque = null }) { Text("Padrão") }
                            }
                        }
                    }

                    val faltam = !verPrefixo || !verMeio || !verSufixo || !verApelido || !verEmpresa || emails.isEmpty() || enderecos.isEmpty() ||
                        sites.isEmpty() || !verAniversario || !verNotas || !verToque
                    if (faltam) {
                        Text(
                            "Adicionar campo",
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (!verEmpresa) Chip("+ Empresa", false, { verEmpresa = true })
                            if (emails.isEmpty()) Chip("+ E-mail", false, { emails.add(Rotulado("", 1)) })
                            if (enderecos.isEmpty()) Chip("+ Endereço", false, { enderecos.add(Rotulado("", 1)) })
                            if (sites.isEmpty()) Chip("+ Site", false, { sites.add(Rotulado("", 1)) })
                            if (!verAniversario) Chip("+ Aniversário", false, { verAniversario = true })
                            if (!verNotas) Chip("+ Notas", false, { verNotas = true })
                            if (!verApelido) Chip("+ Apelido", false, { verApelido = true })
                            if (!verMeio) Chip("+ Nome do meio", false, { verMeio = true })
                            if (!verPrefixo) Chip("+ Prefixo", false, { verPrefixo = true })
                            if (!verSufixo) Chip("+ Sufixo", false, { verSufixo = true })
                            if (!verToque) Chip("+ Toque", false, { verToque = true })
                        }
                    }

                    if (erro != null) {
                        Text(erro ?: "", color = cs.error, style = MaterialTheme.typography.bodySmall)
                    }

                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { excluindo = true }) {
                        Text("Excluir contato", color = cs.error)
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }

    if (descartar) {
        AlertDialog(
            onDismissRequest = { descartar = false },
            title = { Text("Descartar alterações?") },
            text = { Text("As mudanças feitas neste contato não serão salvas.") },
            confirmButton = {
                TextButton(onClick = { descartar = false; aoFechar() }) {
                    Text("Descartar", color = cs.error)
                }
            },
            dismissButton = { TextButton(onClick = { descartar = false }) { Text("Continuar editando") } }
        )
    }

    if (excluindo) {
        AlertDialog(
            onDismissRequest = { excluindo = false },
            title = { Text("Excluir este contato?") },
            text = { Text("O contato some da agenda e da conta em que está salvo.") },
            confirmButton = {
                TextButton(onClick = {
                    excluindo = false
                    ContactsRepo.excluir(ctx, c.lookup)
                    aoSalvo()
                    aoFechar()
                }) { Text("Excluir", color = cs.error) }
            },
            dismissButton = { TextButton(onClick = { excluindo = false }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun Secao(titulo: String) {
    Text(
        titulo,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 12.dp)
    )
}

@Composable
private fun Campo(
    valor: String,
    aoMudar: (String) -> Unit,
    rotulo: String,
    teclado: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = valor,
        onValueChange = aoMudar,
        label = { Text(rotulo) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = teclado),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun BotaoAdicionar(texto: String, aoClicar: () -> Unit) {
    TextButton(onClick = aoClicar) {
        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
        Text(texto)
    }
}

@Composable
private fun LinhaRotulada(
    item: Rotulado,
    rotulo: String,
    tipos: List<Pair<Int, String>>,
    teclado: KeyboardType,
    aoMudar: (Rotulado) -> Unit,
    aoRemover: () -> Unit,
    podeRemover: Boolean = true
) {
    var menu by remember { mutableStateOf(false) }
    val nomeTipo = if (tipos.isEmpty()) "" else if (item.tipo == 0 && item.rotulo.isNotBlank()) {
        item.rotulo
    } else {
        tipos.firstOrNull { it.first == item.tipo }?.second ?: "Outro"
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = item.valor,
            onValueChange = { aoMudar(item.copy(valor = it)) },
            label = { Text(rotulo) },
            singleLine = rotulo != "Endereço",
            keyboardOptions = KeyboardOptions(keyboardType = teclado),
            modifier = Modifier.weight(1f)
        )
        if (tipos.isNotEmpty()) {
            Box(Modifier.width(124.dp)) {
                OutlinedTextField(
                    value = nomeTipo,
                    onValueChange = {},
                    readOnly = true,
                    singleLine = true,
                    label = { Text("Tipo") },
                    trailingIcon = { Icon(Icons.Filled.ArrowDropDown, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth()
                )
                Box(Modifier.matchParentSize().clickable { menu = true })
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    tipos.forEach { (id, nome) ->
                        DropdownMenuItem(
                            text = { Text(nome) },
                            onClick = {
                                aoMudar(item.copy(tipo = id, rotulo = ""))
                                menu = false
                            }
                        )
                    }
                }
            }
        }
        if (podeRemover) {
            IconButton(onClick = aoRemover) {
                Icon(Icons.Filled.Close, contentDescription = "Remover")
            }
        }
    }
}
