package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryAdd
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.ThemeModePreference
import com.example.domain.model.QuizConfig
import com.example.domain.model.QuizMode
import com.example.ui.PhysioViewModel
import com.example.ui.screens.ClubBankScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.QuizBuilderScreen
import com.example.ui.screens.QuizScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.PhysioQBankTheme

object NavRoutes {
    const val HOME = "home"
    const val BUILDER = "builder"
    const val EXPLORE = "explore"
    const val CLUB = "club"
    const val SETTINGS = "settings"
}

private data class NavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

private val PrimaryTabs = listOf(
    NavTab(NavRoutes.HOME, "الرئيسية", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    NavTab(NavRoutes.BUILDER, "الاختبارات", Icons.Rounded.Quiz, Icons.Outlined.Quiz, "nav_builder"),
    NavTab(NavRoutes.EXPLORE, "البحث", Icons.Rounded.Search, Icons.Outlined.Search, "nav_explore"),
    NavTab(NavRoutes.CLUB, "بنك النادي", Icons.Rounded.LibraryAdd, Icons.Outlined.LibraryAdd, "nav_club"),
    NavTab(NavRoutes.SETTINGS, "الإعدادات", Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: PhysioViewModel = viewModel()
            val themePref by viewModel.themeMode.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (themePref) {
                ThemeModePreference.SYSTEM -> systemDark
                ThemeModePreference.LIGHT -> false
                ThemeModePreference.DARK -> true
            }

            PhysioQBankTheme(darkTheme = darkTheme) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    PhysioAppRoot(viewModel = viewModel, themePref = themePref)
                }
            }
        }
    }
}

@Composable
private fun PhysioAppRoot(
    viewModel: PhysioViewModel,
    themePref: ThemeModePreference
) {
    val allQuestions by viewModel.allQuestions.collectAsStateWithLifecycle()
    val progressMap by viewModel.progressMap.collectAsStateWithLifecycle()
    val sectionStats by viewModel.sectionStats.collectAsStateWithLifecycle()
    val quizSessions by viewModel.quizSessions.collectAsStateWithLifecycle()
    val overview by viewModel.overview.collectAsStateWithLifecycle()
    val secondsPerQuestion by viewModel.secondsPerQuestion.collectAsStateWithLifecycle()
    val activeQuiz by viewModel.activeQuiz.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    if (activeQuiz != null) {
        BackHandler { viewModel.closeActiveQuiz() }
        QuizScreen(
            state = activeQuiz!!,
            progressMap = progressMap,
            onSelectAnswer = viewModel::selectAnswer,
            onToggleStrikethrough = viewModel::toggleStrikethrough,
            onToggleHighlightWord = viewModel::toggleWordHighlight,
            onToggleFavorite = viewModel::toggleFavorite,
            onToggleFlag = viewModel::toggleFlag,
            onGoToQuestion = viewModel::goToQuestion,
            onSubmitQuiz = viewModel::submitActiveQuiz,
            onExitQuiz = viewModel::closeActiveQuiz
        )
        return
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: NavRoutes.HOME

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        PrimaryTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        PrimaryTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = NavRoutes.HOME,
                        modifier = Modifier
                            .widthIn(max = 840.dp)
                            .fillMaxSize()
                    ) {
                        composable(NavRoutes.HOME) {
                            DashboardScreen(
                                overview = overview,
                                sectionStats = sectionStats,
                                recentSessions = quizSessions,
                                onStartWeakSpotQuiz = { viewModel.startWeakSpotQuiz() },
                                onStartQuickReview = { filter, title ->
                                    viewModel.startQuickReview(filter, title)
                                },
                                onOpenBuilder = { navigateToTab(NavRoutes.BUILDER) },
                                onStartSectionQuiz = { sec ->
                                    viewModel.startCustomQuiz(
                                        QuizConfig(
                                            title = sec.sectionName,
                                            sectionIds = setOf(sec.sectionId),
                                            questionCount = sec.totalQuestions,
                                            mode = QuizMode.TUTOR
                                        )
                                    )
                                }
                            )
                        }
                        composable(NavRoutes.BUILDER) {
                            QuizBuilderScreen(
                                sectionStats = sectionStats,
                                allQuestions = allQuestions,
                                progressMap = progressMap,
                                defaultSecondsPerQuestion = secondsPerQuestion,
                                onStartQuiz = { cfg -> viewModel.startCustomQuiz(cfg) }
                            )
                        }
                        composable(NavRoutes.EXPLORE) {
                            ExploreScreen(
                                allQuestions = allQuestions,
                                progressMap = progressMap,
                                sectionStats = sectionStats,
                                onToggleFavorite = viewModel::toggleFavorite
                            )
                        }
                        composable(NavRoutes.CLUB) {
                            ClubBankScreen(
                                allQuestions = allQuestions,
                                sectionStats = sectionStats,
                                onSaveClubQuestion = viewModel::saveClubQuestion,
                                onDeleteClubQuestion = viewModel::deleteClubQuestion,
                                onImportJson = viewModel::importClubJson,
                                onImportCsv = viewModel::importClubCsv,
                                getBlankCsvTemplate = viewModel::getBlankCsvTemplate,
                                getClubExportJson = viewModel::getClubExportJson,
                                onShowMessage = viewModel::showStatusMessage
                            )
                        }
                        composable(NavRoutes.SETTINGS) {
                            SettingsScreen(
                                themeMode = themePref,
                                secondsPerQuestion = secondsPerQuestion,
                                onSetThemeMode = viewModel::setThemeMode,
                                onSetSecondsPerQuestion = viewModel::setSecondsPerQuestion,
                                getProgressBackupJson = viewModel::getProgressBackupJson,
                                onRestoreBackupJson = viewModel::restoreProgressBackup,
                                onResetAllStats = viewModel::resetAllStats,
                                onShowMessage = viewModel::showStatusMessage
                            )
                        }
                    }
                }
            }
        }
    }
}
