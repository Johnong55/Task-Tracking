package com.kinetic.app.di

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.kinetic.app.core.audio.AmbientSoundEngine
import com.kinetic.app.core.haptics.KineticHaptics
import com.kinetic.app.core.sensors.TiltSensorMonitor
import com.kinetic.app.data.local.KineticDatabase
import com.kinetic.app.data.repository.KineticRepositoryImpl
import com.kinetic.app.domain.repository.KineticRepository
import com.kinetic.app.widget.KineticWidgetUpdater

/**
 * Clean, deterministic manual dependency container avoiding reflection/KAPT overhead.
 */
class KineticAppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: KineticDatabase = KineticDatabase.create(appContext)

    val repository: KineticRepository = KineticRepositoryImpl(
        database = database,
        onWidgetStateChanged = { KineticWidgetUpdater.refreshAll(appContext) }
    )

    val haptics: KineticHaptics = KineticHaptics(appContext)
    val soundEngine: AmbientSoundEngine = AmbientSoundEngine(appContext)
    val tiltSensorMonitor: TiltSensorMonitor = TiltSensorMonitor(appContext)
}

@Suppress("UNCHECKED_CAST")
inline fun <reified VM : ViewModel> kineticViewModelFactory(
    crossinline creator: () -> VM
): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T = creator() as T
}
