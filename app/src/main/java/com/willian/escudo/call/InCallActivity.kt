package com.willian.escudo.call

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.willian.escudo.data.Store
import com.willian.escudo.ui.EscudoTheme
import com.willian.escudo.ui.InCallScreen

/** Tela de chamada: aparece sobre o bloqueio de tela e fecha quando não há mais chamadas. */
class InCallActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            val st by Store.settings.collectAsState()
            EscudoTheme(st) {
                InCallScreen(aoFechar = { finish() })
            }
        }
    }

    override fun onStart() {
        super.onStart()
        CallManager.telaAberta = true
        CallManager.aguardandoAbrir = false
    }

    override fun onStop() {
        CallManager.telaAberta = false
        super.onStop()
    }

    override fun onDestroy() {
        if (isFinishing) CallManager.pendente.value = null
        super.onDestroy()
    }
}
