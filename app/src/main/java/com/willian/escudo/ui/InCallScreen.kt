package com.willian.escudo.ui

import android.os.Handler
import android.os.Looper
import android.telecom.Call
import android.telecom.CallAudioState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.willian.escudo.call.CallManager
import com.willian.escudo.data.Action
import com.willian.escudo.data.ContactsRepo
import com.willian.escudo.data.FotoRepo
import com.willian.escudo.data.Decisao
import com.willian.escudo.data.Ia
import com.willian.escudo.call.Suspeita
import androidx.compose.ui.graphics.asImageBitmap
import com.willian.escudo.data.Rule
import com.willian.escudo.data.RuleType
import com.willian.escudo.data.SimRepo
import com.willian.escudo.data.Store
import com.willian.escudo.data.newId
import com.willian.escudo.engine.PhoneUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Locale

private fun cronometro(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    val h = s / 3600
    val m = (s % 3600) / 60
    val seg = s % 60
    return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, seg)
    else String.format(Locale.US, "%02d:%02d", m, seg)
}

@Composable
fun InCallScreen(aoFechar: () -> Unit) {
    FundoChamada { InCallInterno(aoFechar) }
}

@Composable
private fun InCallInterno(aoFechar: () -> Unit) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val chamadas by CallManager.calls.collectAsState()
    val versao by CallManager.version.collectAsState()
    val audio by CallManager.audio.collectAsState()
    val log by Store.log.collectAsState()

    var agora by remember { mutableStateOf(System.currentTimeMillis()) }
    var mostrarTeclado by remember { mutableStateOf(false) }
    var digitados by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            agora = System.currentTimeMillis()
        }
    }
    val pendente by CallManager.pendente.collectAsState()
    LaunchedEffect(chamadas.isEmpty()) {
        if (chamadas.isEmpty()) {
            delay(900)
            // Dá um tempinho para a IA terminar de analisar; se ela tiver uma pergunta, fica na tela.
            var espera = 0
            while (CallManager.avaliando.value && espera < 3000) {
                delay(100)
                espera += 100
            }
            if (CallManager.pendente.value == null) aoFechar()
        }
    }

    val c: Call? = remember(chamadas, versao) { CallManager.principal() }
    if (c == null) {
        val v = pendente
        Box(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            if (v != null) {
                CartaoSuspeitoNaChamada(
                    numero = v.numero, nota = v.nota, motivos = v.motivos,
                    temGrupo = v.prefixo.length >= 7, pref = v.prefixo,
                    aoDecidir = { acao ->
                        Decisao.aplicar(ctx, acao, v.nacional, v.prefixo, v.x)
                        Suspeita.limpar(ctx)
                        CallManager.pendente.value = null
                        aoFechar()
                    }
                )
            } else {
                Text("Chamada encerrada", style = MaterialTheme.typography.titleLarge, color = cs.onBackground)
            }
        }
        return
    }

    val estado = CallManager.estado(c)
    val numero = CallManager.numero(c)
    val oculto = numero.isNullOrBlank()
    val nome by produceState<String?>(null, numero) {
        value = if (oculto) null else withContext(Dispatchers.IO) { ContactsRepo.nomePara(ctx, numero ?: "") }
    }
    val bonito = PhoneUtil.pretty(numero, oculto)
    val previa by produceState<Ia.Previa?>(null, numero, estado == Call.STATE_RINGING) {
        value = if (estado != Call.STATE_RINGING || oculto) null else withContext(Dispatchers.IO) {
            try {
                Ia.previa(ctx, numero ?: "")
            } catch (e: Exception) {
                null
            }
        }
    }

    val alerta = remember(log, numero) {
        val nac = PhoneUtil.parse(numero).national
        val t = System.currentTimeMillis()
        log.firstOrNull {
            t - it.time < 5 * 60_000L && it.outcome != Action.ALLOW &&
                (if (oculto) it.hidden else it.national == nac)
        }
    }

    val duracao = if (c.details != null && c.details.connectTimeMillis > 0)
        agora - c.details.connectTimeMillis else 0L
    val status = when (estado) {
        Call.STATE_RINGING -> "Chamada recebida"
        Call.STATE_DIALING, Call.STATE_CONNECTING, Call.STATE_PULLING_CALL -> "Chamando…"
        Call.STATE_HOLDING -> "Em espera · " + cronometro(duracao)
        Call.STATE_ACTIVE -> cronometro(duracao)
        Call.STATE_DISCONNECTING, Call.STATE_DISCONNECTED -> "Encerrando…"
        else -> "…"
    }
    val tocando = estado == Call.STATE_RINGING
    val mudo = audio?.isMuted == true
    val viva = audio?.route == CallAudioState.ROUTE_SPEAKER
    val outras = chamadas.filter { it != c }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(16.dp))

        if (alerta != null) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Ambar.copy(alpha = 0.16f))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Warning, contentDescription = null, tint = Ambar)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("Chamada suspeita", fontWeight = FontWeight.SemiBold, color = cs.onSurface)
                    Text(
                        alerta.reason,
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }
        }

        previa?.let {
            Spacer(Modifier.height(8.dp))
            FaixaPossivelGolpe(it.nota, it.motivos)
        }

        Spacer(Modifier.weight(1f))

        val foto by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, numero) {
            value = if (oculto) null else withContext(Dispatchers.IO) {
                FotoRepo.foto(ctx, numero)?.asImageBitmap()
            }
        }
        AvatarChamada(foto, ondas = tocando || estado == Call.STATE_DIALING || estado == Call.STATE_CONNECTING)
        Spacer(Modifier.height(6.dp))
        Text(
            nome ?: bonito,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            color = cs.onBackground
        )
        if (nome != null) {
            Text(bonito, style = MaterialTheme.typography.bodyLarge, color = cs.onSurfaceVariant)
        }
        PhoneUtil.origem(numero)?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(6.dp))
        Text(status, style = MaterialTheme.typography.titleMedium, color = cs.primary)
        val qualidade = listOfNotNull(
            if (c.details?.hasProperty(Call.Details.PROPERTY_HIGH_DEF_AUDIO) == true) "HD" else null,
            if (c.details?.hasProperty(Call.Details.PROPERTY_WIFI) == true) "Wi-Fi" else null
        ).joinToString(" · ")
        if (qualidade.isNotEmpty()) {
            Text(
                "Áudio $qualidade",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = cs.tertiary,
                textAlign = TextAlign.Center
            )
        }
        val chipRotulo = remember(c, versao) { SimRepo.rotuloDe(ctx, c.details?.accountHandle) }
        if (chipRotulo != null) {
            Text(
                if (tocando) "Recebida no $chipRotulo" else chipRotulo,
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }

        if (tocando) {
            Spacer(Modifier.height(10.dp))
            AnaliseChamada(c, numero, oculto)
        }

        if (mostrarTeclado && !tocando) {
            Spacer(Modifier.height(8.dp))
            Text(
                digitados.takeLast(18),
                fontSize = 22.sp,
                maxLines = 1,
                color = cs.onBackground,
                modifier = Modifier.height(30.dp)
            )
        }

        outras.forEach { o ->
            Spacer(Modifier.height(10.dp))
            val on = CallManager.numero(o)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(cs.surfaceContainerHigh)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(PhoneUtil.pretty(on, on.isNullOrBlank()), fontWeight = FontWeight.SemiBold)
                    Text(
                        if (CallManager.estado(o) == Call.STATE_RINGING) "Chamada em espera tocando" else "Em espera",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
                TextButton(onClick = {
                    if (CallManager.estado(o) == Call.STATE_RINGING) {
                        c.hold()
                        CallManager.atender(o)
                    } else {
                        c.hold()
                        o.unhold()
                    }
                }) { Text(if (CallManager.estado(o) == Call.STATE_RINGING) "Atender" else "Alternar") }
            }
        }

        Spacer(Modifier.weight(1f))

        if (tocando) {
            BotaoDeslizar(
                aoRecusar = { CallManager.recusar(c) },
                aoAtender = { CallManager.atender(c) }
            )
            Spacer(Modifier.height(6.dp))
            if (!oculto) {
                TextButton(onClick = {
                    val p = PhoneUtil.parse(numero)
                    if (p.national.isNotEmpty()) {
                        Store.upsertRule(
                            Rule(
                                newId(), RuleType.EXACT, "Bloqueio: $bonito",
                                p.national, action = Action.BLOCK
                            )
                        )
                    }
                    CallManager.recusar(c)
                }) { Text("Recusar e bloquear este número", color = cs.error) }
                val pp = PhoneUtil.parse(numero)
                if (!pp.international && pp.ddd.isNotEmpty() && pp.national.length >= 10) {
                    val ini = pp.national.take(7)
                    TextButton(onClick = {
                        Store.upsertRule(
                            Rule(
                                newId(), RuleType.PREFIX, "Bloqueio: começa com $ini",
                                ini, action = Action.BLOCK
                            )
                        )
                        CallManager.recusar(c)
                    }) { Text("Recusar e bloquear tudo que começa com $ini", color = cs.error) }
                }
            }
        } else {
            if (mostrarTeclado) {
                Keypad(
                    aoTocar = { ch ->
                        digitados += ch
                        try {
                            c.playDtmfTone(ch)
                            Handler(Looper.getMainLooper()).postDelayed({
                                try {
                                    c.stopDtmfTone()
                                } catch (e: Exception) {
                                }
                            }, 150)
                        } catch (e: Exception) {
                        }
                    },
                    tamanho = 60
                )
                Spacer(Modifier.height(12.dp))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                BotaoGrade(if (mudo) Icons.Filled.MicOff else Icons.Filled.Mic, "Mudo", mudo) { CallManager.mudo(!mudo) }
                BotaoGrade(Icons.Filled.Dialpad, "Teclado", mostrarTeclado) { mostrarTeclado = !mostrarTeclado }
                BotaoGrade(Icons.Filled.VolumeUp, "Viva-voz", viva) { CallManager.vivaVoz(!viva) }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                BotaoGrade(
                    if (estado == Call.STATE_HOLDING) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                    "Espera", estado == Call.STATE_HOLDING
                ) { CallManager.alternarEspera(c) }
                BotaoGrade(Icons.Filled.PersonAdd, "Adicionar") {
                    ctx.startActivity(
                        android.content.Intent(ctx, com.willian.escudo.MainActivity::class.java)
                            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
                BotaoGrade(Icons.Filled.Block, "Bloquear") {
                    val p = PhoneUtil.parse(numero)
                    if (!oculto && p.national.isNotEmpty()) {
                        Store.upsertRule(Rule(newId(), RuleType.EXACT, "Bloqueio: $bonito", p.national, action = Action.BLOCK))
                    }
                    CallManager.desligar(c)
                }
            }
            Spacer(Modifier.height(18.dp))
            BotaoEncerrar("Desligar", Icons.Filled.CallEnd) { CallManager.desligar(c) }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun BotaoRedondo(
    icone: ImageVector,
    rotulo: String,
    fundo: Color,
    cor: Color,
    aoClicar: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(fundo)
                .clickable(onClick = aoClicar),
            contentAlignment = Alignment.Center
        ) {
            Icon(icone, contentDescription = rotulo, tint = cor, modifier = Modifier.size(32.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(rotulo, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun BotaoControle(icone: ImageVector, rotulo: String, ativo: Boolean, aoClicar: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val cyber = com.willian.escudo.data.Store.settings.collectAsState().value.visualChamada == 1
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(60.dp)
                .clip(if (cyber) RoundedCornerShape(20.dp) else CircleShape)
                .background(if (ativo) cs.primary else cs.surfaceContainerHigh)
                .clickable(onClick = aoClicar),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icone,
                contentDescription = rotulo,
                tint = if (ativo) cs.onPrimary else cs.onSurface
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(rotulo, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
    }
}
