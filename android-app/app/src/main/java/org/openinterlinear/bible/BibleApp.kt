package org.openinterlinear.bible

import android.app.Application
import android.content.Context
import org.openinterlinear.bible.data.BibleDatabase
import org.openinterlinear.bible.data.BibleDownloads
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
    private val database = BibleDatabase(context)
    val repository = BibleRepository(database)
    /** Adam and Eve's family: the tree, people, lines. */
    val family = org.openinterlinear.bible.data.FamilyRepository(database, repository)
    /** Bibles that are not in the APK: download, add from a file, share, remove. */
    val downloads = BibleDownloads(context, database)
    /** The objects of the Bible in 3D: their words, and the models kept on the phone. */
    val objects = org.openinterlinear.bible.data.ObjectStore(context, repository)
    /** The pages of the app by their names, for the search. */
    val pages = org.openinterlinear.bible.data.PageStore(repository, objects, family)
    /** The hills, land names and old roads of the maps. */
    val land = org.openinterlinear.bible.data.LandStore(context)
    val settings = SettingsStore(context)
    /** Bookmarks, highlights, notes and reading-plan progress. */
    val user = UserStore(context)
    val pronouncer = Pronouncer(context)
}
