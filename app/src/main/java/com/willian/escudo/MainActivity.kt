package com.willian.escudo

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.willian.escudo.data.Store
import com.willian.escudo.ui.ContactsScreen
import com.willian.escudo.ui.DialpadScreen
import com.willian.escudo.ui.EscudoTheme
import com.willian.escudo.ui.FiltroScreen
import com.willian.escudo.ui.RecentsScreen
import com.willian.escudo.ui.SettingsScreen

class MainActivity : ComponentActivity() {

    private val tick = mutableIntStateOf(0)

    /** Número recebido de outro app (tel:) para já aparecer no teclado. */
    private val discar = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        lerIntent(intent)
        setContent {
            val st by Store.settings.collectAsState()
            EscudoTheme(st) {
                AppRoot(tick.intValue, discar.value) { discar.value = null }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        lerIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        tick.intValue = tick.intValue + 1
    }

    private fun lerIntent(i: Intent?) {
        val d = i?.data
        if (d != null && d.scheme == "tel") {
            discar.value = d.schemeSpecificPart
        }
    }
}

@Composable
private fun AppRoot(tick: Int, discar: String?, consumido: () -> Unit) {
    var tab by rememberSaveable { mutableStateOf(0) }
    LaunchedEffect(discar) {
        if (discar != null) tab = 0
    }
    val itens = listOf(
        Triple("Teclado", Icons.Filled.Dialpad, 0),
        Triple("Recentes", Icons.Filled.AccessTime, 1),
        Triple("Contatos", Icons.Filled.Contacts, 2),
        Triple("Filtro", Icons.Filled.Security, 3),
        Triple("Ajustes", Icons.Filled.Settings, 4)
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
                0 -> DialpadScreen(tick, discar, consumido)
                1 -> RecentsScreen(tick)
                2 -> ContactsScreen(tick)
                3 -> FiltroScreen(tick)
                else -> SettingsScreen(tick)
            }
        }
    }
}
