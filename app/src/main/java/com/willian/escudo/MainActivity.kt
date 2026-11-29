package com.willian.escudo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.willian.escudo.data.Store
import com.willian.escudo.ui.EscudoTheme
import com.willian.escudo.ui.HistoryScreen
import com.willian.escudo.ui.HomeScreen
import com.willian.escudo.ui.RulesScreen
import com.willian.escudo.ui.SettingsScreen

class MainActivity : ComponentActivity() {

    private val tick = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val st by Store.settings.collectAsState()
            EscudoTheme(st) {
                AppRoot(tick.intValue)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        tick.intValue = tick.intValue + 1
    }
}

@Composable
private fun AppRoot(tick: Int) {
    var tab by rememberSaveable { mutableStateOf(0) }
    val itens = listOf(
        Triple("Início", Icons.Filled.Home, 0),
        Triple("Regras", Icons.Filled.Tune, 1),
        Triple("Histórico", Icons.Filled.History, 2),
        Triple("Ajustes", Icons.Filled.Settings, 3)
    )
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar {
                itens.forEach { (nome, icone, i) ->
                    NavigationBarItem(
                        selected = tab == i,
                        onClick = { tab = i },
                        icon = { Icon(icone, contentDescription = nome) },
                        label = { Text(nome) }
                    )
                }
            }
        }
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (tab) {
                0 -> HomeScreen(tick) { tab = 2 }
                1 -> RulesScreen()
                2 -> HistoryScreen()
                else -> SettingsScreen()
            }
        }
    }
}
