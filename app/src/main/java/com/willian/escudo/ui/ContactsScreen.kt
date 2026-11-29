package com.willian.escudo.ui

import android.Manifest
import android.content.Intent
import android.provider.ContactsContract
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.willian.escudo.data.ContactsRepo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun ContactsScreen(tick: Int) {
    val ctx = LocalContext.current
    var recarga by remember { mutableStateOf(0) }
    var temLer by remember(tick) { mutableStateOf(temPermissao(ctx, Manifest.permission.READ_CONTACTS)) }
    val permissao = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        temLer = temPermissao(ctx, Manifest.permission.READ_CONTACTS)
        recarga++
    }

    var contatos by remember { mutableStateOf<List<ContactsRepo.Contato>>(emptyList()) }
    LaunchedEffect(tick, temLer, recarga) {
        if (temLer) contatos = withContext(Dispatchers.IO) { ContactsRepo.listar(ctx) }
    }

    var busca by remember { mutableStateOf("") }
    var aberto by remember { mutableStateOf<ContactsRepo.Contato?>(null) }
    var excluindo by remember { mutableStateOf<ContactsRepo.Contato?>(null) }
    var novo by remember { mutableStateOf(false) }

    val filtrados = remember(contatos, busca) {
        if (busca.isBlank()) contatos else contatos.filter { it.nome.contains(busca, ignoreCase = true) }
    }
    val itens: List<Any> = remember(filtrados) {
        val l = ArrayList<Any>()
        var atual = ' '
        filtrados.forEach { c ->
            val ini = c.nome.firstOrNull()?.uppercaseChar() ?: '#'
            val letra = if (ini.isLetter()) ini else '#'
            if (letra != atual) {
                l.add(letra)
                atual = letra
            }
            l.add(c)
        }
        l
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp)
    ) {
        item {
            ScreenHeader("Contatos", if (temLer) "${contatos.size} com telefone" else null) {
                IconButton(onClick = { novo = true }) {
                    Icon(Icons.Filled.PersonAdd, contentDescription = "Novo contato")
                }
            }
        }

        if (!temLer) {
            item {
                AppCard {
                    Text("Permita o acesso à agenda para ver e salvar contatos.")
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = {
                        permissao.launch(
                            arrayOf(
                                Manifest.permission.READ_CONTACTS,
                                Manifest.permission.WRITE_CONTACTS
                            )
                        )
                    }) { Text("Permitir") }
                }
            }
        } else {
            item {
                OutlinedTextField(
                    value = busca,
                    onValueChange = { busca = it },
                    label = { Text("Buscar contato") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                )
            }
            items(itens) { item ->
                if (item is Char) {
                    Text(
                        item.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 8.dp, top = 12.dp, bottom = 4.dp)
                    )
                } else if (item is ContactsRepo.Contato) {
                    LinhaContato(item) { aberto = item }
                }
            }
        }
    }

    if (novo) {
        NovoContatoDialog(
            numeroInicial = "",
            aoFechar = { novo = false },
            aoSalvo = { recarga++ }
        )
    }

    aberto?.let { c ->
        val numeros by produceState(emptyList<ContactsRepo.Numero>(), c.id) {
            value = withContext(Dispatchers.IO) { ContactsRepo.numeros(ctx, c.id) }
        }
        AlertDialog(
            onDismissRequest = { aberto = null },
            title = { Text(c.nome) },
            text = {
                Column {
                    numeros.forEach { n ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(n.numero, fontWeight = FontWeight.Medium)
                                Text(
                                    n.tipo,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { abrirMensagem(ctx, n.numero) }) {
                                Icon(Icons.Filled.Message, contentDescription = "Mensagem")
                            }
                            IconButton(onClick = {
                                ligar(ctx, limparNumero(n.numero))
                                aberto = null
                            }) {
                                Icon(Icons.Filled.Call, contentDescription = "Ligar", tint = Verde)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { aberto = null }) { Text("Fechar") } },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        try {
                            val uri = ContactsContract.Contacts.getLookupUri(c.id, c.lookup)
                            ctx.startActivity(
                                Intent(Intent.ACTION_EDIT)
                                    .setDataAndType(uri, ContactsContract.Contacts.CONTENT_ITEM_TYPE)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        } catch (e: Exception) {
                            Toast.makeText(ctx, "Não foi possível abrir o editor", Toast.LENGTH_SHORT).show()
                        }
                        aberto = null
                    }) { Text("Editar") }
                    TextButton(onClick = { excluindo = c; aberto = null }) {
                        Text("Excluir", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        )
    }

    excluindo?.let { c ->
        AlertDialog(
            onDismissRequest = { excluindo = null },
            title = { Text("Excluir ${c.nome}?") },
            text = { Text("O contato some da agenda e da conta em que está salvo.") },
            confirmButton = {
                TextButton(onClick = {
                    ContactsRepo.excluir(ctx, c.lookup)
                    excluindo = null
                    recarga++
                }) { Text("Excluir", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { excluindo = null }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun LinhaContato(c: ContactsRepo.Contato, aoClicar: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = aoClicar)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(cs.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(
                (c.nome.firstOrNull()?.uppercaseChar() ?: '#').toString(),
                fontWeight = FontWeight.Bold,
                color = cs.onPrimaryContainer
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            c.nome,
            Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyLarge
        )
        if (c.favorito) {
            Icon(Icons.Filled.Star, contentDescription = "Favorito", tint = Ambar, modifier = Modifier.size(18.dp))
        }
    }
}

/** Cadastro de contato novo; pode salvar na conta Google (sincroniza com o Gmail) ou só no aparelho. */
@Composable
fun NovoContatoDialog(numeroInicial: String, aoFechar: () -> Unit, aoSalvo: () -> Unit) {
    val ctx = LocalContext.current
    val contas = remember {
        if (temPermissao(ctx, Manifest.permission.READ_CONTACTS)) ContactsRepo.contasGoogle(ctx) else emptyList()
    }
    var nome by remember { mutableStateOf("") }
    var telefone by remember { mutableStateOf(numeroInicial) }
    var escolha by remember { mutableStateOf(if (contas.isNotEmpty()) 0 else -1) }
    var erro by remember { mutableStateOf<String?>(null) }

    fun gravar() {
        val ok = ContactsRepo.salvar(ctx, nome.trim(), limparNumero(telefone), contas.getOrNull(escolha))
        if (ok) {
            Toast.makeText(ctx, "Contato salvo", Toast.LENGTH_SHORT).show()
            aoSalvo()
            aoFechar()
        } else {
            erro = "Não foi possível salvar. Confira a permissão de contatos."
        }
    }

    val permissao = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r ->
        if (temPermissao(ctx, Manifest.permission.WRITE_CONTACTS)) gravar()
        else erro = "Sem permissão para gravar contatos."
    }

    AlertDialog(
        onDismissRequest = aoFechar,
        title = { Text("Novo contato") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = nome, onValueChange = { nome = it },
                    label = { Text("Nome") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = telefone, onValueChange = { telefone = it },
                    label = { Text("Telefone") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Salvar em", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    contas.forEachIndexed { i, c ->
                        Chip(c.nome, escolha == i, { escolha = i })
                    }
                    Chip("Só neste aparelho", escolha == -1, { escolha = -1 })
                }
                if (contas.isNotEmpty() && escolha >= 0) {
                    Text(
                        "Fica na conta Google e aparece também no Gmail e em Contatos Google.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (erro != null) {
                    Text(erro ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (nome.isBlank() || limparNumero(telefone).length < 3) {
                    erro = "Informe o nome e o telefone."
                } else if (temPermissao(ctx, Manifest.permission.WRITE_CONTACTS)) {
                    gravar()
                } else {
                    permissao.launch(
                        arrayOf(Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS)
                    )
                }
            }) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = aoFechar) { Text("Cancelar") } }
    )
}
