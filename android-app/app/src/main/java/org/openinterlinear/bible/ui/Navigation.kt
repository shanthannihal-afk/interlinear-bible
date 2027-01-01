package org.openinterlinear.bible.ui

import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import org.openinterlinear.bible.AppContainer
import org.openinterlinear.bible.R
import org.openinterlinear.bible.data.Ref
import org.openinterlinear.bible.data.Shown
import org.openinterlinear.bible.ui.about.AboutScreen
import org.openinterlinear.bible.ui.about.ReportScreen
import org.openinterlinear.bible.ui.about.PrivacyScreen
import org.openinterlinear.bible.ui.about.TermsScreen
import org.openinterlinear.bible.ui.bibles.BiblesScreen
import org.openinterlinear.bible.ui.books.BooksScreen
import org.openinterlinear.bible.ui.calendar.CalendarScreen
import org.openinterlinear.bible.ui.family.FamilyScreen
import org.openinterlinear.bible.ui.family.FamilyTreeScreen
import org.openinterlinear.bible.ui.family.LineScreen
import org.openinterlinear.bible.ui.family.PersonScreen
import org.openinterlinear.bible.ui.intro.BookIntroScreen
import org.openinterlinear.bible.ui.guide.GuideArticleScreen
import org.openinterlinear.bible.ui.guide.GuideScreen
import org.openinterlinear.bible.ui.guide.TimelineScreen
import org.openinterlinear.bible.ui.map.AtlasScreen
import org.openinterlinear.bible.ui.map.LandmarksScreen
import org.openinterlinear.bible.ui.map.MapsScreen
import org.openinterlinear.bible.ui.map.PlaceScreen
import org.openinterlinear.bible.ui.map.RecordScreen
import org.openinterlinear.bible.ui.map.RecordsScreen
import org.openinterlinear.bible.ui.law.CommandmentScreen
import org.openinterlinear.bible.ui.law.LawScreen
import org.openinterlinear.bible.ui.law.LawsScreen
import org.openinterlinear.bible.ui.objects.CompareScreen
import org.openinterlinear.bible.ui.objects.EvidenceListScreen
import org.openinterlinear.bible.ui.objects.EvidenceScreen
import org.openinterlinear.bible.ui.objects.FindScreen
import org.openinterlinear.bible.ui.objects.FindsScreen
import org.openinterlinear.bible.ui.objects.ObjectScreen
import org.openinterlinear.bible.ui.objects.ObjectsScreen
import org.openinterlinear.bible.ui.plans.PlansScreen
import org.openinterlinear.bible.ui.reader.ReaderScreen
import org.openinterlinear.bible.ui.saved.SavedScreen
import org.openinterlinear.bible.ui.search.SearchScreen
import org.openinterlinear.bible.ui.settings.SettingsScreen
import org.openinterlinear.bible.ui.theme.CodexNavBar
import org.openinterlinear.bible.ui.theme.CodexRail
import org.openinterlinear.bible.ui.theme.LocalPageRoom
import org.openinterlinear.bible.ui.theme.NavItem
import org.openinterlinear.bible.ui.theme.WIDE
import org.openinterlinear.bible.ui.theme.edges
import org.openinterlinear.bible.ui.theme.railWidth
import org.openinterlinear.bible.ui.theme.windowWidth
import org.openinterlinear.bible.ui.today.TodayScreen

/*
 * Information architecture (docs/ux-study.md):
 *
 *   Today ─┬─ Hebrew date ─────► Calendar ───► Reader
 *          ├─ Continue reading ──────────────► Reader
 *          ├─ Today's reading ─► Plans ──────► Reader
 *          ├─ Explore ─┬─ Timeline ─► Book introduction, Maps
 *          │           ├─ Maps, then and now ─► Reader (also from the timeline and a book's own map)
 *          │           ├─ Life in Bible times ─► Articles ─► Reader
 *          │           ├─ Adam and Eve's family ─► Tree, Family lines ─► Person ─► Reader
 *          │           └─ Objects in 3D ─► Object ─► Reader
 *          └─ Latest saved ────► Saved ──────► Reader
 *   Bible ──── Book ─► Chapters sheet ─┬─────► Reader
 *                                      └─────► Book introduction ─► Reader
 *   Search ─── Results ──────────────────────► Reader
 *   Saved ──── Bookmarks, highlights, notes ─► Reader
 *   Settings ─ About & credits
 *
 * The reader links onward: word ► meanings ► Search (all occurrences), and a name ► Person; verse ► actions
 * (save, copy, share) and cross-references ► Reader; title ► chapters sheet ► intro.
 */

/** A tab, in the bottom bar or, in a wide window, at the side. Search and settings opened from inside a screen keep a back arrow and no bar. */
private enum class Tab(val route: String, @StringRes val label: Int, val icon: ImageVector? = null, @DrawableRes val drawable: Int = 0) {
    TODAY("today", R.string.tab_today, Icons.Default.Home),
    BIBLE("books", R.string.tab_bible, drawable = R.drawable.ic_book),
    SEARCH("search", R.string.action_search, Icons.Default.Search),
    SAVED("saved", R.string.saved_title, drawable = R.drawable.ic_bookmarks),
    SETTINGS("settings", R.string.action_settings, Icons.Default.Settings),
}

/** Screens a launcher shortcut or the reminder notification can ask for. */
object OpenRequest {
    const val PLANS = "plans"
    const val SEARCH = "search"
    const val SAVED = "saved"
    const val CONTINUE = "continue"
}

/** Switches to a tab, keeping each tab's own back stack. */
private fun NavHostController.openTab(route: String) = navigate(route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

/**
 * [openRequest] names a screen to show (see [OpenRequest]), from the reading reminder or a
 * launcher shortcut; [onOpened] clears it once shown.
 */
@Composable
fun AppNavHost(container: AppContainer, openRequest: String? = null, onOpened: () -> Unit = {}) {
    val nav = rememberNavController()
    val openChapter = { book: Int, chapter: Int -> nav.navigate("reader/$book/$chapter") }
    val openVerse = { verseId: Int ->
        nav.navigate("reader/${Ref.book(verseId)}/${Ref.chapter(verseId)}?verse=${Ref.verse(verseId)}&visit=true")
    }
    val openContinue = {
        val pos = container.settings.lastPosition.value
        val verse = container.settings.lastVerse.value
        // From the first verse, show the chapter's heading too.
        nav.navigate("reader/${pos?.book ?: 1}/${pos?.chapter ?: 1}?verse=${if (pos != null && verse > 1) verse else 0}")
    }
    val openAtlas = { era: String?, place: String? ->
        nav.navigate("atlas" + listOfNotNull(era?.let { "era=$it" }, place?.let { "place=$it" }).joinToString("&", "?").removeSuffix("?"))
    }
    val openMaps = { nav.navigate("maps") }
    LaunchedEffect(openRequest) {
        when (openRequest) {
            OpenRequest.PLANS -> nav.navigate("plans") { launchSingleTop = true }
            OpenRequest.SEARCH -> nav.openTab(Tab.SEARCH.route)
            OpenRequest.SAVED -> nav.openTab(Tab.SAVED.route)
            OpenRequest.CONTINUE -> openContinue()
        }
        if (openRequest != null) onOpened()
    }
    val entry by nav.currentBackStackEntryAsState()
    // The app opens on the first tab, so its tabs are there from the first moment.
    val route = (entry?.destination?.route ?: Tab.TODAY.route).substringBefore('?')
    val current = Tab.entries.firstOrNull { it.route == route }?.takeUnless { entry?.arguments?.getBoolean("back") == true }

    val tabs = Tab.entries.map { tab ->
        NavItem(
            label = stringResource(tab.label),
            icon = if (tab.icon != null) rememberVectorPainter(tab.icon) else painterResource(tab.drawable),
            selected = tab == current,
            onClick = { nav.openTab(tab.route) },
        )
    }
    val width = windowWidth()
    val rail = current != null && width >= WIDE
    val bar = current != null && !rail

    Scaffold(
        // Each screen draws its own top bar and insets; this one only adds the tabs.
        contentWindowInsets = WindowInsets(0),
        bottomBar = { if (bar) CodexNavBar(tabs) },
    ) { inner -> Row(Modifier.padding(inner)) {
        if (rail) CodexRail(tabs)
        CompositionLocalProvider(LocalPageRoom provides if (rail) width - railWidth(tabs.map { it.label }) else width) { NavHost(
            nav,
            startDestination = Tab.TODAY.route,
            // The tabs already cover the edge that they stand at; screens shouldn't pad for it again.
            modifier = Modifier.weight(1f).then(
                when {
                    bar -> Modifier.consumeWindowInsets(edges().only(WindowInsetsSides.Bottom))
                    rail -> Modifier.consumeWindowInsets(edges().only(WindowInsetsSides.Start))
                    else -> Modifier
                },
            ),
        ) {
            composable(Tab.TODAY.route) {
                TodayScreen(
                    container = container,
                    onOpenChapter = openChapter,
                    onOpenVerse = openVerse,
                    onPlans = { nav.navigate("plans") },
                    onCalendar = { nav.navigate("calendar") },
                    onLaw = { nav.navigate("law") },
                    onTimeline = { nav.navigate("timeline") },
                    onMaps = openMaps,
                    onGuide = { nav.navigate("guide") },
                    onFamily = { nav.navigate("family") },
                    onObjects = { nav.navigate("objects") },
                    onFinds = { nav.navigate("finds") },
                    onEvidence = { nav.navigate("evidence") },
                    onSaved = { nav.openTab(Tab.SAVED.route) },
                    onContinue = openContinue,
                )
            }
            composable(Tab.BIBLE.route) {
                BooksScreen(
                    container = container,
                    onOpen = openChapter,
                    onIntro = { book -> nav.navigate("intro/$book") },
                )
            }
            composable(Tab.SAVED.route) { SavedScreen(container, onOpenVerse = openVerse) }
            composable("plans") {
                PlansScreen(
                    container,
                    onBack = { if (!nav.navigateUp()) nav.openTab(Tab.TODAY.route) },
                    onOpenChapter = openChapter,
                )
            }
            composable("law") {
                LawScreen(
                    container, onBack = { nav.navigateUp() }, onOpenVerse = openVerse, onCommandment = { n -> nav.navigate("law/$n") },
                    onLaws = { topic, show -> nav.navigate("law/$topic" + show?.let { "?show=$it" }.orEmpty()) }, onTablets = { nav.navigate("object/tablets") },
                )
            }
            // One of the Ten Commandments by its number, or the laws of a topic by its key.
            composable("law/{key}?show={show}", arguments = listOf(navArgument("show") { type = NavType.StringType; nullable = true; defaultValue = null })) { e ->
                val key = requireNotNull(e.arguments?.getString("key"))
                val number = key.toIntOrNull()
                // The next commandment takes the place of this one, so that going back leaves them all.
                if (number != null) CommandmentScreen(container, number, onBack = { nav.navigateUp() }, onOpenVerse = openVerse, onCommandment = { n -> nav.navigate("law/$n") { popUpTo("law/{key}?show={show}") { inclusive = true } } })
                else LawsScreen(container, key, e.arguments?.getString("show"), onBack = { nav.navigateUp() }, onOpenVerse = openVerse, onCalendar = { nav.navigate("calendar") })
            }
            composable("calendar") { CalendarScreen(container, onBack = { nav.navigateUp() }, onOpenVerse = openVerse) }
            composable("intro/{book}", arguments = listOf(navArgument("book") { type = NavType.IntType })) { e ->
                BookIntroScreen(
                    container = container,
                    bookId = requireNotNull(e.arguments).getInt("book"),
                    onBack = { nav.navigateUp() },
                    onOpenVerse = openVerse,
                    onOpenChapter = openChapter,
                    onGuide = { key -> nav.navigate(if (key == null) "guide" else "guide/$key") },
                    onTimeline = { nav.navigate("timeline") },
                    onAtlas = openAtlas,
                )
            }
            composable("maps") {
                MapsScreen(
                    container,
                    onBack = { nav.navigateUp() },
                    onMap = { era, route -> nav.navigate("atlas?era=$era" + route?.let { "&route=$it" }.orEmpty()) },
                    onLandmarks = { nav.navigate("landmarks") },
                    onRecords = { topic -> nav.navigate("records/$topic") },
                )
            }
            composable(
                "atlas?era={era}&place={place}&route={route}&topic={topic}&record={record}",
                arguments = listOf("era", "place", "route", "topic", "record").map { navArgument(it) { type = NavType.StringType; nullable = true; defaultValue = null } },
            ) { e ->
                AtlasScreen(
                    container,
                    era = e.arguments?.getString("era"),
                    place = e.arguments?.getString("place"),
                    route = e.arguments?.getString("route"),
                    topic = e.arguments?.getString("topic"),
                    record = e.arguments?.getString("record"),
                    onBack = { nav.navigateUp() },
                    onOpenVerse = openVerse,
                    onPlace = { key -> nav.navigate("place/$key") },
                    onRecord = { key -> nav.navigate("record/$key") },
                )
            }
            composable("records/{topic}") { e ->
                val topic = requireNotNull(e.arguments?.getString("topic"))
                RecordsScreen(container, topic, onBack = { nav.navigateUp() }, onRecord = { key -> nav.navigate("record/$key") }, onMap = { nav.navigate("atlas?topic=$topic") })
            }
            composable("record/{key}") { e ->
                RecordScreen(
                    container, requireNotNull(e.arguments?.getString("key")), onBack = { nav.navigateUp() }, onOpenVerse = openVerse,
                    onPlace = { key -> nav.navigate("place/$key") }, onMap = { topic, record -> nav.navigate("atlas?topic=$topic&record=$record") },
                )
            }
            composable("landmarks") { LandmarksScreen(container, onBack = { nav.navigateUp() }, onPlace = { key -> nav.navigate("place/$key") }) }
            composable("place/{key}") { e ->
                PlaceScreen(container, requireNotNull(e.arguments?.getString("key")), onBack = { nav.navigateUp() }, onOpenVerse = openVerse, onMap = { era, place -> nav.navigate("atlas?era=$era&place=$place") }, onRecord = { key -> nav.navigate("record/$key") })
            }
            composable("objects") { ObjectsScreen(container, onBack = { nav.navigateUp() }, onObject = { key -> nav.navigate("object/$key") }) }
            composable("object/{key}") { e ->
                ObjectScreen(container, requireNotNull(e.arguments?.getString("key")), onBack = { nav.navigateUp() }, onOpenVerse = openVerse, onFind = { key -> nav.navigate("find/$key") }, onCompare = { nav.navigate("compare/${e.arguments?.getString("key")}") },
                    // One takes the place of the other, so that going back leaves both.
                    onOther = { key -> nav.navigate("object/$key") { popUpTo("object/{key}") { inclusive = true } } })
            }
            composable("compare/{key}") { e -> CompareScreen(container, requireNotNull(e.arguments?.getString("key")), onBack = { nav.navigateUp() }, onOpenVerse = openVerse) }
            composable("finds") { FindsScreen(container, onBack = { nav.navigateUp() }, onFind = { key -> nav.navigate("find/$key") }) }
            composable("find/{key}") { e ->
                FindScreen(container, requireNotNull(e.arguments?.getString("key")), onBack = { nav.navigateUp() }, onOpenVerse = openVerse, onObject = { key -> nav.navigate("object/$key") }, onEvidence = { key -> nav.navigate("evidence/$key") })
            }
            composable("evidence") { EvidenceListScreen(container, onBack = { nav.navigateUp() }, onEvidence = { key -> nav.navigate("evidence/$key") }) }
            composable("evidence/{key}") { e ->
                EvidenceScreen(
                    container, requireNotNull(e.arguments?.getString("key")), onBack = { nav.navigateUp() }, onOpenVerse = openVerse,
                    onFind = { key -> nav.navigate("find/$key") }, onObject = { key -> nav.navigate("object/$key") },
                )
            }
            composable("guide") {
                GuideScreen(
                    container,
                    onBack = { nav.navigateUp() },
                    onArticle = { key -> nav.navigate("guide/$key") },
                    onTimeline = { nav.navigate("timeline") },
                    onCalendar = { nav.navigate("calendar") },
                    onFamily = { nav.navigate("family") },
                    onAtlas = openMaps,
                )
            }
            composable("family") {
                FamilyScreen(
                    container,
                    onBack = { nav.navigateUp() },
                    onTree = { nav.navigate("family/tree") },
                    onPerson = { id -> nav.navigate("person/$id") },
                    onLine = { key -> nav.navigate("family/line/$key") },
                    onArticle = { key -> nav.navigate("guide/$key") },
                )
            }
            composable(
                "family/tree?focus={focus}",
                arguments = listOf(navArgument("focus") { type = NavType.IntType; defaultValue = 0 }),
            ) { e ->
                FamilyTreeScreen(
                    container,
                    focus = e.arguments?.getInt("focus")?.takeIf { it > 0 },
                    onBack = { nav.navigateUp() },
                    onPerson = { id -> nav.navigate("person/$id") },
                )
            }
            composable("person/{id}", arguments = listOf(navArgument("id") { type = NavType.IntType })) { e ->
                PersonScreen(
                    container,
                    id = requireNotNull(e.arguments).getInt("id"),
                    onBack = { nav.navigateUp() },
                    onPerson = { id -> nav.navigate("person/$id") },
                    onTree = { id -> nav.navigate("family/tree?focus=$id") },
                    onLine = { key -> nav.navigate("family/line/$key") },
                    onOpenVerse = openVerse,
                )
            }
            composable("family/line/{key}") { e ->
                LineScreen(
                    container,
                    key = requireNotNull(e.arguments?.getString("key")),
                    onBack = { nav.navigateUp() },
                    onPerson = { id -> nav.navigate("person/$id") },
                    onTree = { id -> nav.navigate("family/tree?focus=$id") },
                    onOpenVerse = openVerse,
                )
            }
            composable("guide/{key}") { e ->
                GuideArticleScreen(
                    container,
                    key = requireNotNull(e.arguments?.getString("key")),
                    onBack = { nav.navigateUp() },
                    onOpenVerse = openVerse,
                    // The next article replaces this one, so Back returns to the guide.
                    onArticle = { key -> nav.navigate("guide/$key") { popUpTo("guide/{key}") { inclusive = true } } },
                    onObject = { key -> nav.navigate("object/$key") },
                )
            }
            composable("timeline") {
                TimelineScreen(
                    container,
                    onBack = { nav.navigateUp() },
                    onIntro = { book -> nav.navigate("intro/$book") },
                    onAtlas = { era -> openAtlas(era, null) },
                )
            }
            composable(
                "reader/{book}/{chapter}?verse={verse}&visit={visit}",
                arguments = listOf(
                    navArgument("book") { type = NavType.IntType },
                    navArgument("chapter") { type = NavType.IntType },
                    navArgument("verse") { type = NavType.IntType; defaultValue = 0 },
                    // Opened from a link to a verse (a cross-reference, the calendar, a search).
                    navArgument("visit") { type = NavType.BoolType; defaultValue = false },
                ),
            ) { e ->
                val args = requireNotNull(e.arguments)
                ReaderScreen(
                    container = container,
                    book = args.getInt("book"),
                    chapter = args.getInt("chapter"),
                    verse = args.getInt("verse"),
                    visit = args.getBoolean("visit"),
                    onBack = { if (!nav.navigateUp()) nav.openTab(Tab.TODAY.route) },
                    onSearch = { q -> nav.navigate("search?q=${Uri.encode(q)}&back=true") },
                    onSettings = { nav.navigate("settings?back=true") },
                    onBibles = { nav.navigate("bibles") },
                    onIntro = { book -> nav.navigate("intro/$book") },
                    onOpenVerse = openVerse,
                    onPerson = { id -> nav.navigate("person/$id") },
                    onShown = { s ->
                        val screen = when (s.kind) {
                            Shown.Kind.Law -> "law"
                            Shown.Kind.Object -> "object"
                            Shown.Kind.Find -> "find"
                            Shown.Kind.Evidence -> "evidence"
                            Shown.Kind.Record -> "record"
                        }
                        nav.navigate("$screen/${s.key}")
                    },
                )
            }
            composable(
                "search?q={q}&back={back}",
                arguments = listOf(
                    navArgument("q") { type = NavType.StringType; defaultValue = "" },
                    navArgument("back") { type = NavType.BoolType; defaultValue = false },
                ),
            ) { e ->
                SearchScreen(
                    container = container,
                    initialQuery = e.arguments?.getString("q").orEmpty(),
                    onBack = if (e.arguments?.getBoolean("back") == true) ({ nav.navigateUp() }) else null,
                    onOpen = openVerse,
                    onOpenChapter = openChapter,
                    onPage = { nav.navigate(it) },
                )
            }
            composable(
                "settings?back={back}",
                arguments = listOf(navArgument("back") { type = NavType.BoolType; defaultValue = false }),
            ) { e ->
                SettingsScreen(
                    container,
                    onBack = if (e.arguments?.getBoolean("back") == true) ({ nav.navigateUp() }) else null,
                    onAbout = { nav.navigate("about") },
                    onTerms = { nav.navigate("terms") },
                    onPrivacy = { nav.navigate("privacy") },
                    onReport = { nav.navigate("report") },
                    onBibles = { nav.navigate("bibles") },
                )
            }
            composable("about") { AboutScreen(container, onBack = { nav.navigateUp() }, onTerms = { nav.navigate("terms") }, onReport = { nav.navigate("report") }) }
            composable("privacy") { PrivacyScreen(onBack = { nav.navigateUp() }) }
            composable("terms") { TermsScreen(onBack = { nav.navigateUp() }, onReport = { nav.navigate("report") }) }
            composable("report") {
                val settings by container.settings.state.collectAsStateWithLifecycle()
                ReportScreen(settings, onBack = { nav.navigateUp() })
            }
            composable("bibles") { BiblesScreen(container, onBack = { nav.navigateUp() }) }
        } }
    } }
}
