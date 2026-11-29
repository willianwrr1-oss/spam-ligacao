package com.willian.escudo.ui

import androidx.activity.compose.BackHandler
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
fun FiltroScreen(tick: Int) {
    var sub by rememberSaveable { mutableStateOf(0) }
    BackHandler(enabled = sub != 0) { sub = 0 }
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Chip("Início", sub == 0, { sub = 0 })
            Chip("Regras", sub == 1, { sub = 1 })
            Chip("Histórico", sub == 2, { sub = 2 })
        }
        Box(Modifier.weight(1f)) {
            when (sub) {
                0 -> HomeScreen(tick) { sub = 2 }
                1 -> RulesScreen()
                else -> HistoryScreen()
            }
        }
    }
}
