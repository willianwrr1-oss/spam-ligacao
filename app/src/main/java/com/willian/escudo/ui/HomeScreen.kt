package com.willian.escudo.ui

import android.Manifest
import android.app.role.RoleManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.border
import androidx.compose.animation.core.LinearEasing
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Add
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.willian.escudo.data.Action
import com.willian.escudo.data.LogEntry
import com.willian.escudo.data.Store
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private fun papelAtivo(ctx: Context): Boolean = try {
    ctx.getSystemService(RoleManager::class.java).isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
} catch (e: Exception) {
    false
}

private fun permitido(ctx: Context, p: String): Boolean =
    ContextCompat.checkSelfPermission(ctx, p) == PackageManager.PERMISSION_GRANTED

private fun notificacaoOk(ctx: Context): Boolean =
    Build.VERSION.SDK_INT < 33 || permitido(ctx, Manifest.permission.POST_NOTIFICATIONS)

private fun inicioDoDia(offsetDias: Int = 0): Long {
    val c = Calendar.getInstance()
    c.set(Calendar.HOUR_OF_DAY, 0)
    c.set(Calendar.MINUTE, 0)
    c.set(Calendar.SECOND, 0)
    c.set(Calendar.MILLISECOND, 0)
    c.add(Calendar.DAY_OF_YEAR, -offsetDias)
    return c.timeInMillis
}

@Composable
fun HomeScreen(
    tick: Int,
    abrirHistorico: () -> Unit,
    abrirRegras: () -> Unit = {},
    abrirAjustes: () -> Unit = {},
    abrirTeclado: () -> Unit = {}
) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val st by Store.settings.collectAsState()
    val log by Store.log.collectAsState()

    var papel by remember(tick) { mutableStateOf(papelAtivo(ctx)) }
    var temContatos by remember(tick) { mutableStateOf(permitido(ctx, Manifest.permission.READ_CONTACTS)) }
    var temNotif by remember(tick) { mutableStateOf(notificacaoOk(ctx)) }

    val papelLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        papel = papelAtivo(ctx)
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        temContatos = permitido(ctx, Manifest.permission.READ_CONTACTS)
        temNotif = notificacaoOk(ctx)
    }
    val ativarFiltro = {
        try {
            val rm = ctx.getSystemService(RoleManager::class.java)
            papelLauncher.launch(rm.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING))
        } catch (e: Exception) {
        }
    }

    val hoje = inicioDoDia()
    val bloqueadasHoje = log.count { it.outcome == Action.BLOCK && it.time >= hoje }
    val suspeitasHoje = log.count { it.outcome == Action.SILENCE && it.time >= hoje }
    val ativo = papel && st.masterOn
    val modo = when (st.nivelRigor) { 1 -> "Rigoroso"; 2 -> "Fortaleza"; else -> "Equilibrado" }

    val semana = (6 downTo 0).map { i ->
        val ini = inicioDoDia(i)
        val fim = ini + 24L * 60 * 60 * 1000
        Triple(ini, log.count { it.outcome == Action.BLOCK && it.time >= ini && it.time < fim }, i == 0)
    }
    val totalSemana = log.count { it.time >= inicioDoDia(6) }
    val interceptadasSemana = log.count { it.time >= inicioDoDia(6) && it.outcome != Action.ALLOW }
    val eficiencia = if (totalSemana == 0) null else interceptadasSemana * 100 / totalSemana
    val iaLigada = com.willian.escudo.data.IaConfig.ligada(ctx)

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Chamadas PRO", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                        Spacer(Modifier.width(8.dp))
                        Box(Modifier.size(8.dp).clip(CircleShape).background(if (ativo) cs.primary else cs.outline))
                    }
                    Text(
                        when {
                            !papel -> "Filtro não ativado"
                            st.masterOn -> "Vigilância ativa • Modo $modo"
                            else -> "Proteção pausada"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(cs.surfaceContainer)
                        .border(1.dp, cs.outlineVariant, RoundedCornerShape(14.dp))
                        .clickable(onClick = abrirAjustes),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Settings, contentDescription = "Ajustes", tint = cs.onSurface)
                }
            }
        }

        item {
            Hero(
                papel = papel,
                ligado = st.masterOn,
                bloqueadasHoje = bloqueadasHoje,
                aoToque = {
                    if (!papel) ativarFiltro() else Store.updateSettings { it.copy(masterOn = !it.masterOn) }
                }
            )
        }

        item {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AtalhoFiltro(Icons.Filled.Science, "Simular chamada", cs.primary) {
                    com.willian.escudo.call.Simulacao.iniciar(ctx, "11999990000", true, 0)
                }
                AtalhoFiltro(Icons.Filled.Add, "Nova regra", Ambar, abrirRegras)
                AtalhoFiltro(Icons.Filled.Dialpad, "Discar / Verificar", cs.onSurface, abrirTeclado)
                AtalhoFiltro(Icons.Filled.History, "Histórico", cs.primary, abrirHistorico)
            }
        }

        if (!temContatos || !temNotif) {
            item {
                AppCard {
                    Text("Permissões recomendadas", fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    if (!temContatos) {
                        Text(
                            "Contatos: permite liberar quem está na sua agenda e usar a regra \"Fora da agenda\".",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                    if (!temNotif) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Notificações: avisa quando uma chamada for bloqueada.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = {
                        val lista = mutableListOf<String>()
                        if (!temContatos) lista.add(Manifest.permission.READ_CONTACTS)
                        if (!temNotif && Build.VERSION.SDK_INT >= 33) lista.add(Manifest.permission.POST_NOTIFICATIONS)
                        if (lista.isNotEmpty()) permLauncher.launch(lista.toTypedArray())
                    }) { Text("Permitir") }
                }
            }
        }

        item {
            Row(Modifier.fillMaxWidth().height(196.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CartaoBento(Modifier.weight(1.35f).fillMaxHeight(), null) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Bloqueios (7d)",
                            Modifier.weight(1f),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.onSurfaceVariant
                        )
                        Text(
                            semana.sumOf { it.second }.toString(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = cs.primary
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    val maior = (semana.maxOfOrNull { it.second } ?: 0).coerceAtLeast(1)
                    val fmt = SimpleDateFormat("EEE", Locale("pt", "BR"))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        semana.forEach { (ini, n, hojeDia) ->
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    Modifier
                                        .width(12.dp)
                                        .height((6f + 78f * n / maior).dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (hojeDia) cs.primary else cs.primary.copy(alpha = 0.28f))
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    fmt.format(ini).take(3).replaceFirstChar { it.uppercase() },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (hojeDia) FontWeight.Bold else FontWeight.Normal,
                                    color = if (hojeDia) cs.onSurface else cs.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CartaoBento(Modifier.fillMaxWidth().weight(1f), abrirHistorico) {
                        Text(
                            "Eficiência",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.onSurfaceVariant
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            if (eficiencia == null) "—" else "$eficiencia%",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = cs.primary
                        )
                        Text(
                            "$suspeitasHoje ${if (suspeitasHoje == 1) "suspeita" else "suspeitas"} hoje",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = Ambar
                        )
                    }
                    CartaoBento(Modifier.fillMaxWidth().weight(1f), abrirAjustes) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Psychology, contentDescription = null, tint = Ambar, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "Motor IA",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        Text(
                            if (iaLigada) "Online" else "Desligado",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            if (iaLigada) "Heurística ativa" else "Ligue em Ajustes",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Atividade recente",
                        Modifier.weight(1f),
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.titleMedium
                    )
                    TextButton(onClick = abrirHistorico) { Text("Ver tudo") }
                }
                if (log.isEmpty()) {
                    Text(
                        "Nenhuma chamada filtrada ainda. As ligações recebidas aparecem aqui.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    log.take(4).forEach { LogItem(it) }
                }
            }
        }
    }
}

@Composable
private fun CartaoBento(modifier: Modifier, aoClicar: (() -> Unit)?, conteudo: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    val cs = MaterialTheme.colorScheme
    val forma = RoundedCornerShape(22.dp)
    var m = modifier.clip(forma).background(cs.surfaceContainer).border(1.dp, cs.outlineVariant, forma)
    if (aoClicar != null) m = m.clickable(onClick = aoClicar)
    Column(m.padding(14.dp), content = conteudo)
}

@Composable
private fun Hero(papel: Boolean, ligado: Boolean, bloqueadasHoje: Int, aoToque: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val ativo = papel && ligado
    val cor = when {
        ativo -> cs.primary
        papel -> cs.error
        else -> cs.outline
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        val anim = rememberInfiniteTransition(label = "radar")
        val onda1 by anim.animateFloat(
            0.45f, 1f,
            infiniteRepeatable(tween(2800, easing = FastOutSlowInEasing), RepeatMode.Restart),
            label = "onda1"
        )
        val onda2 by anim.animateFloat(
            0.45f, 1f,
            infiniteRepeatable(tween(2800, delayMillis = 1400, easing = FastOutSlowInEasing), RepeatMode.Restart),
            label = "onda2"
        )
        val giro by anim.animateFloat(
            0f, 360f,
            infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
            label = "giro"
        )
        Box(Modifier.size(210.dp).clickable(onClick = aoToque), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val raio = size.minDimension / 2f
                drawCircle(cor.copy(alpha = 0.10f), raio * 0.92f, c, style = Stroke(1.dp.toPx()))
                drawCircle(cor.copy(alpha = 0.14f), raio * 0.68f, c, style = Stroke(1.dp.toPx()))
                if (ativo) {
                    drawCircle(cor.copy(alpha = (1f - onda1) * 0.45f), raio * onda1, c, style = Stroke(2.dp.toPx()))
                    drawCircle(cor.copy(alpha = (1f - onda2) * 0.45f), raio * onda2, c, style = Stroke(2.dp.toPx()))
                    // O gradiente angular é fixo no canvas; por isso o conjunto é girado junto
                    // (antes só o arco girava e a cor aparecia em apenas 1/4 da volta).
                    rotate(giro, pivot = c) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                0.00f to Color.Transparent,
                                0.25f to cor.copy(alpha = 0.28f),
                                0.2501f to Color.Transparent,
                                1.00f to Color.Transparent,
                                center = c
                            ),
                            startAngle = 0f,
                            sweepAngle = 90f,
                            useCenter = true,
                            topLeft = Offset(c.x - raio * 0.9f, c.y - raio * 0.9f),
                            size = Size(raio * 1.8f, raio * 1.8f)
                        )
                    }
                }
            }
            Box(
                Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(Brush.radialGradient(listOf(cor.copy(alpha = 0.25f), cs.surfaceContainerLow)))
                    .border(2.dp, cor.copy(alpha = 0.75f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        if (ativo) Icons.Filled.VerifiedUser else Icons.Filled.GppBad,
                        contentDescription = "Alternar proteção",
                        tint = cor,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        if (ativo) "ATIVO" else if (papel) "PAUSADO" else "ATIVAR",
                        color = cor,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            when {
                !papel -> "Filtro de chamadas não ativado"
                ligado -> if (bloqueadasHoje == 1) "1 ameaça neutralizada hoje" else "$bloqueadasHoje ameaças neutralizadas hoje"
                else -> "Nenhuma chamada está sendo filtrada"
            },
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.bodyLarge
        )
        Text(
            if (papel) "Toque no núcleo para alternar proteção" else "Toque no núcleo para ativar o filtro",
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant
        )
    }
}

@Composable
private fun AtalhoFiltro(
    icone: androidx.compose.ui.graphics.vector.ImageVector,
    rotulo: String,
    cor: Color,
    aoClicar: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(cs.surfaceContainer)
            .border(1.dp, cs.outlineVariant, RoundedCornerShape(16.dp))
            .clickable(onClick = aoClicar)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icone, contentDescription = null, tint = cor, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(rotulo, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    }
}
