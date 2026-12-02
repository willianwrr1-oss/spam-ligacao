package com.willian.escudo.ui

import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.RowScope
import android.Manifest
import android.app.role.RoleManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import android.telephony.TelephonyManager
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.willian.escudo.data.ContactsRepo
import com.willian.escudo.data.SimRepo
import com.willian.escudo.data.Store
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val TECLAS = listOf(
    "1" to "", "2" to "ABC", "3" to "DEF",
    "4" to "GHI", "5" to "JKL", "6" to "MNO",
    "7" to "PQRS", "8" to "TUV", "9" to "WXYZ",
    "*" to "", "0" to "+", "#" to ""
)

/** (DD) 9XXXX-XXXX ou (DD) XXXX-XXXX para números só com dígitos; senão devolve como está. */
private fun formatar(d: String): String = when (d.length) {
    11 -> "(${d.take(2)}) ${d.substring(2, 7)}-${d.substring(7)}"
    10 -> "(${d.take(2)}) ${d.substring(2, 6)}-${d.substring(6)}"
    else -> d
}

/** Posição no texto formatado logo depois do k-ésimo dígito. */
private fun posNoTexto(exibido: String, k: Int): Int {
    if (k <= 0) return 0
    var cont = 0
    for (i in exibido.indices) {
        if (exibido[i].isDigit()) {
            cont++
            if (cont == k) return i + 1
        }
    }
    return exibido.length
}

/**
 * Teclado numérico reaproveitado no discador e na tela de chamada (tons DTMF).
 * estilo: 0 redondo, 1 linhas, 2 contorno, 3 pílulas, 4 moderno (cartões arredondados).
 */
@Composable
fun Keypad(
    aoTocar: (Char) -> Unit,
    aoSegurarZero: (() -> Unit)? = null,
    tamanho: Int = 76,
    estilo: Int = 0
) {
    val largo = estilo == 1 || estilo == 3 || estilo == 4
    Column(verticalArrangement = Arrangement.spacedBy(if (estilo == 1) 0.dp else if (estilo == 3) 8.dp else if (estilo == 4) 10.dp else 10.dp)) {
        TECLAS.chunked(3).forEach { linha ->
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = if (largo) Arrangement.spacedBy(if (estilo == 3) 8.dp else if (estilo == 4) 10.dp else 0.dp) else Arrangement.SpaceEvenly
            ) {
                linha.forEach { (d, letras) ->
                    Tecla(estilo, d, letras, tamanho, aoTocar, { if (d == "0") aoSegurarZero?.invoke() }, Modifier.then(if (largo) Modifier.weight(1f) else Modifier))
                }
            }
        }
    }
}

@Composable
private fun Tecla(
    estilo: Int,
    digito: String,
    letras: String,
    tamanho: Int,
    aoTocar: (Char) -> Unit,
    aoSegurar: () -> Unit,
    modificador: Modifier
) {
    val cs = MaterialTheme.colorScheme
    val toque = Modifier.pointerInput(digito) {
        detectTapGestures(onTap = { aoTocar(digito[0]) }, onLongPress = { aoSegurar() })
    }
    when (estilo) {
        1 -> {
            val linha = cs.outlineVariant
            Box(
                modificador
                    .height((tamanho * 0.78f).dp)
                    .drawBehind {
                        val w = 0.6.dp.toPx()
                        drawLine(linha, Offset(0f, size.height), Offset(size.width, size.height), w)
                        drawLine(linha, Offset(size.width, 0f), Offset(size.width, size.height), w)
                    }
                    .then(toque),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(digito, fontSize = 26.sp, fontWeight = FontWeight.Normal, color = cs.onSurface)
                    if (letras.isNotEmpty()) Text(letras, fontSize = 8.sp, color = cs.onSurfaceVariant)
                }
            }
        }
        4 -> {
            Box(
                modificador
                    .height((tamanho * 0.86f).dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(cs.surfaceContainer)
                    .border(1.dp, cs.outlineVariant, RoundedCornerShape(22.dp))
                    .then(toque),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(digito, fontSize = 27.sp, fontWeight = FontWeight.Bold, color = cs.onSurface)
                    if (letras.isNotEmpty()) Text(letras, fontSize = 9.sp, letterSpacing = 1.sp, color = cs.onSurfaceVariant)
                }
            }
        }
        3 -> {
            Box(
                modificador
                    .height((tamanho * 0.58f).dp)
                    .clip(RoundedCornerShape(50))
                    .background(cs.surfaceContainerHigh)
                    .then(toque),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(digito, fontSize = 24.sp, fontWeight = FontWeight.Medium, color = cs.onSurface)
                    if (letras.isNotEmpty()) {
                        Spacer(Modifier.width(6.dp))
                        Text(letras, fontSize = 8.sp, color = cs.onSurfaceVariant)
                    }
                }
            }
        }
        else -> {
            Box(
                modificador
                    .size(tamanho.dp)
                    .clip(CircleShape)
                    .then(
                        if (estilo == 2) Modifier.border(1.4.dp, cs.outline, CircleShape)
                        else Modifier.background(cs.surfaceContainerHigh)
                    )
                    .then(toque),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        digito,
                        fontSize = if (tamanho >= 70) 28.sp else 24.sp,
                        fontWeight = FontWeight.Medium,
                        color = cs.onSurface
                    )
                    if (letras.isNotEmpty()) Text(letras, fontSize = 9.sp, color = cs.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun DialpadScreen(tick: Int, inicial: String?, consumido: () -> Unit) {
    val ctx = LocalContext.current
    val clip = LocalClipboardManager.current
    var numero by remember { mutableStateOf("") }
    var cursor by remember { mutableStateOf(0) }
    val layoutNumero = remember { mutableStateOf<TextLayoutResult?>(null) }
    var salvando by remember { mutableStateOf(false) }
    var discador by remember(tick) { mutableStateOf(papelRetido(ctx, RoleManager.ROLE_DIALER)) }
    val temContatos = temPermissao(ctx, Manifest.permission.READ_CONTACTS)
    val st by Store.settings.collectAsState()
    var temEstado by remember(tick) { mutableStateOf(temPermissao(ctx, Manifest.permission.READ_PHONE_STATE)) }
    val simPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        temEstado = temPermissao(ctx, Manifest.permission.READ_PHONE_STATE)
    }
    var editandoChips by remember { mutableStateOf(false) }
    val chips = remember(tick, temEstado, st.numerosChips, st.rotulosChips) { SimRepo.listar(ctx) }
    val doisChips = remember {
        try {
            ctx.getSystemService(TelephonyManager::class.java).phoneCount >= 2
        } catch (e: Exception) {
            false
        }
    }

    LaunchedEffect(chips, st.simEscolhido) {
        if (chips.size >= 2 && chips.none { it.chave == st.simEscolhido }) {
            Store.updateSettings { x -> x.copy(simEscolhido = chips[0].chave) }
        }
    }

    fun definir(n: String) {
        numero = n
        cursor = n.length
    }

    fun inserir(ch: Char) {
        val c = cursor.coerceIn(0, numero.length)
        numero = numero.substring(0, c) + ch + numero.substring(c)
        cursor = c + 1
    }

    fun apagar() {
        val c = cursor.coerceIn(0, numero.length)
        if (c > 0) {
            numero = numero.removeRange(c - 1, c)
            cursor = c - 1
        }
    }

    val papelLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        discador = papelRetido(ctx, RoleManager.ROLE_DIALER)
    }
    val ligarPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) ligar(ctx, numero)
    }

    LaunchedEffect(inicial) {
        if (inicial != null) {
            definir(limparNumero(inicial))
            consumido()
        }
    }

    val sugestoes by produceState(emptyList<Pair<String, String>>(), numero, temContatos) {
        value = if (temContatos && numero.length >= 3 && !numero.contains('*') && !numero.contains('#')) {
            withContext(Dispatchers.IO) { ContactsRepo.sugestoes(ctx, numero) }
        } else {
            emptyList()
        }
    }

    val cs = MaterialTheme.colorScheme

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (!discador) {
            Column(
                Modifier
                    .padding(top = 12.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(cs.primaryContainer)
                    .padding(14.dp)
            ) {
                Text(
                    "Para atender e fazer ligações por aqui, defina o Chamadas PRO como app de telefone padrão.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onPrimaryContainer
                )
                Spacer(Modifier.height(8.dp))
                Button(onClick = {
                    intentPapel(ctx, RoleManager.ROLE_DIALER)?.let { papelLauncher.launch(it) }
                }) { Text("Definir como padrão") }
            }
        }

        if (chips.size >= 2) {
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(cs.surfaceContainerHigh)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                chips.forEach { c ->
                    SegmentoChip(c.nome, c.detalhe, st.simEscolhido == c.chave) {
                        Store.updateSettings { s -> s.copy(simEscolhido = c.chave) }
                    }
                }
            }
            TextButton(
                onClick = { editandoChips = true },
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 0.dp)
            ) { Text("Nome e número dos chips", style = MaterialTheme.typography.labelMedium) }
        }

        Spacer(Modifier.weight(1f))

        sugestoes.forEach { (nome, num) ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { definir(limparNumero(num)) }
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(nome, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        num,
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }
        }

        val digitos = numero.filter { it.isDigit() }
        val formatado = digitos == numero && numero.length in 10..11
        val exibido = if (formatado) formatar(numero) else numero
        val posCursor = if (formatado) posNoTexto(exibido, cursor) else cursor.coerceIn(0, numero.length)
        val corCursor = cs.primary
        Text(
            if (exibido.isEmpty()) " " else exibido,
            modifier = Modifier
                .padding(vertical = 8.dp)
                .fillMaxWidth()
                .pointerInput(exibido, formatado) {
                    detectTapGestures { pos ->
                        layoutNumero.value?.let { l ->
                            val off = l.getOffsetForPosition(pos).coerceIn(0, exibido.length)
                            cursor = if (formatado) exibido.take(off).count { ch -> ch.isDigit() } else off
                        }
                    }
                }
                .drawBehind {
                    val l = layoutNumero.value
                    if (l != null && numero.isNotEmpty()) {
                        val i = posCursor.coerceIn(0, l.layoutInput.text.length)
                        val r = l.getCursorRect(i)
                        drawLine(
                            color = corCursor,
                            start = Offset(r.left, r.top),
                            end = Offset(r.left, r.bottom),
                            strokeWidth = 2.dp.toPx()
                        )
                    }
                },
            onTextLayout = { layoutNumero.value = it },
            textAlign = TextAlign.Center,
            fontSize = if (exibido.length > 14) 24.sp else 34.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            color = cs.onBackground
        )

        if (digitos.length >= 8) {
            TextButton(onClick = { salvando = true }) {
                Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Adicionar aos contatos")
            }
        } else {
            Spacer(Modifier.height(8.dp))
        }

        if (chips.size < 2 && doisChips && !temEstado) {
            TextButton(onClick = {
                simPerm.launch(
                    arrayOf(
                        Manifest.permission.READ_PHONE_STATE,
                        Manifest.permission.READ_PHONE_NUMBERS
                    )
                )
            }) { Text("Escolher o chip da ligação") }
        }

        if (editandoChips) {
            NumerosChipsDialog(chips) { editandoChips = false }
        }

        Keypad(
            aoTocar = { inserir(it) },
            aoSegurarZero = { inserir('+') },
            tamanho = if (st.estiloTeclado == 0 || st.estiloTeclado == 2) 72 else if (st.estiloTeclado == 4) 74 else 70,
            estilo = st.estiloTeclado
        )

        Spacer(Modifier.height(14.dp))

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable {
                            val t = clip.getText()?.text
                            if (!t.isNullOrBlank()) definir(limparNumero(t))
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.ContentPaste,
                        contentDescription = "Colar número",
                        tint = cs.onSurfaceVariant
                    )
                }
                if (numero.isNotEmpty()) {
                    Box(
                        Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable {
                                clip.setText(androidx.compose.ui.text.AnnotatedString(formatar(numero)))
                                android.widget.Toast.makeText(ctx, "Número copiado", android.widget.Toast.LENGTH_SHORT).show()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.ContentCopy,
                            contentDescription = "Copiar número",
                            tint = cs.onSurfaceVariant
                        )
                    }
                }
            }
            val chipSel = chips.firstOrNull { it.chave == st.simEscolhido }
            Row(
                Modifier
                    .weight(1f)
                    .padding(horizontal = 6.dp)
                    .height(54.dp)
                    .clip(RoundedCornerShape(27.dp))
                    .background(Verde)
                    .clickable {
                        if (numero.isNotBlank()) {
                            if (temPermissao(ctx, Manifest.permission.CALL_PHONE)) ligar(ctx, numero)
                            else ligarPerm.launch(Manifest.permission.CALL_PHONE)
                        }
                    },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Filled.Call,
                    contentDescription = "Ligar",
                    tint = androidx.compose.ui.graphics.Color.White,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    if (chips.size >= 2 && chipSel != null) "Ligar com ${chipSel.nome}" else "Ligar",
                    color = androidx.compose.ui.graphics.Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    maxLines = 1
                )
            }
            Box(
                Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = { apagar() },
                            onLongPress = { definir("") }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                if (numero.isNotEmpty()) {
                    Icon(
                        Icons.Filled.Backspace,
                        contentDescription = "Apagar",
                        tint = cs.onSurfaceVariant
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }

    if (salvando) {
        NovoContatoDialog(
            numeroInicial = numero,
            aoFechar = { salvando = false },
            aoSalvo = { }
        )
    }
}


@Composable
private fun RowScope.SegmentoChip(titulo: String, detalhe: String, selecionado: Boolean, aoClicar: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val cor = if (selecionado) cs.primary else cs.onSurfaceVariant
    val duasLinhas = detalhe.count { it.isDigit() } > 6
    Column(
        Modifier
            .weight(1f)
            .clip(RoundedCornerShape(21.dp))
            .then(if (selecionado) Modifier.background(cs.surface).border(1.dp, cs.primary.copy(alpha = 0.5f), RoundedCornerShape(21.dp)) else Modifier)
            .clickable(onClick = aoClicar)
            .padding(horizontal = 6.dp, vertical = if (duasLinhas) 6.dp else 11.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (duasLinhas) {
            Text(titulo, style = MaterialTheme.typography.labelLarge, fontWeight = if (selecionado) FontWeight.SemiBold else FontWeight.Normal, color = cor, maxLines = 1)
            Text(detalhe, fontSize = 12.sp, color = cor, maxLines = 1)
        } else {
            Text(
                if (detalhe.isBlank()) titulo else "$titulo · $detalhe",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selecionado) FontWeight.SemiBold else FontWeight.Normal,
                color = cor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun NumerosChipsDialog(chips: List<SimRepo.Chip>, aoFechar: () -> Unit) {
    val rotulos = remember { chips.map { mutableStateOf(it.rotulo) } }
    val numeros = remember { chips.map { mutableStateOf(SimRepo.numeroManual(it.chave)) } }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = aoFechar,
        title = { Text("Nome e número dos chips") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Use o nome (ex.: Vivo, Claro), o número ou os dois. Se houver nome, só ele aparece no botão; sem nome, aparece o número.",
                    style = MaterialTheme.typography.bodySmall
                )
                chips.forEachIndexed { i, c ->
                    Text(c.nome, fontWeight = FontWeight.SemiBold)
                    androidx.compose.material3.OutlinedTextField(
                        value = rotulos[i].value,
                        onValueChange = { rotulos[i].value = it.take(14) },
                        label = { Text("Nome (operadora)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    androidx.compose.material3.OutlinedTextField(
                        value = numeros[i].value,
                        onValueChange = { numeros[i].value = it },
                        label = { Text("Número com DDD") },
                        singleLine = true,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            keyboardType = androidx.compose.ui.text.input.KeyboardType.Phone
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                chips.forEachIndexed { i, c ->
                    SimRepo.salvarRotulo(c.chave, rotulos[i].value)
                    SimRepo.salvarNumero(c.chave, numeros[i].value)
                }
                aoFechar()
            }) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = aoFechar) { Text("Cancelar") } }
    )
}
