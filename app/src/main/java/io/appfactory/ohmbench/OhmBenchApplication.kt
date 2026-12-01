package io.appfactory.ohmbench

import android.app.Application

class OhmBenchApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
