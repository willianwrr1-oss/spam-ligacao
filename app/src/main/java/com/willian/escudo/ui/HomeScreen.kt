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
fun HomeScreen(tick: Int, abrirHistorico: () -> Unit, abrirRegras: () -> Unit = {}) {
    val ctx = LocalContext.current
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

    val hoje = inicioDoDia()
    val bloqueadasHoje = log.count { it.outcome == Action.BLOCK && it.time >= hoje }
    val silenciadasHoje = log.count { it.outcome == Action.SILENCE && it.time >= hoje }
    val totalBloqueadas = log.count { it.outcome == Action.BLOCK }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { ScreenHeader("Chamadas PRO", "Filtro de chamadas") }

        item {
            Hero(
                papel = papel,
                ligado = st.masterOn,
                bloqueadasHoje = bloqueadasHoje,
                aoMudar = { v -> Store.updateSettings { it.copy(masterOn = v) } },
                aoAtivar = {
                    try {
                        val rm = ctx.getSystemService(RoleManager::class.java)
                        papelLauncher.launch(rm.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING))
                    } catch (e: Exception) {
                    }
                }
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AtalhoFiltro(Icons.Filled.Add, "Nova regra", Ambar, abrirRegras)
                AtalhoFiltro(Icons.Filled.History, "Histórico", MaterialTheme.colorScheme.primary, abrirHistorico)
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
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!temNotif) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Notificações: avisa quando uma chamada for bloqueada.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Estatistica("Bloqueadas", bloqueadasHoje, MaterialTheme.colorScheme.error, Modifier.weight(1f))
                Estatistica("Silenciadas", silenciadasHoje, com.willian.escudo.ui.Ambar, Modifier.weight(1f))
                Estatistica("Total", totalBloqueadas, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
            }
        }

        item { GraficoSemana(log) }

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
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
private fun Hero(papel: Boolean, ligado: Boolean, bloqueadasHoje: Int, aoMudar: (Boolean) -> Unit, aoAtivar: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val ativo = papel && ligado
    val cor = if (ativo) Verde else cs.outline
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val anim = rememberInfiniteTransition(label = "radar")
        val onda1 by anim.animateFloat(
            0.5f, 1f,
            infiniteRepeatable(tween(2800, easing = FastOutSlowInEasing), RepeatMode.Restart),
            label = "onda1"
        )
        val onda2 by anim.animateFloat(
            0.5f, 1f,
            infiniteRepeatable(tween(2800, delayMillis = 1400, easing = FastOutSlowInEasing), RepeatMode.Restart),
            label = "onda2"
        )
        Box(Modifier.size(200.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val raio = size.minDimension / 2f
                drawCircle(cor.copy(alpha = 0.10f), raio * 0.92f, c, style = Stroke(1.dp.toPx()))
                drawCircle(cor.copy(alpha = 0.14f), raio * 0.70f, c, style = Stroke(1.dp.toPx()))
                if (ativo) {
                    drawCircle(cor.copy(alpha = (1f - onda1) * 0.45f), raio * onda1, c, style = Stroke(2.dp.toPx()))
                    drawCircle(cor.copy(alpha = (1f - onda2) * 0.45f), raio * onda2, c, style = Stroke(2.dp.toPx()))
                }
            }
            Box(
                Modifier
                    .size(104.dp)
                    .clip(CircleShape)
                    .background(cs.surfaceContainerLow)
                    .border(5.dp, cor.copy(alpha = 0.55f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.Security,
                    contentDescription = null,
                    tint = cor,
                    modifier = Modifier.size(48.dp)
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            when {
                !papel -> "Filtro não ativado"
                ligado -> "Protegido"
                else -> "Filtro desligado"
            },
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = if (ativo) cs.onSurface else cs.onSurfaceVariant
        )
        Text(
            when {
                !papel -> "Defina o Chamadas PRO como app de identificação e filtro de chamadas."
                ligado -> if (bloqueadasHoje > 0) "$bloqueadasHoje ameaças neutralizadas hoje" else "As regras estão valendo para chamadas recebidas."
                else -> "Nenhuma chamada está sendo filtrada."
            },
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 2.dp)
        )
        Spacer(Modifier.height(12.dp))
        if (!papel) {
            Button(onClick = aoAtivar, modifier = Modifier.fillMaxWidth()) {
                Text("Ativar filtro de chamadas")
            }
        } else {
            AppCard(Modifier.fillMaxWidth()) {
                SwitchRow(title = "Filtro ligado", checked = ligado, onChange = aoMudar)
            }
        }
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
        Text(rotulo, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun Estatistica(rotulo: String, valor: Int, cor: Color, modifier: Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(vertical = 12.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            valor.toString(),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = cor
        )
        Text(
            rotulo,
            maxLines = 1,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun GraficoSemana(log: List<LogEntry>) {
    val cs = MaterialTheme.colorScheme
    val dias = (6 downTo 0).map { i ->
        val ini = inicioDoDia(i)
        val fim = ini + 24L * 60 * 60 * 1000
        val n = log.count { it.outcome == Action.BLOCK && it.time >= ini && it.time < fim }
        Triple(ini, n, i)
    }
    val maior = (dias.maxOfOrNull { it.second } ?: 0).coerceAtLeast(1)
    val fmt = SimpleDateFormat("EEE", Locale("pt", "BR"))

    AppCard {
        Text(
            "Últimos 7 dias",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .height(84.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            dias.forEach { (ini, n, i) ->
                Column(
                    Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Text(
                        if (n > 0) n.toString() else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )
                    val altura = (36f * n / maior).coerceAtLeast(4f)
                    Box(
                        Modifier
                            .width(18.dp)
                            .height(altura.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (i == 0) cs.primary else cs.primary.copy(alpha = 0.35f))
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        fmt.format(ini).take(3),
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }
        }
    }
}
