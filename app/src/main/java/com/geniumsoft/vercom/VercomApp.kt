package com.geniumsoft.vercom

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class VercomApp : Application() {
    override fun onCreate() {
        super.onCreate()
    }
}
