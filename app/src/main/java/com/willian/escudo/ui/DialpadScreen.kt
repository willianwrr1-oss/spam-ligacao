package com.willian.escudo.ui

import android.Manifest
import android.app.role.RoleManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.willian.escudo.data.ContactsRepo
import com.willian.escudo.data.SimRepo
import com.willian.escudo.data.Store
import com.willian.escudo.engine.PhoneUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val TECLAS = listOf(
    "1" to "", "2" to "ABC", "3" to "DEF",
    "4" to "GHI", "5" to "JKL", "6" to "MNO",
    "7" to "PQRS", "8" to "TUV", "9" to "WXYZ",
    "*" to "", "0" to "+", "#" to ""
)

/** Teclado numérico reaproveitado no discador e na tela de chamada (tons DTMF). */
@Composable
fun Keypad(
    aoTocar: (Char) -> Unit,
    aoSegurarZero: (() -> Unit)? = null,
    tamanho: Int = 76
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        TECLAS.chunked(3).forEach { linha ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                linha.forEach { (d, letras) ->
                    Tecla(d, letras, tamanho, aoTocar) {
                        if (d == "0") aoSegurarZero?.invoke()
                    }
                }
            }
        }
    }
}

@Composable
private fun Tecla(
    digito: String,
    letras: String,
    tamanho: Int,
    aoTocar: (Char) -> Unit,
    aoSegurar: () -> Unit
) {
    Box(
        Modifier
            .size(tamanho.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .pointerInput(digito) {
                detectTapGestures(
                    onTap = { aoTocar(digito[0]) },
                    onLongPress = { aoSegurar() }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                digito,
                fontSize = if (tamanho >= 70) 28.sp else 24.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (letras.isNotEmpty()) {
                Text(
                    letras,
                    fontSize = 9.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun DialpadScreen(tick: Int, inicial: String?, consumido: () -> Unit) {
    val ctx = LocalContext.current
    val clip = LocalClipboardManager.current
    var numero by remember { mutableStateOf("") }
    var salvando by remember { mutableStateOf(false) }
    var discador by remember(tick) { mutableStateOf(papelRetido(ctx, RoleManager.ROLE_DIALER)) }
    val temContatos = temPermissao(ctx, Manifest.permission.READ_CONTACTS)
    val st by Store.settings.collectAsState()
    var temEstado by remember(tick) { mutableStateOf(temPermissao(ctx, Manifest.permission.READ_PHONE_STATE)) }
    val simPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        temEstado = temPermissao(ctx, Manifest.permission.READ_PHONE_STATE)
    }
    val chips = remember(tick, temEstado) { SimRepo.listar(ctx) }
    val doisChips = remember {
        try {
            ctx.getSystemService(TelephonyManager::class.java).phoneCount >= 2
        } catch (e: Exception) {
            false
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
            numero = limparNumero(inicial)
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
                    "Para atender e fazer ligações por aqui, defina o Escudo como app de telefone padrão.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onPrimaryContainer
                )
                Spacer(Modifier.height(8.dp))
                Button(onClick = {
                    intentPapel(ctx, RoleManager.ROLE_DIALER)?.let { papelLauncher.launch(it) }
                }) { Text("Definir como padrão") }
            }
        }

        Spacer(Modifier.weight(1f))

        sugestoes.forEach { (nome, num) ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { numero = limparNumero(num) }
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
        val exibido = if (digitos.length in 10..11 && digitos == numero) PhoneUtil.pretty(numero, false) else numero
        Text(
            if (exibido.isEmpty()) " " else exibido,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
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

        if (chips.size >= 2) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Chip("Automático", st.simEscolhido.isBlank(), {
                    Store.updateSettings { s -> s.copy(simEscolhido = "") }
                })
                chips.forEach { c ->
                    Chip(c.curto, st.simEscolhido == c.chave, {
                        Store.updateSettings { s -> s.copy(simEscolhido = c.chave) }
                    })
                }
            }
        } else if (doisChips && !temEstado) {
            TextButton(onClick = {
                simPerm.launch(
                    arrayOf(
                        Manifest.permission.READ_PHONE_STATE,
                        Manifest.permission.READ_PHONE_NUMBERS
                    )
                )
            }) { Text("Escolher o chip da ligação") }
        }

        Keypad(
            aoTocar = { numero += it },
            aoSegurarZero = { numero += "+" }
        )

        Spacer(Modifier.height(14.dp))

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .clickable {
                        val t = clip.getText()?.text
                        if (!t.isNullOrBlank()) numero = limparNumero(t)
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.ContentPaste,
                    contentDescription = "Colar número",
                    tint = cs.onSurfaceVariant
                )
            }
            Box(
                Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(Verde)
                    .clickable {
                        if (numero.isNotBlank()) {
                            if (temPermissao(ctx, Manifest.permission.CALL_PHONE)) ligar(ctx, numero)
                            else ligarPerm.launch(Manifest.permission.CALL_PHONE)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.Call,
                    contentDescription = "Ligar",
                    tint = androidx.compose.ui.graphics.Color.White,
                    modifier = Modifier.size(32.dp)
                )
            }
            Box(
                Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = { if (numero.isNotEmpty()) numero = numero.dropLast(1) },
                            onLongPress = { numero = "" }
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
