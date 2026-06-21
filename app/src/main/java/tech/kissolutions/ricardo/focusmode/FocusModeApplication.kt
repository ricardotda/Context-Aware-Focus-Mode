package tech.kissolutions.ricardo.focusmode

import android.app.Application
import tech.kissolutions.ricardo.focusmode.di.AppContainer

class FocusModeApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
