package org.openinterlinear.bible

import android.app.Application
import android.content.Context
import org.openinterlinear.bible.data.BibleDatabase
import org.openinterlinear.bible.data.BibleRepository
import org.openinterlinear.bible.data.SettingsStore
import org.openinterlinear.bible.data.UserStore
import org.openinterlinear.bible.notify.Reminders
import org.openinterlinear.bible.speech.Pronouncer

class BibleApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        // An app update clears the alarm; set the next reading reminder again.
        val plan = Reminders.savedPlan(this)
        if (plan.reminder && plan.planId != null) Reminders.schedule(this, plan.reminderAt)
    }
}

/** Manual dependency container; the app is small enough not to need a DI framework. */
class AppContainer(context: Context) {
    val repository = BibleRepository(BibleDatabase(context))
    val settings = SettingsStore(context)
    /** Bookmarks, highlights, notes and reading-plan progress. */
    val user = UserStore(context)
    val pronouncer = Pronouncer(context)
}
