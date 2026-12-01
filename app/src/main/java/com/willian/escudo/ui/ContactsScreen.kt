package com.willian.escudo.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.provider.ContactsContract
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.OutlinedButton
import com.willian.escudo.data.SimRepo
import com.willian.escudo.data.Store
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.willian.escudo.data.ContactsRepo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
fun ContactsScreen(tick: Int, aoEditarNumero: (String) -> Unit) {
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
    var editando by remember { mutableStateOf<ContactsRepo.Contato?>(null) }
    var novo by remember { mutableStateOf(false) }
    var filtro by remember { mutableStateOf(0) }
    var buscaAberta by remember { mutableStateOf(false) }
    var expandido by remember { mutableStateOf<Long?>(null) }
    val zapOk = remember { temWhatsApp(ctx) }
    var iConta by remember { mutableStateOf(0) }
    var confirmaCopia by remember { mutableStateOf(false) }
    var copiando by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var menu by remember { mutableStateOf(false) }
    var dialogoConta by remember { mutableStateOf(false) }
    var pedido by remember { mutableStateOf<PedidoLigacao?>(null) }
    val chips = remember(tick) { SimRepo.listar(ctx) }
    val pedir: (ContactsRepo.Contato, SimRepo.Chip?) -> Unit = { c, chip ->
        scope.launch {
            val ns = withContext(Dispatchers.IO) { ContactsRepo.numeros(ctx, c.id) }
            if (ns.isEmpty()) Toast.makeText(ctx, "Esse contato não tem número", Toast.LENGTH_SHORT).show()
            else pedido = PedidoLigacao(c, chip, ns)
        }
    }
    val contas = remember(tick, temLer, recarga) {
        if (temLer) ContactsRepo.contasGoogle(ctx) else emptyList()
    }
    val contaGoogle = contas.getOrNull(iConta) ?: contas.firstOrNull()
    val foraDoGoogle = remember(contatos) { contatos.count { it.origem != ContactsRepo.Origem.GOOGLE } }

    val filtrados = remember(contatos, busca, filtro) {
        contatos.filter { c ->
            (busca.isBlank() || c.nome.contains(busca, ignoreCase = true)) &&
                when (filtro) {
                    1 -> c.origem == ContactsRepo.Origem.GOOGLE
                    2 -> c.origem != ContactsRepo.Origem.GOOGLE
                    3 -> c.favorito
                    else -> true
                }
        }
    }
    val itens: List<Any> = remember(filtrados) {
        val l = ArrayList<Any>()
        fun letraDe(c: ContactsRepo.Contato): Char {
            val ini = c.nome.firstOrNull()?.uppercaseChar() ?: '#'
            return if (ini.isLetter()) ini else '#'
        }
        val (comLetra, outros) = filtrados.partition { letraDe(it) != '#' }
        var atual = ' '
        comLetra.forEach { c ->
            val letra = letraDe(c)
            if (letra != atual) {
                l.add(letra)
                atual = letra
            }
            l.add(c)
        }
        if (outros.isNotEmpty()) {
            l.add('#')
            outros.forEach { l.add(it) }
        }
        l
    }

    Box(Modifier.fillMaxSize()) {
    LazyColumn(
        Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp)
    ) {
        item {
            ScreenHeader("Contatos", if (temLer) "${contatos.size} com telefone" else null) {
                if (temLer) {
                    IconButton(onClick = {
                        buscaAberta = !buscaAberta
                        if (!buscaAberta) busca = ""
                    }) {
                        Icon(Icons.Filled.Search, contentDescription = "Buscar")
                    }
                    IconButton(onClick = { novo = true }) {
                        Icon(Icons.Filled.PersonAdd, contentDescription = "Novo contato")
                    }
                    Box {
                        IconButton(onClick = { menu = true }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "Mais opções")
                        }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(
                                text = { Text("Conta Google e backup") },
                                onClick = { menu = false; dialogoConta = true }
                            )
                            DropdownMenuItem(
                                text = { Text("Sincronizar agora") },
                                onClick = {
                                    menu = false
                                    if (contaGoogle != null) {
                                        ContactsRepo.sincronizarAgora(contaGoogle)
                                        Toast.makeText(ctx, "Sincronização solicitada", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(ctx, "Nenhuma conta Google neste aparelho", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Atualizar lista") },
                                onClick = { menu = false; recarga++ }
                            )
                        }
                    }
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
                val sincOk = remember(tick, recarga, contaGoogle) { contaGoogle?.let { ContactsRepo.sincLigada(it) } }
                val aviso = when {
                    contas.isEmpty() -> "Sem conta Google no aparelho. Toque para configurar."
                    sincOk == false -> "Sincronização desligada. Toque para resolver."
                    foraDoGoogle > 0 -> "$foraDoGoogle contatos sem cópia no Google. Toque para copiar."
                    else -> null
                }
                if (aviso != null) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable { dialogoConta = true }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = Ambar, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(aviso, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            if (buscaAberta) item {
                OutlinedTextField(
                    value = busca,
                    onValueChange = { busca = it },
                    placeholder = { Text("Buscar contato") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    shape = RoundedCornerShape(28.dp),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                )
            }
            item {
                val cs = MaterialTheme.colorScheme
                val rotulos = listOf("Todos", "Favoritos", "No Google", "Fora ($foraDoGoogle)")
                val ordem = listOf(0, 3, 1, 2)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(cs.surfaceContainerHigh)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    rotulos.forEachIndexed { i, r ->
                        val sel = filtro == ordem[i]
                        Box(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(11.dp))
                                .background(if (sel) cs.surface else androidx.compose.ui.graphics.Color.Transparent)
                                .clickable { filtro = ordem[i]; expandido = null }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                r,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                                color = if (sel) cs.onSurface else cs.onSurfaceVariant
                            )
                        }
                    }
                }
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
                    CartaoContato(
                        c = item,
                        chips = chips,
                        zapOk = zapOk,
                        expandido = expandido == item.id,
                        aoAlternar = { expandido = if (expandido == item.id) null else item.id },
                        aoDetalhes = { aberto = item },
                        aoLigar = { ch -> pedir(item, ch) }
                    )
                }
            }
        }
    }
    BarraRolagem(listState, itens)
    }

    if (dialogoConta) {
        AlertDialog(
            onDismissRequest = { dialogoConta = false },
            title = { Text("Conta Google e backup") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    CartaoBackup(
                        contas = contas,
                        iConta = iConta,
                        aoEscolherConta = { iConta = it },
                        foraDoGoogle = foraDoGoogle,
                        copiando = copiando,
                        tick = tick,
                        recarga = recarga,
                        aoCopiar = {
                            dialogoConta = false
                            if (temPermissao(ctx, Manifest.permission.WRITE_CONTACTS)) confirmaCopia = true
                            else permissao.launch(
                                arrayOf(Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS)
                            )
                        }
                    )
                }
            },
            confirmButton = { TextButton(onClick = { dialogoConta = false }) { Text("Fechar") } }
        )
    }

    pedido?.let { p ->
        AlertDialog(
            onDismissRequest = { pedido = null },
            title = { Text("Ligar para ${p.contato.nome}?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    p.numeros.forEach { n ->
                        Column {
                            Text(n.numero, fontWeight = FontWeight.Medium)
                            Text(
                                n.tipo,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(6.dp))
                            val opcoes: List<SimRepo.Chip?> = when {
                                p.chip != null -> listOf(p.chip)
                                chips.size >= 2 -> chips
                                else -> listOf(null)
                            }
                            opcoes.forEach { ch ->
                                Button(
                                    onClick = {
                                        ligarCom(ctx, limparNumero(n.numero), ch?.handle)
                                        pedido = null
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(if (ch != null) "Ligar direto · ${ch.nome}" else "Ligar direto")
                                }
                                Spacer(Modifier.height(6.dp))
                            }
                            OutlinedButton(
                                onClick = {
                                    p.chip?.let { ch -> Store.updateSettings { st -> st.copy(simEscolhido = ch.chave) } }
                                    aoEditarNumero(numeroParaTeclado(n.numero))
                                    pedido = null
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Editar número antes de ligar")
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { pedido = null }) { Text("Cancelar") } }
        )
    }

    if (confirmaCopia && contaGoogle != null) {
        AlertDialog(
            onDismissRequest = { confirmaCopia = false },
            title = { Text("Copiar para o Google?") },
            text = {
                Text(
                    "$foraDoGoogle contatos serão copiados para ${contaGoogle.nome}. " +
                        "Os originais continuam no aparelho (o Android junta os repetidos na lista) " +
                        "e o Google passa a guardar o backup. Pode levar alguns segundos."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmaCopia = false
                    copiando = true
                    val ids = contatos.filter { c -> c.origem != ContactsRepo.Origem.GOOGLE }.map { c -> c.id }
                    scope.launch {
                        val n = withContext(Dispatchers.IO) { ContactsRepo.copiarParaGoogle(ctx, ids, contaGoogle) }
                        copiando = false
                        ContactsRepo.ativarSinc(contaGoogle)
                        ContactsRepo.sincronizarAgora(contaGoogle)
                        Toast.makeText(ctx, "$n contatos copiados para o Google", Toast.LENGTH_LONG).show()
                        recarga++
                    }
                }) { Text("Copiar") }
            },
            dismissButton = { TextButton(onClick = { confirmaCopia = false }) { Text("Cancelar") } }
        )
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
        val cs = MaterialTheme.colorScheme
        var escolha by remember(c.id) { mutableStateOf(0) }
        val zapOk = remember { temWhatsApp(ctx) }
        val numeroEscolha = numeros.firstOrNull()?.numero
        if (escolha != 0 && numeroEscolha != null) {
            AlertDialog(
                onDismissRequest = { escolha = 0 },
                title = { Text(if (escolha == 1) "Enviar mensagem" else "WhatsApp") },
                text = {
                    Column {
                        Text(c.nome + " · " + numeroEscolha, color = cs.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        if (escolha == 1) {
                            TextButton(onClick = { escolha = 0; abrirMensagem(ctx, numeroEscolha) }) { Text("SMS") }
                            TextButton(onClick = { escolha = 0; abrirConversaZap(ctx, numeroEscolha) }) { Text("WhatsApp") }
                        } else {
                            TextButton(onClick = { escolha = 0; abrirConversaZap(ctx, numeroEscolha) }) { Text("Abrir conversa") }
                            TextButton(onClick = { escolha = 0; chamarPeloZap(ctx, c.id, numeroEscolha, false) }) { Text("Chamada de voz") }
                            TextButton(onClick = { escolha = 0; chamarPeloZap(ctx, c.id, numeroEscolha, true) }) { Text("Chamada de vídeo") }
                        }
                    }
                },
                confirmButton = {},
                dismissButton = { TextButton(onClick = { escolha = 0 }) { Text("Cancelar") } }
            )
        }
        Dialog(
            onDismissRequest = { aberto = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(Modifier.fillMaxSize(), color = cs.background) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { aberto = null }) {
                            Icon(Icons.Filled.Close, contentDescription = "Fechar")
                        }
                        Spacer(Modifier.weight(1f))
                        if (c.favorito) {
                            Icon(
                                Icons.Filled.Star, contentDescription = "Favorito", tint = Ambar,
                                modifier = Modifier.padding(end = 16.dp)
                            )
                        }
                    }
                    Column(
                        Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AvatarContato(c, 96)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            c.nome,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Text(
                            if (c.origem == ContactsRepo.Origem.GOOGLE) "Salvo no Google"
                            else c.rotuloOrigem.ifBlank { "Salvo no aparelho" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant
                        )
                        Spacer(Modifier.height(20.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            if (chips.size >= 2) {
                                chips.take(2).forEachIndexed { i, ch ->
                                    AcaoCircular(Icons.Filled.Call, ch.nome, if (i == 0) Verde else cs.primary) {
                                        if (numeros.isNotEmpty()) pedido = PedidoLigacao(c, ch, numeros)
                                    }
                                }
                            } else {
                                AcaoCircular(Icons.Filled.Call, "Ligar", Verde) {
                                    if (numeros.isNotEmpty()) pedido = PedidoLigacao(c, null, numeros)
                                }
                            }
                            AcaoCircular(Icons.Filled.Message, "Mensagem", cs.onSurfaceVariant) {
                                if (numeros.isEmpty()) return@AcaoCircular
                                if (zapOk) escolha = 1 else abrirMensagem(ctx, numeros.first().numero)
                            }
                            if (zapOk) {
                                AcaoCircular(Icons.Filled.Chat, "WhatsApp", androidx.compose.ui.graphics.Color(0xFF25D366)) {
                                    if (numeros.isNotEmpty()) escolha = 2
                                }
                            }
                            AcaoCircular(Icons.Filled.Edit, "Editar", cs.onSurfaceVariant) {
                                editando = c
                                aberto = null
                            }
                        }
                        Spacer(Modifier.height(20.dp))
                        AppCard(Modifier.fillMaxWidth()) {
                            Text(
                                "Telefones",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = cs.primary
                            )
                            numeros.forEach { n ->
                                Row(
                                    Modifier.fillMaxWidth().padding(top = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(n.numero, fontWeight = FontWeight.Medium)
                                        Text(
                                            n.tipo,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cs.onSurfaceVariant
                                        )
                                    }
                                    if (chips.size >= 2) {
                                        chips.take(2).forEachIndexed { i, ch ->
                                            if (i > 0) Spacer(Modifier.width(8.dp))
                                            BotaoChipRapido(
                                                if (ch.slot > 0) ch.slot else i + 1,
                                                if (i == 0) Verde else cs.primary
                                            ) { pedido = PedidoLigacao(c, ch, listOf(n)) }
                                        }
                                    } else {
                                        IconButton(onClick = { pedido = PedidoLigacao(c, null, listOf(n)) }) {
                                            Icon(Icons.Filled.Call, contentDescription = "Ligar", tint = Verde)
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        AppCard(Modifier.fillMaxWidth()) {
                            Text(
                                "Informações",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = cs.primary
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                if (c.origem == ContactsRepo.Origem.GOOGLE) "Salvo na conta Google"
                                else c.rotuloOrigem.ifBlank { "Salvo no aparelho" },
                                style = MaterialTheme.typography.bodyMedium
                            )
                            if (c.favorito) {
                                Text(
                                    "Está nos favoritos",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        TextButton(onClick = { excluindo = c; aberto = null }) {
                            Text("Excluir contato", color = cs.error)
                        }
                        Spacer(Modifier.height(24.dp))
                    }
                }
            }
        }
    }

    editando?.let { c ->
        EditarContatoDialog(
            contato = c,
            aoFechar = { editando = null },
            aoSalvo = { recarga++ }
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

private class PedidoLigacao(
    val contato: ContactsRepo.Contato,
    val chip: SimRepo.Chip?,
    val numeros: List<ContactsRepo.Numero>
)

@Composable
private fun AcaoCircular(
    icone: androidx.compose.ui.graphics.vector.ImageVector,
    rotulo: String,
    cor: androidx.compose.ui.graphics.Color,
    aoClicar: () -> Unit
) {
    Column(
        Modifier
            .width(72.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = aoClicar)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(cor.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icone, contentDescription = rotulo, tint = cor)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            rotulo,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun AvatarContato(c: ContactsRepo.Contato, tamanho: Int) {
    val cs = MaterialTheme.colorScheme
    val ini = c.nome.firstOrNull()?.uppercaseChar()
    Box(
        Modifier
            .size(tamanho.dp)
            .clip(CircleShape)
            .background(cs.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        if (ini != null && ini.isLetter()) {
            Text(
                ini.toString(),
                fontWeight = FontWeight.Bold,
                fontSize = (tamanho * 0.4f).sp,
                color = cs.onPrimaryContainer
            )
        } else {
            Icon(
                Icons.Filled.Person,
                contentDescription = null,
                tint = cs.onPrimaryContainer,
                modifier = Modifier.size((tamanho * 0.5f).dp)
            )
        }
    }
}

@Composable
private fun Favorito(c: ContactsRepo.Contato, aoClicar: () -> Unit) {
    Column(
        Modifier
            .width(64.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = aoClicar),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AvatarContato(c, 56)
        Spacer(Modifier.height(4.dp))
        Text(
            c.nome.substringBefore(' '),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun BotaoChipRapido(numero: Int, cor: androidx.compose.ui.graphics.Color, aoClicar: () -> Unit) {
    Box(
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(cor.copy(alpha = 0.16f))
            .clickable(onClick = aoClicar),
        contentAlignment = Alignment.Center
    ) {
        Text(numero.toString(), fontWeight = FontWeight.Bold, color = cor)
    }
}

@Composable
private fun PilulaAcao(
    texto: String?,
    icone: androidx.compose.ui.graphics.vector.ImageVector,
    cor: androidx.compose.ui.graphics.Color,
    aoClicar: () -> Unit
) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(cor.copy(alpha = 0.16f))
            .clickable(onClick = aoClicar)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icone, contentDescription = texto, tint = cor, modifier = Modifier.size(16.dp))
        if (texto != null) {
            Spacer(Modifier.width(6.dp))
            Text(texto, style = MaterialTheme.typography.labelLarge, color = cor)
        }
    }
}

@Composable
private fun CartaoContato(
    c: ContactsRepo.Contato,
    chips: List<SimRepo.Chip>,
    zapOk: Boolean,
    expandido: Boolean,
    aoAlternar: () -> Unit,
    aoDetalhes: () -> Unit,
    aoLigar: (SimRepo.Chip?) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val ctx = LocalContext.current
    val numeros by produceState(emptyList<ContactsRepo.Numero>(), c.id, expandido) {
        value = if (expandido) withContext(Dispatchers.IO) { ContactsRepo.numeros(ctx, c.id) } else emptyList()
    }
    val primeiro = numeros.firstOrNull()?.numero
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(cs.surfaceContainerLow)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = aoAlternar)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AvatarContato(c, 44)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    c.nome,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyLarge
                )
                val sub = when {
                    expandido && primeiro != null -> primeiro
                    c.origem != ContactsRepo.Origem.GOOGLE -> c.rotuloOrigem
                    else -> ""
                }
                if (sub.isNotBlank()) {
                    Text(
                        sub,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }
            if (c.favorito) {
                Icon(Icons.Filled.Star, contentDescription = "Favorito", tint = Ambar, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
            }
            Icon(
                if (expandido) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                tint = cs.onSurfaceVariant
            )
        }
        if (expandido) {
            Row(
                Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(start = 68.dp, end = 12.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (chips.size >= 2) {
                    chips.take(2).forEachIndexed { i, ch ->
                        PilulaAcao(
                            "Chip ${if (ch.slot > 0) ch.slot else i + 1}",
                            Icons.Filled.Call,
                            if (i == 0) Verde else cs.primary
                        ) { aoLigar(ch) }
                    }
                } else {
                    PilulaAcao("Ligar", Icons.Filled.Call, Verde) { aoLigar(null) }
                }
                if (zapOk && primeiro != null) {
                    PilulaAcao("WhatsApp", Icons.Filled.Chat, androidx.compose.ui.graphics.Color(0xFF25D366)) {
                        abrirConversaZap(ctx, primeiro)
                    }
                }
                if (primeiro != null) {
                    PilulaAcao("SMS", Icons.Filled.Message, cs.onSurfaceVariant) { abrirMensagem(ctx, primeiro) }
                }
                PilulaAcao("Detalhes", Icons.Filled.Info, cs.onSurfaceVariant, aoDetalhes)
            }
        }
    }
}

@Composable
private fun LinhaContato(
    c: ContactsRepo.Contato,
    chips: List<SimRepo.Chip>,
    aoClicar: () -> Unit,
    aoLigar: (SimRepo.Chip?) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = aoClicar)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AvatarContato(c, 44)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                c.nome,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyLarge
            )
            if (c.origem != ContactsRepo.Origem.GOOGLE) {
                Text(
                    c.rotuloOrigem,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }
        }
        if (chips.size >= 2) {
            chips.take(2).forEachIndexed { i, ch ->
                if (i > 0) Spacer(Modifier.width(8.dp))
                BotaoChipRapido(if (ch.slot > 0) ch.slot else i + 1, if (i == 0) Verde else cs.primary) { aoLigar(ch) }
            }
        } else {
            IconButton(onClick = { aoLigar(null) }) {
                Icon(Icons.Filled.Call, contentDescription = "Ligar", tint = Verde)
            }
        }
    }
}

@Composable
private fun CartaoBackup(
    contas: List<ContactsRepo.Conta>,
    iConta: Int,
    aoEscolherConta: (Int) -> Unit,
    foraDoGoogle: Int,
    copiando: Boolean,
    tick: Int,
    recarga: Int,
    aoCopiar: () -> Unit
) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    AppCard(Modifier.padding(bottom = 12.dp)) {
        Text("Backup na conta Google", fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        if (contas.isEmpty()) {
            Text(
                "Nenhuma conta Google com contatos neste aparelho. Entre com a sua conta para ter backup automático.",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Button(onClick = {
                try {
                    ctx.startActivity(
                        Intent(Settings.ACTION_ADD_ACCOUNT)
                            .putExtra(Settings.EXTRA_ACCOUNT_TYPES, arrayOf("com.google"))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                } catch (e: Exception) {
                    Toast.makeText(ctx, "Abra Configurações > Contas", Toast.LENGTH_SHORT).show()
                }
            }) { Text("Adicionar conta Google") }
        } else {
            val conta = contas.getOrElse(iConta) { contas[0] }
            if (contas.size > 1) {
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    contas.forEachIndexed { i, c -> Chip(c.nome, i == iConta, { aoEscolherConta(i) }) }
                }
            } else {
                Text(conta.nome, style = MaterialTheme.typography.bodyMedium)
            }
            var sinc by remember(tick, recarga, conta) { mutableStateOf(ContactsRepo.sincLigada(conta)) }
            Spacer(Modifier.height(6.dp))
            Text(
                if (sinc) "Sincronização ligada: contatos novos e alterações vão para o Google sozinhos."
                else "Sincronização desligada: seus contatos não estão sendo enviados ao Google.",
                style = MaterialTheme.typography.bodySmall,
                color = if (sinc) cs.onSurfaceVariant else cs.error
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!sinc) {
                    TextButton(onClick = {
                        ContactsRepo.ativarSinc(conta)
                        sinc = ContactsRepo.sincLigada(conta)
                        if (!ContactsRepo.sincGeralLigada()) {
                            try {
                                ctx.startActivity(
                                    Intent(Settings.ACTION_SYNC_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            } catch (e: Exception) {
                            }
                        }
                    }) { Text("Ativar sincronização") }
                }
                TextButton(onClick = {
                    ContactsRepo.sincronizarAgora(conta)
                    Toast.makeText(ctx, "Sincronização solicitada", Toast.LENGTH_SHORT).show()
                }) { Text("Sincronizar agora") }
            }
            if (foraDoGoogle > 0) {
                Text(
                    "$foraDoGoogle contatos estão só no aparelho, no chip ou em outra conta, sem cópia no Google.",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(6.dp))
                Button(onClick = aoCopiar, enabled = !copiando) {
                    Text(if (copiando) "Copiando…" else "Copiar para o Google")
                }
            } else {
                Text(
                    "Todos os contatos já estão na conta Google.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }
        }
    }
}

/** Barra de rolagem rápida: aparece ao rolar; arraste para saltar pela lista, com a letra no centro. */
@Composable
private fun BoxScope.BarraRolagem(listState: LazyListState, itens: List<Any>) {
    if (itens.size < 15) return
    val cs = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var arrastando by remember { mutableStateOf(false) }
    var visivel by remember { mutableStateOf(false) }
    val rolando = listState.isScrollInProgress
    LaunchedEffect(rolando, arrastando) {
        if (rolando || arrastando) {
            visivel = true
        } else {
            delay(1500)
            visivel = false
        }
    }
    if (!visivel && !arrastando) return

    val total = listState.layoutInfo.totalItemsCount
    val inicio = (total - itens.size).coerceAtLeast(0)
    val maxPrimeiro = (total - listState.layoutInfo.visibleItemsInfo.size).coerceAtLeast(1)
    val primeiro = listState.firstVisibleItemIndex
    val fracao = (primeiro.toFloat() / maxPrimeiro).coerceIn(0f, 1f)
    var letra = ""
    var i = (primeiro - inicio).coerceIn(0, itens.lastIndex)
    while (i >= 0) {
        val x = itens[i]
        if (x is Char) {
            letra = x.toString()
            break
        }
        i--
    }

    Box(
        Modifier
            .align(Alignment.CenterEnd)
            .fillMaxHeight()
            .padding(vertical = 12.dp)
            .width(30.dp)
            .pointerInput(itens.size, inicio) {
                fun saltar(y: Float) {
                    val f = (y / size.height).coerceIn(0f, 1f)
                    val alvo = (f * (itens.size - 1)).roundToInt()
                    scope.launch { listState.scrollToItem(inicio + alvo) }
                }
                detectVerticalDragGestures(
                    onDragStart = { o ->
                        arrastando = true
                        saltar(o.y)
                    },
                    onDragEnd = { arrastando = false },
                    onDragCancel = { arrastando = false },
                    onVerticalDrag = { change, _ ->
                        change.consume()
                        saltar(change.position.y)
                    }
                )
            }
    ) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.End) {
            Spacer(Modifier.weight(fracao.coerceAtLeast(0.0001f)))
            Box(
                Modifier
                    .width(if (arrastando) 10.dp else 6.dp)
                    .height(56.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(cs.primary.copy(alpha = if (arrastando) 1f else 0.7f))
            )
            Spacer(Modifier.weight((1f - fracao).coerceAtLeast(0.0001f)))
        }
    }

    if (arrastando && letra.isNotEmpty()) {
        Box(
            Modifier
                .align(Alignment.Center)
                .size(76.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(cs.primary),
            contentAlignment = Alignment.Center
        ) {
            Text(letra, fontSize = 36.sp, fontWeight = FontWeight.Bold, color = cs.onPrimary)
        }
    }
}

/** Abre o cadastro do contato no editor do sistema. */
fun editarContato(ctx: Context, id: Long, lookup: String) {
    try {
        val uri = ContactsContract.Contacts.getLookupUri(id, lookup)
        ctx.startActivity(
            Intent(Intent.ACTION_EDIT)
                .setDataAndType(uri, ContactsContract.Contacts.CONTENT_ITEM_TYPE)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    } catch (e: Exception) {
        Toast.makeText(ctx, "Não foi possível abrir o editor", Toast.LENGTH_SHORT).show()
    }
}

/**
 * Cadastro de contato novo. Pergunta onde salvar (conta Google ou só no aparelho) e, se já existir
 * contato com o mesmo número ou nome, avisa e oferece abrir o cadastro atual para editar.
 */
@Composable
fun NovoContatoDialog(numeroInicial: String, aoFechar: () -> Unit, aoSalvo: () -> Unit) {
    val ctx = LocalContext.current
    val contas = remember {
        if (temPermissao(ctx, Manifest.permission.READ_CONTACTS)) ContactsRepo.contasGoogle(ctx) else emptyList()
    }
    var nome by remember { mutableStateOf("") }
    var telefone by remember { mutableStateOf(numeroInicial) }
    // índice da conta Google escolhida; -1 = só neste aparelho; null = ainda não escolheu
    var escolha by remember { mutableStateOf<Int?>(null) }
    var erro by remember { mutableStateOf<String?>(null) }
    var existente by remember { mutableStateOf<ContactsRepo.Existente?>(null) }

    fun gravar() {
        val e = escolha ?: return
        val ok = ContactsRepo.salvar(
            ctx, nome.trim(), limparNumero(telefone),
            if (e >= 0) contas.getOrNull(e) else null
        )
        if (ok) {
            Toast.makeText(ctx, "Contato salvo", Toast.LENGTH_SHORT).show()
            aoSalvo()
            aoFechar()
        } else {
            erro = "Não foi possível salvar. Confira a permissão de contatos."
        }
    }

    fun verificarEGravar() {
        val ex = ContactsRepo.buscarExistente(ctx, nome.trim(), limparNumero(telefone))
        if (ex != null) existente = ex else gravar()
    }

    val permissao = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { _ ->
        if (temPermissao(ctx, Manifest.permission.WRITE_CONTACTS)) verificarEGravar()
        else erro = "Sem permissão para gravar contatos."
    }

    AlertDialog(
        onDismissRequest = aoFechar,
        title = { Text("Novo contato") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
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
                Text("Onde salvar?", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                contas.forEachIndexed { i, c ->
                    OpcaoSalvar(
                        escolha == i, "Conta Google", c.nome + " · backup automático"
                    ) { escolha = i }
                }
                OpcaoSalvar(escolha == -1, "Só neste aparelho", "Sem backup na nuvem") { escolha = -1 }
                if (contas.isEmpty()) {
                    Text(
                        "Nenhuma conta Google encontrada neste aparelho.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(onClick = {
                        try {
                            ctx.startActivity(
                                Intent(Settings.ACTION_ADD_ACCOUNT)
                                    .putExtra(Settings.EXTRA_ACCOUNT_TYPES, arrayOf("com.google"))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        } catch (e: Exception) {
                            Toast.makeText(ctx, "Abra Configurações > Contas", Toast.LENGTH_SHORT).show()
                        }
                    }) { Text("Adicionar conta Google") }
                }
                if (erro != null) {
                    Text(erro ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = escolha != null,
                onClick = {
                    if (nome.isBlank() || limparNumero(telefone).length < 3) {
                        erro = "Informe o nome e o telefone."
                    } else if (temPermissao(ctx, Manifest.permission.WRITE_CONTACTS)) {
                        erro = null
                        verificarEGravar()
                    } else {
                        permissao.launch(
                            arrayOf(Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS)
                        )
                    }
                }
            ) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = aoFechar) { Text("Cancelar") } }
    )

    existente?.let { ex ->
        AlertDialog(
            onDismissRequest = { existente = null },
            title = { Text(if (ex.porNumero) "Número já cadastrado" else "Nome já cadastrado") },
            text = {
                Column {
                    Text(
                        if (ex.porNumero) "Este número já está salvo no contato “${ex.nome}”."
                        else "Já existe um contato chamado “${ex.nome}”."
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Deseja abrir o cadastro atual para editar?",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = {
                        editarContato(ctx, ex.id, ex.lookup)
                        existente = null
                        aoFechar()
                    }) { Text("Abrir cadastro e editar") }
                    TextButton(onClick = {
                        existente = null
                        gravar()
                    }) { Text("Salvar como novo mesmo assim") }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { existente = null }) { Text("Voltar") } }
        )
    }
}

@Composable
private fun OpcaoSalvar(selecionada: Boolean, titulo: String, descricao: String, aoClicar: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = aoClicar),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selecionada, onClick = aoClicar)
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
