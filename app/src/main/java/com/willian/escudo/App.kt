package com.willian.escudo

import android.app.Application
import com.willian.escudo.data.Store

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Store.init(this)
        com.willian.escudo.data.Updater.init(this)
        val app = this
        Thread {
            try {
                com.willian.escudo.data.AutoBackup.agendar(app)
                com.willian.escudo.data.AutoBackup.executar(app)
            } catch (e: Exception) { }
        }.start()
    }
}
