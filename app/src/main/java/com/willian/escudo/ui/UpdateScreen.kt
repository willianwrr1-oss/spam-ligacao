package com.willian.escudo.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.willian.escudo.BuildConfig
import com.willian.escudo.data.Updater

private val VerdeSelo = Color(0xFF1D9E75)
private val AmareloSelo = Color(0xFFFAC775)

/** Selo de versão nova: círculo verde com "!" amarelo e um halo que pulsa (parado se as animações estiverem desligadas). */
@Composable
fun SeloUpdate(tamanho: Dp = 18.dp) {
    val ctx = LocalContext.current
    val semAnimacao = remember {
        try {
            Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        } catch (e: Exception) {
            false
        }
    }
    var escala = 1f
    var opacidade = 0.0f
    if (!semAnimacao) {
        val t = rememberInfiniteTransition(label = "selo")
        val e by t.animateFloat(
            initialValue = 1f, targetValue = 1.9f,
            animationSpec = infiniteRepeatable(tween(1300), RepeatMode.Restart), label = "escala"
        )
        val o by t.animateFloat(
            initialValue = 0.55f, targetValue = 0f,
            animationSpec = infiniteRepeatable(tween(1300), RepeatMode.Restart), label = "alpha"
        )
        escala = e
        opacidade = o
    }
    Box(Modifier.size(tamanho), contentAlignment = Alignment.Center) {
        if (!semAnimacao) {
            Box(
                Modifier
                    .size(tamanho)
                    .scale(escala)
                    .alpha(opacidade)
                    .clip(CircleShape)
                    .background(VerdeSelo)
            )
        }
        Box(
            Modifier
                .size(tamanho)
                .clip(CircleShape)
                .background(VerdeSelo),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "!",
                color = AmareloSelo,
                fontWeight = FontWeight.ExtraBold,
                fontSize = (tamanho.value * 0.7f).sp
            )
        }
    }
}

/** Cartão que aparece em Ajustes: resumo + botão que abre a página Update. */
@Composable
fun UpdateResumo() {
    val e by Updater.estado.collectAsState()
    var aberto by remember { mutableStateOf(false) }
    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Download, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Update", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium)
                Text(
                    if (Updater.temNova(e)) "Nova versão ${e.versao!!.nome} disponível"
                    else "Versão instalada ${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (Updater.mostrarSelo(e)) {
                SeloUpdate(20.dp)
                Spacer(Modifier.width(12.dp))
            }
            Button(onClick = { aberto = true }) { Text("Update") }
        }
    }
    if (aberto) UpdateTela { aberto = false }
}

private fun mb(b: Long): String = String.format(java.util.Locale.US, "%.1f MB", b / 1_048_576.0)

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun UpdateTela(aoFechar: () -> Unit) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val e by Updater.estado.collectAsState()
    var agoraNao by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = aoFechar,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Surface(Modifier.fillMaxSize(), color = cs.background) {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    ScreenHeader("Update") {
                        TextButton(onClick = aoFechar) { Text("Fechar") }
                    }
                }

                // Versão instalada + verificar
                item {
                    AppCard {
                        Text("Versão instalada", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                        Text(
                            "${BuildConfig.VERSION_NAME} (código ${BuildConfig.VERSION_CODE})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Última verificação: " + (if (e.ultimaVerificacao > 0) fmtTime(e.ultimaVerificacao) else "nunca"),
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = { Updater.verificar(ctx) }, enabled = !e.verificando) {
                            Text(if (e.verificando) "Verificando..." else "Verificar agora")
                        }
                        if (e.erro != null) {
                            Spacer(Modifier.height(8.dp))
                            Text(e.erro ?: "", color = cs.error, style = MaterialTheme.typography.bodySmall)
                        }
                        if (e.versao != null && !Updater.temNova(e) && e.erro == null && !e.verificando) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Você está na versão mais recente.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                }

                // Nova versão
                val v = e.versao
                if (v != null && Updater.temNova(e)) {
                    if (v.codigo == e.ignorada) {
                        item {
                            AppCard {
                                Text("Versão ${v.nome} ignorada", fontWeight = FontWeight.SemiBold)
                                Text(
                                    "Você mandou ignorar esta versão, então o selo está desligado.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                                TextButton(onClick = { Updater.voltarAAvisar(ctx) }) { Text("Voltar a avisar") }
                            }
                        }
                    } else if (!agoraNao) {
                        item {
                            AppCard(color = cs.secondaryContainer) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    SeloUpdate(18.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        "Nova versão ${v.nome}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = cs.onSecondaryContainer
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    listOfNotNull(
                                        v.data.takeIf { it.isNotBlank() },
                                        v.tamanho.takeIf { it > 0 }?.let { mb(it) }
                                    ).joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSecondaryContainer
                                )
                                if (v.notas.isNotBlank()) {
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        "Novidades",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = cs.onSecondaryContainer
                                    )
                                    Column(Modifier.heightIn(max = 220.dp).verticalScroll(rememberScrollState())) {
                                        Text(
                                            v.notas,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cs.onSecondaryContainer
                                        )
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                                if (e.baixando) {
                                    val frac = if (e.total > 0) (e.progresso.toFloat() / e.total).coerceIn(0f, 1f) else 0f
                                    if (e.total > 0) LinearProgressIndicator(progress = { frac }, modifier = Modifier.fillMaxWidth())
                                    else LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        if (e.total > 0) "Baixando ${(frac * 100).toInt()}% (${mb(e.progresso)} de ${mb(e.total)})"
                                        else "Baixando ${mb(e.progresso)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSecondaryContainer
                                    )
                                } else {
                                    Button(onClick = { Updater.atualizarAgora(ctx) }, modifier = Modifier.fillMaxWidth()) {
                                        Text("Atualizar agora")
                                    }
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(onClick = { agoraNao = true }, modifier = Modifier.weight(1f)) {
                                            Text("Agora não")
                                        }
                                        OutlinedButton(
                                            onClick = { Updater.ignorar(ctx, v.codigo) },
                                            modifier = Modifier.weight(1f)
                                        ) { Text("Ignorar esta versão", maxLines = 2, fontSize = 12.sp) }
                                    }
                                }
                                if (e.aviso != null) {
                                    Spacer(Modifier.height(8.dp))
                                    Text(e.aviso ?: "", style = MaterialTheme.typography.bodySmall, color = cs.onSecondaryContainer)
                                }
                                if (e.erroInstalacao != null) {
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        "Não deu para atualizar dentro do app: ${e.erroInstalacao}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.error
                                    )
                                    TextButton(onClick = {
                                        try {
                                            ctx.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse(v.apkUrl))
                                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            )
                                        } catch (ex: Exception) {
                                        }
                                    }) { Text("Baixar pelo navegador") }
                                }
                            }
                        }
                    }
                }

                // Busca automática
                item {
                    AppCard {
                        Text("Busca automática", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Chip("Só quando eu pedir", e.frequencia == 0, { Updater.definirFrequencia(ctx, 0) })
                            Chip("Ao abrir o app", e.frequencia == 1, { Updater.definirFrequencia(ctx, 1) })
                            Chip("Uma vez por dia", e.frequencia == 2, { Updater.definirFrequencia(ctx, 2) })
                            Chip("Uma vez por semana", e.frequencia == 3, { Updater.definirFrequencia(ctx, 3) })
                        }
                        if (e.frequencia == 2 || e.frequencia == 3) {
                            Spacer(Modifier.height(4.dp))
                            Stepper("Horário", e.hora, 0, 23, 1, { String.format(java.util.Locale.US, "%02d:00", it) }) {
                                Updater.definirHora(ctx, it)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "A busca roda com o app aberto ou ao voltar para ele. Nada é baixado nem instalado sem você tocar em Atualizar agora. " +
                                "O Android sempre pede a sua confirmação final para instalar.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
                item {
                    AppCard {
                        Text("Bom saber", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "• A atualização é baixada aqui dentro, com a barra de progresso, e o instalador do Android abre direto. " +
                                "O arquivo baixado é apagado na próxima vez que o app abrir.\n" +
                                "• A primeira instalação com este recurso é manual (APK baixado pelo navegador). Versões antigas, sem o Update, continuam precisando disso uma vez.\n" +
                                "• A confirmação final do Android (\"Deseja atualizar este app?\") sempre aparece: sem root não existe instalação silenciosa.\n" +
                                "• O app instalado na Pasta Segura é outra cópia e precisa ser atualizado lá também.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
                item { Spacer(Modifier.navigationBarsPadding().height(24.dp)) }
            }
        }
    }
}
