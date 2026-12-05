package com.example.navigation

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.core.AppContainer
import com.example.domain.model.NoteItem
import com.example.domain.model.ToolCategory
import com.example.domain.model.ToolIds
import com.example.features.ai.AiChatScreen
import com.example.features.ai.AiImageGeneratorScreen
import com.example.features.ai.AiTextToolScreen
import com.example.features.ai.DegreeAnalystScreen
import com.example.features.creator.LyricsFormatterScreen
import com.example.features.creator.SrtSubtitleGeneratorScreen
import com.example.features.explore.ExploreScreen
import com.example.features.favorites.FavoritesScreen
import com.example.features.history.HistoryScreen
import com.example.features.home.HomeScreen
import com.example.features.media.BackgroundRemoverScreen
import com.example.features.media.ImageToolScreen
import com.example.features.media.MediaTransformScreen
import com.example.features.media.ThumbnailDownloaderScreen
import com.example.features.media.ThumbnailMakerScreen
import com.example.features.productivity.CalculatorScreen
import com.example.features.productivity.NotesScreen
import com.example.features.productivity.PasswordGeneratorScreen
import com.example.features.productivity.PdfToolsScreen
import com.example.features.productivity.QrGeneratorScreen
import com.example.features.productivity.TextCounterScreen
import com.example.features.productivity.UnitConverterScreen
import com.example.features.settings.SettingsScreen
import com.example.features.student.StudentDepartmentSelectionScreen
import com.example.features.student.StudentModeScreen
import com.example.features.student.StudyAnalyzerScreen
import com.example.presentation.AiChatViewModel
import com.example.presentation.AiImageViewModel
import com.example.presentation.AiTextToolViewModel
import com.example.presentation.DegreeAnalystViewModel
import com.example.presentation.MainViewModel
import com.example.presentation.StudentModeViewModel
import com.example.presentation.StudentTab
import com.example.services.AiServiceManager

object BaluRoutes {
    const val HOME = "home"
    const val EXPLORE = "explore"
    const val FAVORITES = "favorites"
    const val HISTORY = "history"
    const val SETTINGS = "settings"
    const val STUDENT_DEPARTMENT_SELECT = "student_department_select"
    const val TOOL = "tool/{toolId}"

    fun toolRoute(toolId: String): String = "tool/$toolId"
}

private data class BottomTabItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val BOTTOM_TABS = listOf(
    BottomTabItem(BaluRoutes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
    BottomTabItem(BaluRoutes.EXPLORE, "Explore", Icons.Filled.Explore, Icons.Outlined.Explore),
    BottomTabItem(BaluRoutes.FAVORITES, "Favorites", Icons.Filled.Star, Icons.Outlined.StarBorder),
    BottomTabItem(BaluRoutes.HISTORY, "History", Icons.Filled.History, Icons.Outlined.History),
    BottomTabItem(BaluRoutes.SETTINGS, "Settings", Icons.Filled.Settings, Icons.Outlined.Settings)
)

@Composable
fun BaluToolsApp(
    container: AppContainer,
    mainViewModel: MainViewModel
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val settings by mainViewModel.settings.collectAsStateWithLifecycle()
    val favoriteIds by mainViewModel.favoriteToolIds.collectAsStateWithLifecycle()
    val historyItems by mainViewModel.historyItems.collectAsStateWithLifecycle()
    val notes by mainViewModel.notes.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        if (settings.xkiroApiKey.isBlank() && !AiServiceManager.hasBuiltInXkiroKey()) {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            val copied = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()?.trim().orEmpty()
            if (copied.startsWith("sk-") && copied.length >= 24 && !copied.any { it.isWhitespace() }) {
                mainViewModel.setXkiroApiKey(copied)
            }
        }
    }

    var pendingExploreCategory by remember { mutableStateOf<ToolCategory?>(null) }
    var pendingStudentTab by remember { mutableStateOf<StudentTab?>(null) }

    val aiChatViewModel: AiChatViewModel = viewModel(factory = AiChatViewModel.provideFactory(container))
    val aiTextViewModel: AiTextToolViewModel = viewModel(factory = AiTextToolViewModel.provideFactory(container))
    val aiImageViewModel: AiImageViewModel = viewModel(factory = AiImageViewModel.provideFactory(container))
    val degreeAnalystViewModel: DegreeAnalystViewModel = viewModel(factory = DegreeAnalystViewModel.provideFactory(container))
    val studentModeViewModel: StudentModeViewModel = viewModel(factory = StudentModeViewModel.provideFactory(container))
    val questionBankItems by studentModeViewModel.questionBankItems.collectAsStateWithLifecycle()

    val showBottomBar = currentRoute in BOTTOM_TABS.map { it.route }

    val shortXkiroModel = remember(settings.xkiroModel) {
        settings.xkiroModel
            .ifBlank { AiServiceManager.XKIRO_DEFAULT_FREE_MODEL }
            .substringAfterLast('/')
    }
    val providerSubtitle = "xKiro Free • $shortXkiroModel"
    val modelBadgeLabel = "xKiro Free • $shortXkiroModel"

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openTool(toolId: String) {
        if (toolId == ToolIds.STUDENT_MODE && !settings.studentModeEnabled) {
            navController.navigate(BaluRoutes.STUDENT_DEPARTMENT_SELECT)
        } else {
            navController.navigate(BaluRoutes.toolRoute(toolId))
        }
    }

    fun openStudentDepartmentSelection() {
        navController.navigate(BaluRoutes.STUDENT_DEPARTMENT_SELECT)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp
                ) {
                    BOTTOM_TABS.forEach { tab ->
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
                            label = {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.onBackground,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag("nav_tab_${tab.route}")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = BaluRoutes.HOME,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            enterTransition = { fadeIn(animationSpec = tween(180)) },
            exitTransition = { fadeOut(animationSpec = tween(150)) }
        ) {
            composable(BaluRoutes.HOME) {
                val deptLabel = remember(settings.studentDepartment) {
                    studentModeViewModel.resolveDepartment(settings.studentDepartment).shortName
                }
                HomeScreen(
                    favoriteToolIds = favoriteIds,
                    modelBadgeLabel = modelBadgeLabel,
                    studentModeEnabled = settings.studentModeEnabled,
                    studentDepartmentLabel = deptLabel,
                    questionBankCount = questionBankItems.size,
                    onToggleStudentMode = mainViewModel::setStudentModeEnabled,
                    onChangeStudentDepartment = ::openStudentDepartmentSelection,
                    onOpenStudentTab = { tab ->
                        pendingStudentTab = tab
                        openTool(ToolIds.STUDENT_MODE)
                    },
                    onOpenTool = ::openTool,
                    onAskAiPrompt = { prompt ->
                        aiChatViewModel.sendMessage(prompt)
                        openTool(ToolIds.AI_CHAT)
                    },
                    onToggleFavorite = mainViewModel::toggleFavorite,
                    onOpenSettings = { navigateToTab(BaluRoutes.SETTINGS) },
                    onOpenExploreCategory = { category ->
                        pendingExploreCategory = category
                        navigateToTab(BaluRoutes.EXPLORE)
                    }
                )
            }

            composable(BaluRoutes.EXPLORE) {
                ExploreScreen(
                    initialCategory = pendingExploreCategory,
                    favoriteToolIds = favoriteIds,
                    onOpenTool = ::openTool,
                    onToggleFavorite = mainViewModel::toggleFavorite
                )
            }

            composable(BaluRoutes.FAVORITES) {
                FavoritesScreen(
                    favoriteToolIds = favoriteIds,
                    onOpenTool = ::openTool,
                    onRemoveFavorite = mainViewModel::removeFavorite,
                    onExploreClick = { navigateToTab(BaluRoutes.EXPLORE) }
                )
            }

            composable(BaluRoutes.HISTORY) {
                HistoryScreen(
                    historyItems = historyItems,
                    onOpenTool = ::openTool,
                    onDeleteItem = mainViewModel::deleteHistoryItem,
                    onClearAll = mainViewModel::clearHistory
                )
            }

            composable(BaluRoutes.SETTINGS) {
                SettingsScreen(
                    settings = settings,
                    onLoadFreeModels = container.aiServiceManager::fetchFreeModels,
                    onSetThemeMode = mainViewModel::setThemeMode,
                    onSetLanguage = mainViewModel::setLanguage,
                    onSetXkiroModel = mainViewModel::setXkiroModel,
                    onSetXkiroApiKey = mainViewModel::setXkiroApiKey,
                    onSetRequestTimeout = mainViewModel::setRequestTimeoutSeconds,
                    onSetDefaultImageQuality = mainViewModel::setDefaultImageQuality,
                    onResetDailyUsage = mainViewModel::resetDailyUsage,
                    onSetStudentModeEnabled = mainViewModel::setStudentModeEnabled,
                    onChangeStudentDepartment = ::openStudentDepartmentSelection,
                    onOpenStudentMode = {
                        pendingStudentTab = null
                        openTool(ToolIds.STUDENT_MODE)
                    }
                )
            }

            composable(BaluRoutes.STUDENT_DEPARTMENT_SELECT) {
                val isFav = ToolIds.STUDENT_MODE in favoriteIds
                StudentDepartmentSelectionScreen(
                    viewModel = studentModeViewModel,
                    isFavorite = isFav,
                    onBack = { navController.popBackStack() },
                    onToggleFavorite = { mainViewModel.toggleFavorite(ToolIds.STUDENT_MODE) },
                    onConfirmSelection = {
                        val prevRoute = navController.previousBackStackEntry?.destination?.route
                        val prevToolId = navController.previousBackStackEntry?.arguments?.getString("toolId")
                        if (prevRoute == BaluRoutes.TOOL && prevToolId == ToolIds.STUDENT_MODE) {
                            navController.popBackStack()
                        } else {
                            navController.navigate(BaluRoutes.toolRoute(ToolIds.STUDENT_MODE)) {
                                popUpTo(BaluRoutes.STUDENT_DEPARTMENT_SELECT) { inclusive = true }
                            }
                        }
                    }
                )
            }

            composable(
                route = BaluRoutes.TOOL,
                arguments = listOf(navArgument("toolId") { type = NavType.StringType })
            ) { entry ->
                val toolId = entry.arguments?.getString("toolId") ?: ToolIds.AI_CHAT
                val isFav = toolId in favoriteIds
                val onBack: () -> Unit = { navController.popBackStack() }
                val onToggleFav: () -> Unit = { mainViewModel.toggleFavorite(toolId) }
                val onRecord: (String) -> Unit = { summary ->
                    mainViewModel.recordToolActivity(toolId, summary)
                }

                when (toolId) {
                    ToolIds.AI_CHAT -> AiChatScreen(
                        viewModel = aiChatViewModel,
                        isFavorite = isFav,
                        providerLabel = providerSubtitle,
                        onBack = onBack,
                        onToggleFavorite = onToggleFav
                    )

                    ToolIds.STUDENT_MODE -> StudentModeScreen(
                        viewModel = studentModeViewModel,
                        isFavorite = isFav,
                        providerLabel = providerSubtitle,
                        initialTab = pendingStudentTab,
                        onBack = {
                            pendingStudentTab = null
                            onBack()
                        },
                        onToggleFavorite = onToggleFav,
                        onChangeDepartment = ::openStudentDepartmentSelection,
                        onSaveToNotes = { title, content ->
                            mainViewModel.saveNote(
                                NoteItem(
                                    title = title,
                                    content = content
                                )
                            )
                        }
                    )

                    ToolIds.STUDY_ANALYZER -> StudyAnalyzerScreen(
                        viewModel = studentModeViewModel,
                        isFavorite = isFav,
                        providerLabel = providerSubtitle,
                        onBack = onBack,
                        onToggleFavorite = onToggleFav,
                        onChangeDepartment = ::openStudentDepartmentSelection,
                        onSaveToNotes = { title, content ->
                            mainViewModel.saveNote(
                                NoteItem(
                                    title = title,
                                    content = content
                                )
                            )
                        }
                    )

                    ToolIds.DEGREE_ANALYST -> DegreeAnalystScreen(
                        viewModel = degreeAnalystViewModel,
                        isFavorite = isFav,
                        providerLabel = providerSubtitle,
                        onBack = onBack,
                        onToggleFavorite = onToggleFav,
                        onSaveToNotes = { title, content ->
                            mainViewModel.saveNote(
                                NoteItem(
                                    title = title,
                                    content = content
                                )
                            )
                        }
                    )

                    ToolIds.AI_IMAGE_GEN -> AiImageGeneratorScreen(
                        viewModel = aiImageViewModel,
                        isFavorite = isFav,
                        onBack = onBack,
                        onToggleFavorite = onToggleFav
                    )

                    ToolIds.AI_WRITING,
                    ToolIds.AI_SUMMARIZER,
                    ToolIds.AI_TRANSLATOR,
                    ToolIds.AI_CAPTION,
                    ToolIds.AI_PROMPT,
                    ToolIds.AI_CODE,
                    ToolIds.ESSAY_HELPER,
                    ToolIds.CONCEPT_SHEET,
                    ToolIds.YT_TITLE,
                    ToolIds.YT_DESCRIPTION,
                    ToolIds.SEO_TAGS,
                    ToolIds.HASHTAG_GEN,
                    ToolIds.VOICEOVER_SCRIPT,
                    ToolIds.THUMBNAIL_TEXT -> AiTextToolScreen(
                        toolId = toolId,
                        viewModel = aiTextViewModel,
                        isFavorite = isFav,
                        providerLabel = providerSubtitle,
                        onBack = onBack,
                        onToggleFavorite = onToggleFav,
                        onOpenThumbnailMaker = if (toolId == ToolIds.THUMBNAIL_TEXT) {
                            { openTool(ToolIds.THUMBNAIL_MAKER) }
                        } else null
                    )

                    ToolIds.LYRICS_FORMATTER -> LyricsFormatterScreen(
                        aiService = container.aiServiceManager,
                        isFavorite = isFav,
                        onBack = onBack,
                        onToggleFavorite = onToggleFav,
                        onRecordActivity = onRecord
                    )

                    ToolIds.SRT_GENERATOR -> SrtSubtitleGeneratorScreen(
                        isFavorite = isFav,
                        onBack = onBack,
                        onToggleFavorite = onToggleFav,
                        onRecordActivity = onRecord
                    )

                    ToolIds.IMAGE_COMPRESSOR,
                    ToolIds.IMAGE_RESIZER,
                    ToolIds.IMAGE_CONVERTER -> ImageToolScreen(
                        toolId = toolId,
                        defaultQuality = settings.defaultImageQuality,
                        mediaService = container.mediaProcessingService,
                        isFavorite = isFav,
                        onBack = onBack,
                        onToggleFavorite = onToggleFav,
                        onRecordActivity = onRecord
                    )

                    ToolIds.BG_REMOVER -> BackgroundRemoverScreen(
                        mediaService = container.mediaProcessingService,
                        isFavorite = isFav,
                        onBack = onBack,
                        onToggleFavorite = onToggleFav,
                        onRecordActivity = onRecord
                    )

                    ToolIds.THUMBNAIL_MAKER -> ThumbnailMakerScreen(
                        mediaService = container.mediaProcessingService,
                        aiService = container.aiServiceManager,
                        isFavorite = isFav,
                        onBack = onBack,
                        onToggleFavorite = onToggleFav,
                        onRecordActivity = onRecord
                    )

                    ToolIds.THUMBNAIL_DOWNLOADER -> ThumbnailDownloaderScreen(
                        mediaService = container.mediaProcessingService,
                        isFavorite = isFav,
                        onBack = onBack,
                        onToggleFavorite = onToggleFav,
                        onRecordActivity = onRecord
                    )

                    ToolIds.VIDEO_COMPRESSOR,
                    ToolIds.AUDIO_CONVERTER,
                    ToolIds.MP3_CONVERTER,
                    ToolIds.VIDEO_TO_MP3,
                    ToolIds.AUDIO_TRIMMER,
                    ToolIds.VIDEO_TRIMMER -> MediaTransformScreen(
                        toolId = toolId,
                        mediaService = container.mediaProcessingService,
                        isFavorite = isFav,
                        onBack = onBack,
                        onToggleFavorite = onToggleFav,
                        onRecordActivity = onRecord
                    )

                    ToolIds.PDF_TOOLS -> PdfToolsScreen(
                        isFavorite = isFav,
                        onBack = onBack,
                        onToggleFavorite = onToggleFav,
                        onRecordActivity = onRecord
                    )

                    ToolIds.QR_GENERATOR -> QrGeneratorScreen(
                        isFavorite = isFav,
                        onBack = onBack,
                        onToggleFavorite = onToggleFav,
                        onRecordActivity = onRecord
                    )

                    ToolIds.TEXT_COUNTER,
                    ToolIds.WORD_COUNTER -> TextCounterScreen(
                        toolId = toolId,
                        isFavorite = isFav,
                        onBack = onBack,
                        onToggleFavorite = onToggleFav
                    )

                    ToolIds.PASSWORD_GEN -> PasswordGeneratorScreen(
                        isFavorite = isFav,
                        onBack = onBack,
                        onToggleFavorite = onToggleFav,
                        onRecordActivity = onRecord
                    )

                    ToolIds.NOTES -> NotesScreen(
                        notes = notes,
                        isFavorite = isFav,
                        onBack = onBack,
                        onToggleFavorite = onToggleFav,
                        onSaveNote = mainViewModel::saveNote,
                        onDeleteNote = mainViewModel::deleteNote,
                        onTogglePin = mainViewModel::togglePinNote,
                        onRecordActivity = onRecord
                    )

                    ToolIds.CALCULATOR -> CalculatorScreen(
                        isFavorite = isFav,
                        onBack = onBack,
                        onToggleFavorite = onToggleFav
                    )

                    ToolIds.UNIT_CONVERTER -> UnitConverterScreen(
                        isFavorite = isFav,
                        onBack = onBack,
                        onToggleFavorite = onToggleFav
                    )

                    else -> AiChatScreen(
                        viewModel = aiChatViewModel,
                        isFavorite = isFav,
                        providerLabel = providerSubtitle,
                        onBack = onBack,
                        onToggleFavorite = onToggleFav
                    )
                }
            }
        }
    }
}
