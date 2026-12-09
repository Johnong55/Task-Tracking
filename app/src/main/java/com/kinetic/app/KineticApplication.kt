package com.kinetic.app

import android.app.Application
import com.kinetic.app.di.KineticAppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class KineticApplication : Application() {

    lateinit var container: KineticAppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = KineticAppContainer(this)
        appScope.launch {
            container.repository.seedInitialDataIfEmpty()
        }
    }
}
