package com.example.yearlydot.widget

import android.content.Context
import androidx.glance.appwidget.updateAll

fun interface WidgetUpdater {
    suspend fun updateAll()
}

class GlanceWidgetUpdater(private val context: Context) : WidgetUpdater {
    override suspend fun updateAll() = YearGridWidget().updateAll(context)
}
