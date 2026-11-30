package com.willian.escudo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.willian.escudo.data.ContactsRepo
import com.willian.escudo.engine.PhoneUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Tela de chamada SIMULADA: mesma aparência da real, mas sem ligação de verdade. */
@Composable
fun SimulacaoScreen(numero: String, comecaAtendida: Boolean, aoFechar: () -> Unit) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    var atendida by remember { mutableStateOf(comecaAtendida) }
    var segundos by remember { mutableStateOf(0) }
    var mudo by remember { mutableStateOf(false) }
    var viva by remember { mutableStateOf(false) }
    val oculto = numero.isBlank()
    val bonito = PhoneUtil.pretty(numero, oculto)
    val nome by produceState<String?>(null, numero) {
        value = if (oculto) null else withContext(Dispatchers.IO) { ContactsRepo.nomePara(ctx, numero) }
    }
    LaunchedEffect(atendida) {
        while (atendida) {
            delay(1000)
            segundos++
        }
    }
    val verde = Color(0xFF2E7D32)
    val vermelho = Color(0xFFC62828)

    Column(
        Modifier
            .fillMaxSize()
            .background(cs.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(12.dp))
        Text(
            "SIMULAÇÃO — não é uma ligação de verdade",
            style = MaterialTheme.typography.labelMedium,
            color = cs.tertiary,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(12.dp))
        Box(
            Modifier.size(96.dp).clip(CircleShape).background(cs.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            val inicial = nome?.firstOrNull()?.uppercaseChar()
            if (inicial != null && inicial.isLetter()) {
                Text(inicial.toString(), fontSize = 40.sp, fontWeight = FontWeight.Bold, color = cs.onPrimaryContainer)
            } else {
                Icon(Icons.Filled.Person, null, tint = cs.onPrimaryContainer, modifier = Modifier.size(48.dp))
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            nome ?: bonito,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            color = cs.onBackground
        )
        if (nome != null) Text(bonito, style = MaterialTheme.typography.bodyLarge, color = cs.onSurfaceVariant)
        PhoneUtil.origem(numero)?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            if (atendida) "%02d:%02d".format(segundos / 60, segundos % 60) else "Chamada recebida",
            style = MaterialTheme.typography.titleMedium,
            color = cs.primary
        )
        Text("Áudio HD (exemplo)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = cs.tertiary)

        Spacer(Modifier.height(10.dp))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            AnaliseChamada(null, numero, oculto)
        }
        Spacer(Modifier.height(10.dp))

        if (!atendida) {
            Row(Modifier.fillMaxWidth().padding(bottom = 24.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                BotaoRedondo("Recusar", Icons.Filled.CallEnd, vermelho) { aoFechar() }
                BotaoRedondo("Atender", Icons.Filled.Call, verde) { atendida = true }
            }
        } else {
            Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                BotaoRedondo(if (mudo) "Mudo ligado" else "Mudo", if (mudo) Icons.Filled.MicOff else Icons.Filled.Mic, cs.secondary) { mudo = !mudo }
                BotaoRedondo("Teclado", Icons.Filled.Dialpad, cs.secondary) { }
                BotaoRedondo(if (viva) "Viva-voz on" else "Viva-voz", Icons.Filled.VolumeUp, cs.secondary) { viva = !viva }
            }
            Row(Modifier.fillMaxWidth().padding(bottom = 24.dp), horizontalArrangement = Arrangement.Center) {
                BotaoRedondo("Desligar", Icons.Filled.CallEnd, vermelho) { aoFechar() }
            }
        }
    }
}

@Composable
private fun BotaoRedondo(texto: String, icone: androidx.compose.ui.graphics.vector.ImageVector, cor: Color, aoClicar: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(68.dp).clip(CircleShape).background(cor).clickable { aoClicar() },
            contentAlignment = Alignment.Center
        ) {
            Icon(icone, contentDescription = texto, tint = Color.White, modifier = Modifier.size(30.dp))
        }
        Spacer(Modifier.height(4.dp))
        Text(texto, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onBackground)
    }
}
