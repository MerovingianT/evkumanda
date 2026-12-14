package com.taylan.evkumanda

import android.app.Application
import com.taylan.evkumanda.quick.ExternalSurfaces
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class EvKumandaApp : Application() {

    @Inject lateinit var externalSurfaces: ExternalSurfaces

    override fun onCreate() {
        super.onCreate()
        externalSurfaces.start()
    }
}
