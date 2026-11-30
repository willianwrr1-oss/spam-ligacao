package com.willian.escudo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.willian.escudo.data.Decisao
import com.willian.escudo.engine.PhoneUtil

@Composable
fun AvisoSuspeitoScreen(
    numero: String,
    nota: Int,
    motivos: List<String>,
    temGrupo: Boolean,
    pref: String,
    aoDecidir: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)).padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(cs.surface)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("Ligação suspeita", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = cs.error)
            Text(PhoneUtil.pretty(numero, false), style = MaterialTheme.typography.headlineSmall, color = cs.onSurface)
            PhoneUtil.origem(numero)?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
            }
            Text("Nota de suspeita: $nota/100", fontWeight = FontWeight.SemiBold, color = cs.onSurface)
            motivos.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant) }
            Spacer(Modifier.height(8.dp))
            Text("Deseja bloquear?", fontWeight = FontWeight.SemiBold, color = cs.onSurface)
            Button(onClick = { aoDecidir(Decisao.NUM) }, modifier = Modifier.fillMaxWidth()) { Text("Bloquear este número") }
            if (temGrupo) {
                OutlinedButton(onClick = { aoDecidir(Decisao.PREF) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Bloquear todos que começam com $pref")
                }
            }
            OutlinedButton(onClick = { aoDecidir(Decisao.IGNORAR) }, modifier = Modifier.fillMaxWidth()) { Text("Ignorar (não é spam)") }
        }
    }
}
