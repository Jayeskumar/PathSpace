package io.github.jayeskumar.pathspace.platform

import android.app.Application
import com.pico.spatial.ui.foundation.dsl.launch
import io.github.jayeskumar.pathspace.mainApp

class SpatialApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        launch(::mainApp)
    }
}
