package org.openinterlinear.bible.ui

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import org.openinterlinear.bible.AppContainer
import org.openinterlinear.bible.data.Ref
import org.openinterlinear.bible.ui.about.AboutScreen
import org.openinterlinear.bible.ui.books.BooksScreen
import org.openinterlinear.bible.ui.reader.ReaderScreen
import org.openinterlinear.bible.ui.search.SearchScreen
import org.openinterlinear.bible.ui.settings.SettingsScreen

@Composable
fun AppNavHost(container: AppContainer) {
    val nav = rememberNavController()
    val openVerse = { verseId: Int ->
        nav.navigate("reader/${Ref.book(verseId)}/${Ref.chapter(verseId)}?verse=${Ref.verse(verseId)}")
    }
    val search = { query: String -> nav.navigate("search?q=${Uri.encode(query)}") }

    NavHost(nav, startDestination = "books") {
        composable("books") {
            BooksScreen(
                container = container,
                onOpen = { book, chapter -> nav.navigate("reader/$book/$chapter") },
                onSearch = { search("") },
                onSettings = { nav.navigate("settings") },
                onAbout = { nav.navigate("about") },
            )
        }
        composable(
            "reader/{book}/{chapter}?verse={verse}",
            arguments = listOf(
                navArgument("book") { type = NavType.IntType },
                navArgument("chapter") { type = NavType.IntType },
                navArgument("verse") { type = NavType.IntType; defaultValue = 0 },
            ),
        ) { entry ->
            val args = requireNotNull(entry.arguments)
            ReaderScreen(
                container = container,
                book = args.getInt("book"),
                chapter = args.getInt("chapter"),
                verse = args.getInt("verse"),
                onBack = { nav.navigateUp() },
                onSearch = search,
                onSettings = { nav.navigate("settings") },
            )
        }
        composable(
            "search?q={q}",
            arguments = listOf(navArgument("q") { type = NavType.StringType; defaultValue = "" }),
        ) { entry ->
            SearchScreen(
                container = container,
                initialQuery = entry.arguments?.getString("q").orEmpty(),
                onBack = { nav.navigateUp() },
                onOpen = openVerse,
            )
        }
        composable("settings") { SettingsScreen(container, onBack = { nav.navigateUp() }) }
        composable("about") { AboutScreen(container, onBack = { nav.navigateUp() }) }
    }
}
