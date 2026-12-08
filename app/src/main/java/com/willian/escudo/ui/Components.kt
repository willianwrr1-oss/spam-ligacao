package com.willian.escudo.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallMade
import androidx.compose.material.icons.filled.LinearScale
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.willian.escudo.data.Action
import com.willian.escudo.data.LogEntry
import com.willian.escudo.data.RuleType
import com.willian.escudo.engine.PhoneUtil
import java.util.Calendar
import java.util.Locale

fun Action.icone(): ImageVector = when (this) {
    Action.BLOCK -> Icons.Filled.Block
    Action.SILENCE -> Icons.Filled.VolumeOff
    Action.ALLOW -> Icons.Filled.Check
}

fun RuleType.icone(): ImageVector = when (this) {
    RuleType.DDD -> Icons.Filled.Place
    RuleType.PREFIX -> Icons.Filled.Dialpad
    RuleType.EXACT -> Icons.Filled.Call
    RuleType.HIDDEN -> Icons.Filled.VisibilityOff
    RuleType.UNKNOWN -> Icons.Filled.Person
    RuleType.SIMILAR -> Icons.Filled.Layers
    RuleType.REPEAT -> Icons.Filled.Repeat
    RuleType.SAME_AS_MINE -> Icons.Filled.ContentCopy
    RuleType.TIME -> Icons.Filled.Schedule
    RuleType.LINE -> Icons.Filled.Phone
    RuleType.INTERNATIONAL -> Icons.Filled.Public
    RuleType.VERIFY_FAILED -> Icons.Filled.Warning
    RuleType.CALLED_BEFORE -> Icons.Filled.CallMade
    RuleType.RANGE -> Icons.Filled.LinearScale
    RuleType.SIM -> Icons.Filled.SimCard
    RuleType.REGEX -> Icons.Filled.Code
}

@Composable
fun ScreenHeader(
    title: String,
    subtitle: String? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 16.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        actions()
    }
}

@Composable
fun SectionLabel(text: String) {
    Text(
        text.uppercase(Locale.getDefault()),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 1.2.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, top = 8.dp)
    )
}

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    color: Color = MaterialTheme.colorScheme.surfaceContainer,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(24.dp)
    var m = modifier.fillMaxWidth().clip(shape)
    if (onClick != null) m = m.clickable(onClick = onClick)
    Surface(
        modifier = m,
        shape = shape,
        color = color,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(16.dp), content = content)
    }
}

@Composable
fun Chip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    color: Color = MaterialTheme.colorScheme.primary
) {
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(50)
    Box(
        Modifier
            .clip(shape)
            .background(if (selected) color.copy(alpha = 0.16f) else cs.surfaceContainerHigh)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) color else cs.onSurfaceVariant
        )
    }
}

@Composable
fun SwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
fun Stepper(
    label: String,
    value: Int,
    min: Int,
    max: Int,
    step: Int = 1,
    format: (Int) -> String = { it.toString() },
    onChange: (Int) -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        IconButton(onClick = { onChange((value - step).coerceAtLeast(min)) }) {
            Icon(Icons.Filled.Remove, contentDescription = "Diminuir")
        }
        Text(
            format(value),
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.width(56.dp),
            maxLines = 1,
            style = MaterialTheme.typography.bodyLarge
        )
        IconButton(onClick = { onChange((value + step).coerceAtMost(max)) }) {
            Icon(Icons.Filled.Add, contentDescription = "Aumentar")
        }
    }
}

fun fmtTime(t: Long): String {
    val agora = Calendar.getInstance()
    val c = Calendar.getInstance().apply { timeInMillis = t }
    val ontem = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    val hm = String.format(Locale.US, "%02d:%02d", c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE))
    fun mesmoDia(a: Calendar, b: Calendar) =
        a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
            a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
    return when {
        mesmoDia(agora, c) -> "Hoje $hm"
        mesmoDia(ontem, c) -> "Ontem $hm"
        else -> String.format(
            Locale.US, "%02d/%02d %s",
            c.get(Calendar.DAY_OF_MONTH), c.get(Calendar.MONTH) + 1, hm
        )
    }
}

@Composable
fun LogItem(e: LogEntry, onClick: (() -> Unit)? = null) {
    val cs = MaterialTheme.colorScheme
    val c = e.outcome.cor(cs)
    val ctx = androidx.compose.ui.platform.LocalContext.current
    // Nome da agenda: aparece na hora se já estiver guardado; senão a agenda é consultada em segundo plano.
    val nome by androidx.compose.runtime.produceState<String?>(
        if (e.hidden) null else com.willian.escudo.data.NomesCache.guardado(ctx, e.number), e.number, e.hidden
    ) {
        if (!e.hidden) {
            value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val n = com.willian.escudo.data.NomesCache.consultar(ctx, e.number)
                if (n != null) com.willian.escudo.data.NomesCache.gravar(ctx)
                n
            }
        }
    }
    var m = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(14.dp))
    if (onClick != null) m = m.clickable(onClick = onClick)
    Row(
        m.padding(horizontal = 4.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(c.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(e.outcome.icone(), contentDescription = null, tint = c, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                nome ?: PhoneUtil.pretty(e.number, e.hidden),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                if (nome != null) "${PhoneUtil.pretty(e.number, false)} · ${e.reason}" else e.reason,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            fmtTime(e.time),
            style = MaterialTheme.typography.labelSmall,
            color = cs.onSurfaceVariant
        )
    }
}

val EspacoLista = Arrangement.spacedBy(12.dp)
