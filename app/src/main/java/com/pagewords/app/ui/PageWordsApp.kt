package com.pagewords.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.pagewords.app.ui.books.BooksScreen

/** Navigation routes. More routes are added in later stages. */
object Destinations {
    const val BOOKS = "books"
}

@Composable
fun PageWordsApp() {
    val navController = rememberNavController()
    PageWordsNavHost(navController = navController)
}

@Composable
fun PageWordsNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = Destinations.BOOKS,
        modifier = modifier,
    ) {
        composable(Destinations.BOOKS) {
            BooksScreen()
        }
    }
}
