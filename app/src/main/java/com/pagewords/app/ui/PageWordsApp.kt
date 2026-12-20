package com.pagewords.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.pagewords.app.ui.about.AboutScreen
import com.pagewords.app.ui.books.BooksScreen
import com.pagewords.app.ui.review.ReviewScreen
import com.pagewords.app.ui.scan.ScanScreen
import com.pagewords.app.ui.words.WordListScreen

/** Navigation routes. */
object Destinations {
    const val BOOKS = "books"
    const val SCAN = "scan"
    const val ABOUT = "about"
    const val BOOK_ID_ARG = "bookId"
    const val WORDS = "words/{$BOOK_ID_ARG}"
    const val REVIEW_IMAGE_ARG = "imageFileName"
    const val REVIEW = "review/{$REVIEW_IMAGE_ARG}"

    /** Route to the review screen for a scan file name (no slashes, so no encoding is needed). */
    fun review(imageFileName: String): String = "review/$imageFileName"

    fun words(bookId: Long): String = "words/$bookId"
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
            BooksScreen(
                onScanClick = { navController.navigate(Destinations.SCAN) },
                onBookClick = { bookId -> navController.navigate(Destinations.words(bookId)) },
                onAboutClick = { navController.navigate(Destinations.ABOUT) },
            )
        }
        composable(
            route = Destinations.WORDS,
            arguments = listOf(
                navArgument(Destinations.BOOK_ID_ARG) { type = NavType.LongType },
            ),
        ) { backStackEntry ->
            val bookId = backStackEntry.arguments?.getLong(Destinations.BOOK_ID_ARG) ?: 0L
            WordListScreen(
                bookId = bookId,
                onBack = { navController.popBackStack() },
            )
        }
        composable(Destinations.SCAN) {
            ScanScreen(
                onBack = { navController.popBackStack() },
                onImageReady = { fileName ->
                    navController.navigate(Destinations.review(fileName))
                },
            )
        }
        composable(
            route = Destinations.REVIEW,
            arguments = listOf(
                navArgument(Destinations.REVIEW_IMAGE_ARG) { type = NavType.StringType },
            ),
        ) { backStackEntry ->
            val imageFileName = backStackEntry.arguments
                ?.getString(Destinations.REVIEW_IMAGE_ARG)
                .orEmpty()
            ReviewScreen(
                imageFileName = imageFileName,
                onRetake = { navController.popBackStack() },
            )
        }
        composable(Destinations.ABOUT) {
            AboutScreen(onBack = { navController.popBackStack() })
        }
    }
}
