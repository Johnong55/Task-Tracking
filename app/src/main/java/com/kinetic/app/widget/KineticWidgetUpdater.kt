package com.kinetic.app.widget

import android.content.Context
import androidx.glance.appwidget.updateAll

object KineticWidgetUpdater {
    suspend fun refreshAll(context: Context) {
        runCatching {
            KineticGlanceWidget().updateAll(context.applicationContext)
        }
    }
}
