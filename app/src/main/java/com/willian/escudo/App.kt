package com.willian.escudo

import android.app.Application
import com.willian.escudo.data.Store

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Store.init(this)
    }
}
