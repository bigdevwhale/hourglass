package app.hourglass

import android.app.Application
import android.content.Context
import app.hourglass.data.Store
import app.hourglass.domain.Lang
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class App : Application() {
    lateinit var store: Store
        private set

    override fun onCreate() {
        super.onCreate()
        Lang.ru = resources.configuration.locales[0].language == "ru"
        store = Store(this, CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate))
        store.load()
    }
}

val Context.store: Store get() = (applicationContext as App).store
