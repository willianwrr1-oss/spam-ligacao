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
fun HomeScreen(tick: Int, abrirHistorico: () -> Unit) {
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
                Estatistica("Bloqueadas hoje", bloqueadasHoje, MaterialTheme.colorScheme.error, Modifier.weight(1f))
                Estatistica("Silenciadas hoje", silenciadasHoje, com.willian.escudo.ui.Ambar, Modifier.weight(1f))
                Estatistica("Total bloqueadas", totalBloqueadas, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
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
private fun Hero(papel: Boolean, ligado: Boolean, aoMudar: (Boolean) -> Unit, aoAtivar: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val ativo = papel && ligado
    val fundo = if (ativo) cs.primaryContainer else cs.surfaceContainerHigh
    val textoCor = if (ativo) cs.onPrimaryContainer else cs.onSurface
    AppCard(color = fundo) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(if (ativo) cs.primary else cs.outline),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.Security,
                    contentDescription = null,
                    tint = if (ativo) cs.onPrimary else cs.surface,
                    modifier = Modifier.size(30.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    when {
                        !papel -> "Filtro não ativado"
                        ligado -> "Proteção ativa"
                        else -> "Filtro desligado"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = textoCor
                )
                Text(
                    when {
                        !papel -> "Defina o Chamadas PRO como app de identificação e filtro de chamadas."
                        ligado -> "As regras estão valendo para chamadas recebidas."
                        else -> "Nenhuma chamada está sendo filtrada."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = textoCor.copy(alpha = 0.8f)
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        if (!papel) {
            Button(onClick = aoAtivar, modifier = Modifier.fillMaxWidth()) {
                Text("Ativar filtro de chamadas")
            }
        } else {
            SwitchRow(title = "Filtro ligado", checked = ligado, onChange = aoMudar)
        }
    }
}

@Composable
private fun Estatistica(rotulo: String, valor: Int, cor: Color, modifier: Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(14.dp)
    ) {
        Text(
            valor.toString(),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = cor
        )
        Text(
            rotulo,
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
            "Bloqueios nos últimos 7 dias",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .height(110.dp),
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
                    val altura = (64f * n / maior).coerceAtLeast(4f)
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
