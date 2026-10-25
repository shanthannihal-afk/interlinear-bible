package org.openinterlinear.bible.ui

import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import org.openinterlinear.bible.AppContainer
import org.openinterlinear.bible.R
import org.openinterlinear.bible.data.Ref
import org.openinterlinear.bible.ui.about.AboutScreen
import org.openinterlinear.bible.ui.books.BooksScreen
import org.openinterlinear.bible.ui.calendar.CalendarScreen
import org.openinterlinear.bible.ui.intro.BookIntroScreen
import org.openinterlinear.bible.ui.plans.PlansScreen
import org.openinterlinear.bible.ui.saved.SavedScreen
import org.openinterlinear.bible.ui.reader.ReaderScreen
import org.openinterlinear.bible.ui.search.SearchScreen
import org.openinterlinear.bible.ui.settings.SettingsScreen

/** A bottom-bar tab. Search and settings opened from the reader keep a back arrow and no bar. */
private enum class Tab(val route: String, @StringRes val label: Int, val icon: ImageVector? = null, @DrawableRes val drawable: Int = 0) {
    BIBLE("books", R.string.tab_bible, drawable = R.drawable.ic_book),
    SEARCH("search", R.string.action_search, Icons.Default.Search),
    CALENDAR("calendar", R.string.tab_calendar, Icons.Default.DateRange),
    SETTINGS("settings", R.string.action_settings, Icons.Default.Settings),
}

/**
 * [openRequest] names a screen to show on top of the start screen ("plans" when the
 * reading reminder is tapped); [onOpened] clears it once shown.
 */
@Composable
fun AppNavHost(container: AppContainer, openRequest: String? = null, onOpened: () -> Unit = {}) {
    val nav = rememberNavController()
    val openVerse = { verseId: Int ->
        nav.navigate("reader/${Ref.book(verseId)}/${Ref.chapter(verseId)}?verse=${Ref.verse(verseId)}")
    }
    LaunchedEffect(openRequest) {
        if (openRequest == "plans") nav.navigate("plans") { launchSingleTop = true }
        if (openRequest != null) onOpened()
    }
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route?.substringBefore('?')
    val current = Tab.entries.firstOrNull { it.route == route }?.takeUnless { entry?.arguments?.getBoolean("back") == true }

    Scaffold(
        // Each screen draws its own top bar and insets; this one only adds the bottom bar.
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            if (current != null) {
                NavigationBar {
                    for (tab in Tab.entries) {
                        NavigationBarItem(
                            selected = tab == current,
                            onClick = {
                                nav.navigate(tab.route) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                if (tab.icon != null) Icon(tab.icon, contentDescription = null)
                                else Icon(painterResource(tab.drawable), contentDescription = null)
                            },
                            label = { Text(stringResource(tab.label)) },
                        )
                    }
                }
            }
        },
    ) { inner ->
        NavHost(
            nav,
            startDestination = Tab.BIBLE.route,
            // The bar already covers the system navigation area; screens shouldn't pad for it again.
            modifier = Modifier.padding(inner).then(if (current != null) Modifier.consumeWindowInsets(WindowInsets.navigationBars) else Modifier),
        ) {
            composable(Tab.BIBLE.route) {
                BooksScreen(
                    container = container,
                    onOpen = { book, chapter -> nav.navigate("reader/$book/$chapter") },
                    onIntro = { book -> nav.navigate("intro/$book") },
                    onAbout = { nav.navigate("about") },
                    onSaved = { nav.navigate("saved") },
                    onPlans = { nav.navigate("plans") },
                )
            }
            composable("saved") {
                SavedScreen(container, onBack = { nav.navigateUp() }, onOpenVerse = openVerse)
            }
            composable("plans") {
                PlansScreen(
                    container,
                    onBack = { if (!nav.navigateUp()) nav.navigate(Tab.BIBLE.route) },
                    onOpenChapter = { book, chapter -> nav.navigate("reader/$book/$chapter") },
                )
            }
            composable("intro/{book}", arguments = listOf(navArgument("book") { type = NavType.IntType })) { e ->
                BookIntroScreen(
                    container = container,
                    bookId = requireNotNull(e.arguments).getInt("book"),
                    onBack = { nav.navigateUp() },
                    onOpenVerse = openVerse,
                )
            }
            composable(
                "reader/{book}/{chapter}?verse={verse}",
                arguments = listOf(
                    navArgument("book") { type = NavType.IntType },
                    navArgument("chapter") { type = NavType.IntType },
                    navArgument("verse") { type = NavType.IntType; defaultValue = 0 },
                ),
            ) { e ->
                val args = requireNotNull(e.arguments)
                ReaderScreen(
                    container = container,
                    book = args.getInt("book"),
                    chapter = args.getInt("chapter"),
                    verse = args.getInt("verse"),
                    onBack = { nav.navigateUp() },
                    onSearch = { q -> nav.navigate("search?q=${Uri.encode(q)}&back=true") },
                    onSettings = { nav.navigate("settings?back=true") },
                    onIntro = { book -> nav.navigate("intro/$book") },
                    onOpenVerse = openVerse,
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
                )
            }
            composable(Tab.CALENDAR.route) { CalendarScreen(container, onOpenVerse = openVerse) }
            composable(
                "settings?back={back}",
                arguments = listOf(navArgument("back") { type = NavType.BoolType; defaultValue = false }),
            ) { e ->
                SettingsScreen(container, onBack = if (e.arguments?.getBoolean("back") == true) ({ nav.navigateUp() }) else null)
            }
            composable("about") { AboutScreen(container, onBack = { nav.navigateUp() }) }
        }
    }
}
