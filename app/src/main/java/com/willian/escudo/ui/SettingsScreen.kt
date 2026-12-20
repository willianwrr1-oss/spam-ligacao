package com.willian.escudo.ui

import com.willian.escudo.data.BackupRepo
import com.willian.escudo.BuildConfig
import androidx.compose.foundation.layout.width
import android.net.Uri
import android.content.Intent
import android.app.role.RoleManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.willian.escudo.data.Store

@Composable
fun SettingsScreen(tick: Int = 0) {
    val ctx = LocalContext.current
    val st by Store.settings.collectAsState()
    val cs = MaterialTheme.colorScheme
    var meuNumero by remember { mutableStateOf(st.myNumber) }
    var discador by remember(tick) { mutableStateOf(papelRetido(ctx, RoleManager.ROLE_DIALER)) }
    val papelLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        discador = papelRetido(ctx, RoleManager.ROLE_DIALER)
    }

    var pendente by remember { mutableStateOf<BackupRepo.Conteudo?>(null) }
    fun aviso(t: String) = android.widget.Toast.makeText(ctx, t, android.widget.Toast.LENGTH_LONG).show()
    val salvarLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            try {
                ctx.contentResolver.openOutputStream(uri)?.use { it.write(BackupRepo.exportar().toByteArray(Charsets.UTF_8)) }
                aviso("Backup salvo")
            } catch (e: Exception) {
                aviso("Não consegui salvar o backup")
            }
        }
    }
    var autoAtivo by remember { mutableStateOf(com.willian.escudo.data.AutoBackup.ativo(ctx)) }
    var autoPasta by remember { mutableStateOf(com.willian.escudo.data.AutoBackup.nomePasta(ctx)) }
    var autoUltimo by remember { mutableStateOf(com.willian.escudo.data.AutoBackup.ultimo(ctx)) }
    val pastaLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            com.willian.escudo.data.AutoBackup.definirPasta(ctx, uri)
            autoAtivo = true
            autoPasta = com.willian.escudo.data.AutoBackup.nomePasta(ctx)
            aviso("Backup automático ligado: todo dia às 0h00")
        }
    }
    val abrirLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val texto = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) } ?: ""
                val c = BackupRepo.ler(texto)
                if (c == null) aviso("Esse arquivo não é um backup do Chamadas PRO") else pendente = c
            } catch (e: Exception) {
                aviso("Não consegui ler o arquivo")
            }
        }
    }

    pendente?.let { c ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { pendente = null },
            title = { Text("Restaurar backup") },
            text = {
                Text(
                    "O arquivo tem ${c.regras.size} regras, ${c.historico.size} registros do histórico e " +
                        (if (c.ajustes != null) "os ajustes do app." else "nenhum ajuste.") +
                        "\n\nSubstituir tudo apaga o que está no app agora e coloca o conteúdo do backup. " +
                        "Mesclar só acrescenta as regras que ainda não existem, sem mexer em ajustes e histórico."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    Store.substituirTudo(c.regras, c.historico, c.ajustes ?: Store.settings.value)
                    pendente = null
                    aviso("Backup restaurado")
                }) { Text("Substituir tudo") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        val n = Store.mesclarRegras(c.regras)
                        pendente = null
                        aviso(if (n == 0) "Nenhuma regra nova no backup" else "$n regras acrescentadas")
                    }) { Text("Mesclar regras") }
                    TextButton(onClick = { pendente = null }) { Text("Cancelar") }
                }
            }
        )
    }

    val blocos = mutableMapOf<String, LazyListScope.() -> Unit>()
    blocos["rigor"] = {
        item { SectionLabel("Nível de rigor da defesa") }
        item {
            AppCard {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(cs.surfaceContainerHigh)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("Equilibrado", "Rigoroso", "Fortaleza").forEachIndexed { idx, nome ->
                        val sel = st.nivelRigor == idx
                        Box(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(11.dp))
                                .background(if (sel) cs.primary else Color.Transparent)
                                .clickable { Store.updateSettings { it.copy(nivelRigor = idx) } }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                nome,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (sel) cs.onPrimary else cs.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    when (st.nivelRigor) {
                        0 -> "Aplica apenas as suas regras do filtro. É o comportamento de sempre."
                        1 -> "Além das regras, silencia números fora da agenda quando a nota da IA é alta (usa o limite de \"agir sozinha\" da Inteligência)."
                        else -> "Bloqueia tudo que não é contato salvo, exceto o que uma regra Liberar permitir. Precisa da permissão de contatos."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }
        }
    }
    blocos["backup"] = {
        item { SectionLabel("Backup") }
        item {
            AppCard {
                Text(
                    "O backup é automático (veja abaixo) e guarda as regras do filtro, o histórico e todos os ajustes (tema, chips, meu número). Use Restaurar para voltar um desses arquivos, inclusive em outro aparelho.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    androidx.compose.material3.OutlinedButton(onClick = {
                        abrirLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream", "*/*"))
                    }) { Text("Restaurar") }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Contatos não entram: eles ficam na sua conta Google.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }
        }
        item {
            AppCard {
                SwitchRow(
                    title = "Backup automático diário",
                    subtitle = "Todo dia às 0h00 grava um arquivo na pasta escolhida e guarda os 7 mais recentes. O Android pode atrasar alguns minutos; se o aparelho estiver desligado, o backup sai na primeira abertura do dia seguinte.",
                    checked = autoAtivo,
                    onChange = { v ->
                        if (v && com.willian.escudo.data.AutoBackup.pasta(ctx) == null) {
                            pastaLauncher.launch(null)
                        } else {
                            com.willian.escudo.data.AutoBackup.definirAtivo(ctx, v)
                            autoAtivo = v
                        }
                    }
                )
                if (autoPasta.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text("Pasta: $autoPasta", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                }
                if (autoUltimo.isNotEmpty()) {
                    Text("Último backup automático: $autoUltimo", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    androidx.compose.material3.OutlinedButton(onClick = { pastaLauncher.launch(null) }) {
                        Text(if (autoPasta.isEmpty()) "Escolher pasta" else "Trocar pasta")
                    }
                    if (autoPasta.isNotEmpty()) {
                        androidx.compose.material3.OutlinedButton(onClick = {
                            val erro = com.willian.escudo.data.AutoBackup.executar(ctx, true)
                            autoUltimo = com.willian.escudo.data.AutoBackup.ultimo(ctx)
                            aviso(erro ?: "Backup feito agora")
                        }) { Text("Fazer agora") }
                    }
                }
            }
        }
    }
    blocos["aparencia"] = {
        item { SectionLabel("Aparência") }
        item {
            AppCard {
                Text("Tema", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Sistema", "Claro", "Escuro", "AMOLED", "Cyber").forEachIndexed { i, nome ->
                        Chip(nome, st.themeMode == i, { Store.updateSettings { it.copy(themeMode = i) } })
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text("Cor de destaque", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Accents.forEachIndexed { i, a ->
                        val marcado = st.accent == i && !st.dynamicColor
                        Box(
                            Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(a.claroPrimaria)
                                .then(
                                    if (marcado) Modifier.border(3.dp, cs.onSurface, CircleShape) else Modifier
                                )
                                .clickable {
                                    Store.updateSettings { it.copy(accent = i, dynamicColor = false) }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (marcado) {
                                Icon(Icons.Filled.Check, contentDescription = a.nome, tint = Color.White)
                            }
                        }
                    }
                }
                if (Build.VERSION.SDK_INT >= 31) {
                    Spacer(Modifier.height(8.dp))
                    SwitchRow(
                        title = "Cores do sistema",
                        subtitle = "Usa as cores do papel de parede (Material You)",
                        checked = st.dynamicColor,
                        onChange = { v -> Store.updateSettings { it.copy(dynamicColor = v) } }
                    )
                }
            }
        }
    }
    blocos["servicos"] = {
        item { SectionLabel("Serviços nativos do Android") }
        item {
            val papelFiltro = papelRetido(ctx, RoleManager.ROLE_CALL_SCREENING)
            @Composable
            fun Linha(titulo: String, ok: Boolean, aoClicar: () -> Unit) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = !ok, onClick = aoClicar)
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(titulo, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background((if (ok) cs.primary else cs.error).copy(alpha = 0.16f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            if (ok) "CONCEDIDO" else "PENDENTE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (ok) cs.primary else cs.error
                        )
                    }
                }
            }
            AppCard {
                Linha("Filtro de chamadas (identificação e spam)", papelFiltro) {
                    intentPapel(ctx, RoleManager.ROLE_CALL_SCREENING)?.let { papelLauncher.launch(it) }
                }
                Linha("Aplicativo de telefone padrão", discador) {
                    intentPapel(ctx, RoleManager.ROLE_DIALER)?.let { papelLauncher.launch(it) }
                }
                Text(
                    "Toque em um item pendente para ativar.",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant
                )
            }
        }
    }
    blocos["teclado"] = {
        item { SectionLabel("Teclado do discador") }
        item {
            val estilos = listOf(
                "Redondo" to "Teclas redondas preenchidas",
                "Linhas" to "Grade com linhas finas, sem fundo",
                "Contorno" to "Teclas redondas só com contorno",
                "Pílulas" to "Teclas largas em formato de pílula",
                "Moderno" to "Cartões arredondados com contorno suave (novo visual)"
            )
            AppCard {
                Text("Escolha o estilo das teclas na tela de teclado.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                estilos.chunked(2).forEachIndexed { linha, par ->
                    Row(Modifier.fillMaxWidth().padding(top = if (linha == 0) 0.dp else 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        par.forEachIndexed { j, (nome, desc) ->
                            val idx = linha * 2 + j
                            val sel = st.estiloTeclado == idx
                            Column(
                                Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (sel) cs.primary.copy(alpha = 0.14f) else cs.surfaceContainerHigh)
                                    .border(if (sel) 1.5.dp else 0.dp, if (sel) cs.primary else Color.Transparent, RoundedCornerShape(14.dp))
                                    .clickable { Store.updateSettings { it.copy(estiloTeclado = idx) } }
                                    .padding(12.dp)
                            ) {
                                Text(nome, fontWeight = FontWeight.SemiBold, color = if (sel) cs.primary else cs.onSurface)
                                Text(desc, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
    blocos["chamada"] = {
        item { SectionLabel("Tela de chamada") }
        item {
            AppCard {
                Text("Visual da tela de chamada", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(0 to "Roxo clássico", 1 to "Cyber").forEach { (idx, nome) ->
                        val sel = st.visualChamada == idx
                        Column(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .border(if (sel) 2.dp else 1.dp, if (sel) cs.primary else cs.outlineVariant, RoundedCornerShape(16.dp))
                                .clickable { Store.updateSettings { it.copy(visualChamada = idx) } }
                                .padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val fundo = if (idx == 1) listOf(Color(0xFF0B3340), Color(0xFF0B0E14))
                                else listOf(Color(0xFF7D63C6), Color(0xFF2A1250))
                            val destaque = if (idx == 1) Color(0xFF00E5FF) else Color.White
                            val forma = if (idx == 1) RoundedCornerShape(9.dp) else CircleShape
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .height(96.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(androidx.compose.ui.graphics.Brush.verticalGradient(fundo)),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                        .border(if (idx == 1) 2.dp else 0.dp, destaque, CircleShape)
                                )
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    repeat(3) {
                                        Box(
                                            Modifier
                                                .size(18.dp)
                                                .clip(forma)
                                                .border(1.dp, destaque.copy(alpha = 0.7f), forma)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                nome,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                                color = if (sel) cs.primary else cs.onSurface
                            )
                        }
                    }
                }
                Text(
                    "Cyber: fundo azul-petróleo, anel e ondas em ciano e botões quadrados arredondados. O roxo clássico fica preto no modo escuro. Vale na próxima chamada ou simulação; não muda atender, recusar nem os avisos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
    blocos["telefone"] = {
        item { SectionLabel("Telefone") }
        item {
            AppCard {
                Text(
                    if (discador) "Chamadas PRO é o app de telefone padrão" else "Chamadas PRO não é o telefone padrão",
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Como telefone padrão, o Chamadas PRO atende e faz ligações, mostra os recentes e salva contatos na conta Google.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
                if (!discador) {
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = {
                        intentPapel(ctx, RoleManager.ROLE_DIALER)?.let { papelLauncher.launch(it) }
                    }) { Text("Definir como padrão") }
                }
            }
        }

        item {
            val nmgr = ctx.getSystemService(android.app.NotificationManager::class.java)
            val telaCheiaOk = Build.VERSION.SDK_INT < 34 || nmgr.canUseFullScreenIntent()
            val sobrepor = android.provider.Settings.canDrawOverlays(ctx)
            if (!telaCheiaOk || !sobrepor) {
                AppCard {
                    Text("Chamada em tela cheia", fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Para a chamada aparecer em tela cheia, inclusive com o celular bloqueado, libere as permissões abaixo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!telaCheiaOk) {
                            Button(onClick = {
                                ctx.startActivity(
                                    Intent(
                                        android.provider.Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                                        Uri.parse("package:" + ctx.packageName)
                                    )
                                )
                            }) { Text("Tela cheia") }
                        }
                        if (!sobrepor) {
                            Button(onClick = {
                                ctx.startActivity(
                                    Intent(
                                        android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                        Uri.parse("package:" + ctx.packageName)
                                    )
                                )
                            }) { Text("Sobrepor apps") }
                        }
                    }
                }
            }
        }
    }
    blocos["protecao"] = {
        item { SectionLabel("Proteção") }
        item {
            AppCard {
                SwitchRow(
                    title = "Liberar contatos",
                    subtitle = "Quem está na agenda nunca é filtrado",
                    checked = st.allowContacts,
                    onChange = { v -> Store.updateSettings { it.copy(allowContacts = v) } }
                )
                SwitchRow(
                    title = "Avisar chamadas bloqueadas",
                    subtitle = "Mostra uma notificação a cada bloqueio",
                    checked = st.notifyBlocked,
                    onChange = { v -> Store.updateSettings { it.copy(notifyBlocked = v) } }
                )
                SwitchRow(
                    title = "Esconder bloqueadas do telefone",
                    subtitle = "Não deixa a chamada bloqueada no registro do discador",
                    checked = st.hideBlockedFromLog,
                    onChange = { v -> Store.updateSettings { it.copy(hideBlockedFromLog = v) } }
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = meuNumero,
                    onValueChange = { v ->
                        meuNumero = v
                        Store.updateSettings { it.copy(myNumber = v.trim()) }
                    },
                    label = { Text("Meu número (com DDD)") },
                    supportingText = { Text("Usado na regra \"Parecido com o meu\"") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
    blocos["ia"] = {
        item { SectionLabel("Inteligência") }
        item {
            var ligada by remember { mutableStateOf(com.willian.escudo.data.IaConfig.ligada(ctx)) }
            val ativa = remember { androidx.compose.runtime.mutableStateListOf(*Array(3) { com.willian.escudo.data.IaConfig.ativa(ctx, it) }) }
            val auto = remember { androidx.compose.runtime.mutableStateListOf(*Array(3) { com.willian.escudo.data.IaConfig.auto(ctx, it) }) }
            var limPerg by remember { mutableStateOf(com.willian.escudo.data.IaConfig.limitePerguntar(ctx).toFloat()) }
            var limAuto by remember { mutableStateOf(com.willian.escudo.data.IaConfig.limiteAuto(ctx).toFloat()) }
            var seg by remember { mutableStateOf(com.willian.escudo.data.IaConfig.segundos(ctx).toFloat()) }
            val nomes = listOf("Pontuador que aprende", "Prefixos suspeitos", "Rajadas de números")
            val descs = listOf(
                "Dá uma nota de 0 a 100 para ligações que caem logo (de números fora da agenda) e aprende com o que você bloqueia ou ignora. Se for desligado, nenhum aviso é feito.",
                "Aprende quais começos de número costumam ser spam para você. Ação automática: bloquear o grupo (prefixo).",
                "Percebe vários números parecidos ligando na mesma hora. Ação automática: bloquear o grupo (prefixo)."
            )
            AppCard {
                SwitchRow(
                    title = "Avisar sobre ligações suspeitas",
                    subtitle = "Quando uma ligação cai logo, o app dá uma nota e pergunta se você quer bloquear. Tudo roda no aparelho, nada é enviado.",
                    checked = ligada,
                    onChange = { ligada = it; com.willian.escudo.data.IaConfig.ligada(ctx, it) }
                )
                for (i in 0..2) {
                    Spacer(Modifier.height(8.dp))
                    Text(nomes[i], fontWeight = FontWeight.SemiBold)
                    Text(descs[i], style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    SwitchRow(
                        title = "Ativa",
                        checked = ativa[i],
                        onChange = { ativa[i] = it; com.willian.escudo.data.IaConfig.ativa(ctx, i, it) }
                    )
                    SwitchRow(
                        title = "Agir sozinha, sem perguntar",
                        subtitle = "Desligado: sempre pergunta antes de bloquear. Ligado: bloqueia e avisa, com botão Desfazer.",
                        checked = auto[i],
                        onChange = { auto[i] = it; com.willian.escudo.data.IaConfig.auto(ctx, i, it) }
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text("Desligou em até ${seg.toInt()} s conta como \"desligou logo\"", style = MaterialTheme.typography.bodyMedium)
                androidx.compose.material3.Slider(
                    value = seg, onValueChange = { seg = Math.round(it).toFloat(); com.willian.escudo.data.IaConfig.segundos(ctx, seg.toInt()) },
                    valueRange = 1f..10f, steps = 8
                )
                Text("Perguntar a partir da nota ${limPerg.toInt()}", style = MaterialTheme.typography.bodyMedium)
                androidx.compose.material3.Slider(
                    value = limPerg, onValueChange = { limPerg = Math.round(it).toFloat(); com.willian.escudo.data.IaConfig.limitePerguntar(ctx, limPerg.toInt()) },
                    valueRange = 20f..95f
                )
                Text("Nota para agir sozinha: ${limAuto.toInt()} (só vale se o automático estiver ligado)", style = MaterialTheme.typography.bodyMedium)
                androidx.compose.material3.Slider(
                    value = limAuto, onValueChange = { limAuto = Math.round(it).toFloat(); com.willian.escudo.data.IaConfig.limiteAuto(ctx, limAuto.toInt()) },
                    valueRange = 50f..100f
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    androidx.compose.material3.OutlinedButton(onClick = {
                        com.willian.escudo.call.Suspeita.mostrar(
                            ctx,
                            com.willian.escudo.data.Veredito(
                                "11999990000", "11999990000", "1199999", 72,
                                listOf("Desligou em 2s depois de atendida", "Sem histórico com este número", "3 números do mesmo grupo ligaram na última hora"),
                                DoubleArray(0), null, true
                            )
                        )
                    }) { Text("Testar aviso") }
                    androidx.compose.material3.OutlinedButton(onClick = {
                        com.willian.escudo.data.IaConfig.reiniciarAprendizado(ctx)
                        aviso("Aprendizado reiniciado")
                    }) { Text("Reiniciar aprendizado") }
                }
            }
        }
    }
    blocos["testar"] = {
        item { SectionLabel("Testar") }
        item {
            var numSim by remember { mutableStateOf("11999990000") }
            var esperar by remember { mutableStateOf(false) }
            AppCard {
                Text("Simular ligação recebida", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Mostra como aparece a notificação e a tela cheia, com a análise do número, sem ligação de verdade. Ao tocar em Atender, vê também a tela da chamada em andamento.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = numSim,
                    onValueChange = { numSim = it.filter { ch -> ch.isDigit() || ch == '+' } },
                    label = { Text("Número que vai \"ligar\" (vazio = oculto)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                SwitchRow(
                    title = "Esperar 10 segundos",
                    subtitle = "Dá tempo de bloquear a tela para testar como aparece com o celular bloqueado.",
                    checked = esperar,
                    onChange = { esperar = it }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        com.willian.escudo.call.Simulacao.iniciar(ctx, numSim, false, if (esperar) 10 else 0)
                    }) { Text("Notificação") }
                    Button(onClick = {
                        com.willian.escudo.call.Simulacao.iniciar(ctx, numSim, true, if (esperar) 10 else 0)
                    }) { Text("Tela cheia") }
                }
            }
        }
    }
    blocos["update"] = {
        item { SectionLabel("Atualização") }
        item { UpdateResumo() }
    }
    blocos["sobre"] = {
        item { SectionLabel("Sobre") }
        item {
            AppCard {
                Text("Chamadas PRO", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                LinhaSobre("Versão", BuildConfig.VERSION_NAME)
                LinhaSobre("Última atualização", BuildConfig.BUILD_DATE)
                LinhaSobre("Compatibilidade", "Android 10 ou superior")
                LinhaSobre("Desenvolvedor", "Willian R Rocha")
                LinhaSobre("Contato", "willian.wrr1@gmail.com")
                Spacer(Modifier.height(8.dp))
                Button(onClick = {
                    try {
                        ctx.startActivity(
                            Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:willian.wrr1@gmail.com"))
                                .putExtra(Intent.EXTRA_SUBJECT, "Chamadas PRO ${BuildConfig.VERSION_NAME}")
                        )
                    } catch (e: Exception) {
                    }
                }) { Text("Enviar e-mail") }
                Spacer(Modifier.height(12.dp))
                Text("Novidades desta versão", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Text(
                    "Backup e restauração; análise da chamada recebida; exemplo prático nas regras do filtro; chip (e número) de cada chamada em Recentes; número dos chips no teclado; editor completo de contatos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                Text("Proteção de dados", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Text(
                    "Tudo roda no seu aparelho: regras, histórico e contatos não saem do celular. O app não coleta dados pessoais e não usa internet; a sincronização de contatos com o Google é feita pelo próprio Android.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "A regra \"Verificação falhou\" só funciona quando a operadora envia a verificação da chamada ao Android. Sem esse dado, números falsificados são pegos pelo comportamento (números parecidos, insistência, parecido com o seu).",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }
        }
    }
    val padrao = listOf("rigor", "backup", "update", "aparencia", "servicos", "teclado", "chamada", "telefone", "protecao", "ia", "testar")
    val nomesBloco = mapOf(
        "rigor" to "Nível de rigor da defesa", "backup" to "Backup", "update" to "Atualização", "aparencia" to "Aparência",
        "servicos" to "Serviços nativos do Android", "teclado" to "Teclado do discador",
        "chamada" to "Tela de chamada", "telefone" to "Telefone", "protecao" to "Proteção",
        "ia" to "Inteligência", "testar" to "Testar"
    )
    // Ordem salva, ignorando ids desconhecidos e acrescentando no fim os que faltarem.
    val ordem: List<String> = remember(st.ordemAjustes) {
        val salva = st.ordemAjustes.split(",").filter { it in padrao }.distinct()
        salva + padrao.filter { it !in salva }
    }
    var organizando by remember { mutableStateOf(false) }
    fun mover(id: String, delta: Int) {
        val l = ordem.toMutableList()
        val i = l.indexOf(id)
        val j = i + delta
        if (i < 0 || j < 0 || j >= l.size) return
        l[i] = l[j]
        l[j] = id
        Store.updateSettings { it.copy(ordemAjustes = l.joinToString(",")) }
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            ScreenHeader("Ajustes") {
                TextButton(onClick = { organizando = !organizando }) {
                    Text(if (organizando) "Concluir" else "Organizar")
                }
            }
        }
        if (organizando) {
            item {
                Text(
                    "Use as setas para mudar a posição dos blocos. \"Sobre\" fica sempre no fim.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant
                )
            }
            ordem.forEachIndexed { pos, id ->
                item(key = "org_$id") {
                    AppCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                nomesBloco[id] ?: id,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { mover(id, -1) }, enabled = pos > 0) { Text("▲") }
                            TextButton(onClick = { mover(id, 1) }, enabled = pos < ordem.size - 1) { Text("▼") }
                        }
                    }
                }
            }
            item {
                TextButton(onClick = { Store.updateSettings { it.copy(ordemAjustes = "") } }) {
                    Text("Restaurar ordem padrão")
                }
            }
        } else {
            ordem.forEach { id -> blocos[id]?.invoke(this) }
            blocos["sobre"]?.invoke(this)
        }
    }
}

@Composable
private fun LinhaSobre(rotulo: String, valor: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(
            rotulo,
            Modifier.width(140.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(valor, style = MaterialTheme.typography.bodyMedium)
    }
}
