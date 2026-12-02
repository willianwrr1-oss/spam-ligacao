package com.willian.escudo.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Reúne as telas do filtro (etapa 1) numa única aba: Início, Regras e Histórico. */
@Composable
fun FiltroScreen(tick: Int, aoAjustes: () -> Unit = {}, aoTeclado: () -> Unit = {}) {
    var sub by rememberSaveable { mutableStateOf(0) }
    BackHandler(enabled = sub != 0) { sub = 0 }
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        val cs = MaterialTheme.colorScheme
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(cs.surfaceContainerHigh)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            listOf("Início", "Regras", "Histórico").forEachIndexed { i, r ->
                val sel = sub == i
                Box(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (sel) cs.surface else Color.Transparent)
                        .clickable { sub = i }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        r,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                        color = if (sel) cs.onSurface else cs.onSurfaceVariant
                    )
                }
            }
        }
        Box(Modifier.weight(1f)) {
            when (sub) {
                0 -> HomeScreen(tick, { sub = 2 }, { sub = 1 }, aoAjustes, aoTeclado)
                1 -> RulesScreen()
                else -> HistoryScreen()
            }
        }
    }
}
