package org.openinterlinear.bible

import android.app.Application
import android.content.Context
import org.openinterlinear.bible.data.BibleDatabase
import org.openinterlinear.bible.data.BibleRepository
import org.openinterlinear.bible.data.SettingsStore
import org.openinterlinear.bible.speech.Pronouncer

class BibleApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

/** Manual dependency container; the app is small enough not to need a DI framework. */
class AppContainer(context: Context) {
    val repository = BibleRepository(BibleDatabase(context))
    val settings = SettingsStore(context)
    val pronouncer = Pronouncer(context)
}
