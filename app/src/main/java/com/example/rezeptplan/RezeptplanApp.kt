package com.example.rezeptplan

import android.app.Application
import com.example.rezeptplan.data.AppContainer

/** Application-Klasse: hält den [AppContainer] für die gesamte Prozesslaufzeit. */
class RezeptplanApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
