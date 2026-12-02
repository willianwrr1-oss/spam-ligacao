package com.willian.escudo.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.VolumeUp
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.willian.escudo.data.ContactsRepo
import com.willian.escudo.data.FotoRepo
import com.willian.escudo.engine.PhoneUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Tela de chamada SIMULADA: mesma aparência da real, mas sem ligação de verdade. */
@Composable
fun SimulacaoScreen(numero: String, comecaAtendida: Boolean, aoFechar: () -> Unit, aoAtender: () -> Unit = {}) {
    FundoChamada { SimulacaoConteudo(numero, comecaAtendida, aoFechar, aoAtender) }
}

@Composable
private fun SimulacaoConteudo(numero: String, comecaAtendida: Boolean, aoFechar: () -> Unit, aoAtender: () -> Unit) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    var atendida by remember { mutableStateOf(comecaAtendida) }
    var segundos by remember { mutableStateOf(0) }
    var mudo by remember { mutableStateOf(false) }
    var viva by remember { mutableStateOf(false) }
    var teclado by remember { mutableStateOf(false) }
    var espera by remember { mutableStateOf(false) }
    var cartao by remember { mutableStateOf(false) }
    val oculto = numero.isBlank()
    val bonito = PhoneUtil.pretty(numero, oculto)
    val nome by produceState<String?>(null, numero) {
        value = if (oculto) null else withContext(Dispatchers.IO) { ContactsRepo.nomePara(ctx, numero) }
    }
    val foto by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, numero) {
        value = if (oculto) null else withContext(Dispatchers.IO) { FotoRepo.foto(ctx, numero)?.asImageBitmap() }
    }
    LaunchedEffect(atendida) {
        while (atendida) {
            delay(1000)
            segundos++
        }
    }

    if (cartao) {
        androidx.compose.foundation.layout.Box(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            val pref = PhoneUtil.parse(numero).national.take(7)
            CartaoSuspeitoNaChamada(
                numero = numero, nota = 72,
                motivos = listOf(
                    "Desligou em 2s depois de atendida",
                    "Sem histórico com este número",
                    "3 números do mesmo grupo ligaram na última hora"
                ),
                temGrupo = pref.length >= 7, pref = pref,
                aoDecidir = { aoFechar() },
                exemplo = true
            )
        }
        return
    }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(8.dp))
        Text(
            "SIMULAÇÃO — não é uma ligação de verdade · visual ${if (chamadaCyber()) "Cyber" else "Roxo"}",
            style = MaterialTheme.typography.labelMedium,
            color = cs.tertiary,
            fontWeight = FontWeight.Bold
        )
        if (!atendida) {
            Spacer(Modifier.height(8.dp))
            FaixaPossivelGolpe(
                72,
                listOf("Você já bloqueou 2 número(s) do mesmo grupo", "3 números do mesmo grupo ligaram na última hora"),
                exemplo = true
            )
        }
        AvatarChamada(foto, ondas = !atendida, tamanho = 140)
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
            color = cs.onBackground
        )
        Text("Áudio HD (exemplo)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = cs.tertiary)

        Spacer(Modifier.height(10.dp))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            AnaliseChamada(null, numero, oculto)
        }
        Spacer(Modifier.height(10.dp))

        if (!atendida) {
            BotaoDeslizar(aoRecusar = { aoFechar() }, aoAtender = { atendida = true; aoAtender() })
            Spacer(Modifier.height(28.dp))
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                BotaoGrade(if (mudo) Icons.Filled.MicOff else Icons.Filled.Mic, "Mudo", mudo) { mudo = !mudo }
                BotaoGrade(Icons.Filled.Dialpad, "Teclado", teclado) { teclado = !teclado }
                BotaoGrade(Icons.Filled.VolumeUp, "Viva-voz", viva) { viva = !viva }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                BotaoGrade(Icons.Filled.Pause, "Espera", espera) { espera = !espera }
                BotaoGrade(Icons.Filled.PersonAdd, "Adicionar") { }
                BotaoGrade(Icons.Filled.Block, "Bloquear") { }
            }
            Spacer(Modifier.height(18.dp))
            BotaoEncerrar("Desligar", Icons.Filled.CallEnd) { cartao = true }
            Spacer(Modifier.height(24.dp))
        }
    }
}
