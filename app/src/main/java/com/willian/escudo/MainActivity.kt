package com.willian.escudo

import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.willian.escudo.data.Store
import com.willian.escudo.ui.BarraFlutuante
import com.willian.escudo.ui.ContactsScreen
import com.willian.escudo.ui.DialpadScreen
import com.willian.escudo.ui.EscudoTheme
import com.willian.escudo.ui.FiltroScreen
import com.willian.escudo.ui.ItemNav
import com.willian.escudo.ui.RecentsScreen
import com.willian.escudo.ui.SettingsScreen

/** Aba atual e histórico de abas visitadas, para o botão voltar do Android. */
class Nav {
    val tab = mutableIntStateOf(0)
    val pilha = mutableStateListOf<Int>()

    fun ir(t: Int) {
        if (t == tab.intValue) return
        pilha.remove(t)
        pilha.add(tab.intValue)
        if (pilha.size > 8) pilha.removeAt(0)
        tab.intValue = t
    }

    fun voltar(): Boolean {
        if (pilha.isEmpty()) return false
        tab.intValue = pilha.removeAt(pilha.lastIndex)
        return true
    }

    fun zerar() {
        tab.intValue = 0
        pilha.clear()
    }
}

class MainActivity : ComponentActivity() {

    private val tick = mutableIntStateOf(0)

    /** Número recebido de outro app (tel:) para já aparecer no teclado. */
    private val discar = mutableStateOf<String?>(null)

    private val nav = Nav()
    private var saiuEm = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        lerIntent(intent)
        setContent {
            val st by Store.settings.collectAsState()
            EscudoTheme(st) {
                AppRoot(nav, tick.intValue, discar.value) { discar.value = null }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        lerIntent(intent)
    }

    override fun onStop() {
        super.onStop()
        saiuEm = SystemClock.elapsedRealtime()
    }

    override fun onStart() {
        super.onStart()
        // Voltando de um tempo fora do app, abre sempre no Teclado.
        if (saiuEm > 0 && SystemClock.elapsedRealtime() - saiuEm > 60_000L) nav.zerar()
        // Busca de versão nova, se a frequência escolhida em Ajustes › Update pedir.
        try {
            com.willian.escudo.data.Updater.limpar(applicationContext)
            com.willian.escudo.data.Updater.verificarSeDevido(applicationContext)
        } catch (e: Exception) {
        }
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
private fun AppRoot(nav: Nav, tick: Int, discar: String?, consumido: () -> Unit) {
    val tab = nav.tab.intValue
    var interno by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(discar) {
        if (discar != null) nav.ir(0)
    }
    BackHandler(enabled = nav.pilha.isNotEmpty()) { nav.voltar() }
    val upd by com.willian.escudo.data.Updater.estado.collectAsState()
    val itens = listOf(
        ItemNav("Recentes", Icons.Filled.AccessTime, 1),
        ItemNav("Contatos", Icons.Filled.Contacts, 2),
        ItemNav("Teclado", Icons.Filled.Dialpad, 0),
        ItemNav("Filtro", Icons.Filled.Security, 3),
        ItemNav("Ajustes", Icons.Filled.Settings, 4, com.willian.escudo.data.Updater.mostrarSelo(upd))
    )
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = { BarraFlutuante(itens, tab) { nav.ir(it) } }
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (tab) {
                0 -> DialpadScreen(tick, interno ?: discar) {
                    if (interno != null) interno = null else consumido()
                }
                1 -> RecentsScreen(tick) { n ->
                    interno = n
                    nav.ir(0)
                }
                2 -> ContactsScreen(tick) { n ->
                    interno = n
                    nav.ir(0)
                }
                3 -> FiltroScreen(tick, { nav.ir(4) }, { nav.ir(0) })
                else -> SettingsScreen(tick)
            }
        }
    }
}
