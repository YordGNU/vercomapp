package com.geniumsoft.vercom

import android.app.Application
import com.geniumsoft.vercom.core.utils.ThemePreferences
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class VercomApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ThemePreferences.applyTheme(this)
    }
}
