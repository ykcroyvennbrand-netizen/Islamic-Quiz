package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.content.IslamicKnowledgeLibrary
import com.example.data.firebase.AdminRepository
import com.example.data.firebase.AuthManager
import com.example.data.firebase.LearningRepository
import com.example.data.firebase.UserRepository
import com.example.data.firebase.VaultAndNoticeRepository
import com.example.data.model.AdminPermission
import com.example.data.model.Lesson
import com.example.data.model.MAX_HEARTS
import com.example.data.model.QuizQuestion
import com.example.data.model.SUPER_ADMIN_UID
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.remote.AiMuftiService
import com.example.data.remote.ImageUploadService
import com.example.localization.AppLanguage
import com.example.localization.LanguagePreferences
import com.example.localization.LocalStrings
import com.example.localization.StringsBn
import com.example.localization.StringsEn
import com.example.ui.components.IslamicQuizTopBar
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AiMuftiScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.LanguageSelectionScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.LearnScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.QuizScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MintTintSurface
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.IslamicQuizTheme
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.AiMuftiViewModel
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.QuizViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class MainTab(
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    LEARN(Icons.Rounded.School, Icons.Outlined.School, "nav_learn"),
    AI_MUFTI(Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_ai_mufti"),
    VAULT(Icons.Rounded.Bookmark, Icons.Outlined.BookmarkBorder, "nav_vault"),
    LEADERBOARD(Icons.Rounded.Leaderboard, Icons.Outlined.Leaderboard, "nav_leaderboard"),
    PROFILE(Icons.Rounded.Person, Icons.Outlined.PersonOutline, "nav_profile")
}

private sealed interface OverlayRoute {
    data object None : OverlayRoute
    data class Quiz(val lesson: Lesson, val preloadedQuestions: List<QuizQuestion>? = null) : OverlayRoute
    data object Notifications : OverlayRoute
    data object AdminPanel : OverlayRoute
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(PureWhite.toArgb(), PureWhite.toArgb()),
            navigationBarStyle = SystemBarStyle.light(PureWhite.toArgb(), PureWhite.toArgb())
        )

        setContent {
            IslamicQuizRootApp()
        }
    }
}

@Composable
private fun IslamicQuizRootApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val languagePrefs = remember { LanguagePreferences(context.applicationContext) }
    val currentLanguage by languagePrefs.languageFlow.collectAsStateWithLifecycle(initialValue = AppLanguage.ENGLISH)
    val isLanguageSelected by languagePrefs.isLanguageSelectedFlow.collectAsStateWithLifecycle(initialValue = false)

    val authManager = remember { AuthManager(Firebase.auth) }
    val db = remember { Firebase.firestore }
    val userRepository = remember { UserRepository(db, Firebase.auth) }
    val learningRepository = remember { LearningRepository(db, Firebase.auth) }
    val vaultRepository = remember { VaultAndNoticeRepository(db, Firebase.auth) }
    val adminRepository = remember { AdminRepository(db, Firebase.auth) }
    val aiMuftiService = remember { AiMuftiService() }
    val imageUploadService = remember { ImageUploadService() }

    val currentUser by authManager.observeAuthState().collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    var showSplash by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        delay(900)
        if (Firebase.auth.currentUser == null) {
            authManager.attemptSilentGoogleSignIn(context)
        }
        showSplash = false
    }

    val strings = if (currentLanguage == AppLanguage.BANGLA) StringsBn else StringsEn

    IslamicQuizTheme(isBangla = currentLanguage == AppLanguage.BANGLA) {
        CompositionLocalProvider(LocalStrings provides strings) {
            when {
                showSplash -> {
                    SplashScreen()
                }
                !isLanguageSelected -> {
                    LanguageSelectionScreen(
                        currentLanguage = currentLanguage,
                        onSelectLanguage = { lang ->
                            scope.launch { languagePrefs.setLanguage(lang) }
                        },
                        onContinue = { lang ->
                            scope.launch { languagePrefs.setLanguage(lang) }
                        }
                    )
                }
                currentUser == null -> {
                    AuthScreen(
                        authManager = authManager,
                        userRepository = userRepository,
                        imageUploadService = imageUploadService,
                        currentLanguage = currentLanguage,
                        onToggleLanguage = {
                            val next = if (currentLanguage == AppLanguage.ENGLISH) AppLanguage.BANGLA else AppLanguage.ENGLISH
                            scope.launch { languagePrefs.setLanguage(next) }
                        },
                        onAuthSuccess = {}
                    )
                }
                else -> {
                    val user = currentUser!!
                    val uid = user.uid
                    key(uid) {
                        var profileSyncError by remember(uid) { mutableStateOf<String?>(null) }
                        LaunchedEffect(uid) {
                            userRepository.ensureUserProfile(user, currentLanguage.code)
                                .onFailure { err ->
                                    profileSyncError = err.localizedMessage
                                }
                        }
                        AuthenticatedAppShell(
                            currentUserId = uid,
                            profileSyncError = profileSyncError,
                            onDismissProfileSyncError = { profileSyncError = null },
                            currentLanguage = currentLanguage,
                            onChangeLanguage = { lang ->
                                scope.launch {
                                    languagePrefs.setLanguage(lang)
                                    userRepository.updatePreferredLanguage(uid, lang.code)
                                }
                            },
                            authManager = authManager,
                            userRepository = userRepository,
                            learningRepository = learningRepository,
                            vaultRepository = vaultRepository,
                            adminRepository = adminRepository,
                            aiMuftiService = aiMuftiService,
                            imageUploadService = imageUploadService
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedAppShell(
    currentUserId: String,
    profileSyncError: String?,
    onDismissProfileSyncError: () -> Unit,
    currentLanguage: AppLanguage,
    onChangeLanguage: (AppLanguage) -> Unit,
    authManager: AuthManager,
    userRepository: UserRepository,
    learningRepository: LearningRepository,
    vaultRepository: VaultAndNoticeRepository,
    adminRepository: AdminRepository,
    aiMuftiService: AiMuftiService,
    imageUploadService: ImageUploadService
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalStrings.current

    val mainViewModel: MainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                MainViewModel(
                    currentUserId = currentUserId,
                    userRepository = userRepository,
                    learningRepository = learningRepository,
                    vaultRepository = vaultRepository,
                    imageUploadService = imageUploadService
                )
            }
        }
    )

    val aiMuftiViewModel: AiMuftiViewModel = viewModel(
        key = "ai_$currentUserId",
        factory = viewModelFactory {
            initializer {
                AiMuftiViewModel(
                    currentUserId = currentUserId,
                    learningRepository = learningRepository,
                    vaultRepository = vaultRepository,
                    aiMuftiService = aiMuftiService
                )
            }
        }
    )

    val profileState by mainViewModel.userProfileState.collectAsStateWithLifecycle()
    val categoriesState by mainViewModel.categoriesState.collectAsStateWithLifecycle()
    val lessonsState by mainViewModel.lessonsState.collectAsStateWithLifecycle()
    val dailyHadithsState by mainViewModel.dailyHadithsState.collectAsStateWithLifecycle()
    val bookmarksState by mainViewModel.bookmarksState.collectAsStateWithLifecycle()
    val noticesState by mainViewModel.noticesState.collectAsStateWithLifecycle()
    val notificationsState by mainViewModel.notificationsState.collectAsStateWithLifecycle()
    val leaderboardState by mainViewModel.leaderboardState.collectAsStateWithLifecycle()
    val isUploadingPhoto by mainViewModel.isUploadingPhoto.collectAsStateWithLifecycle()
    val actionMessage by mainViewModel.actionMessage.collectAsStateWithLifecycle()

    val rawProfile = (profileState as? UiState.Success)?.data
    val firebaseUser = Firebase.auth.currentUser
    val userProfile = rawProfile ?: if (currentUserId == SUPER_ADMIN_UID) {
        UserProfile(
            uid = SUPER_ADMIN_UID,
            name = firebaseUser?.displayName?.takeIf { it.isNotBlank() } ?: "Owner & Super Admin",
            email = firebaseUser?.email.orEmpty(),
            photoURL = firebaseUser?.photoUrl?.toString().orEmpty(),
            preferredLanguage = currentLanguage.code,
            role = UserRole.SUPER_ADMIN.key,
            permissions = AdminPermission.ALL
        )
    } else {
        null
    }
    val unreadNotifications = (notificationsState as? UiState.Success)?.data?.count { !it.read } ?: 0
    val savedBookmarkRefs = remember(bookmarksState) {
        (bookmarksState as? UiState.Success)?.data?.map { it.referenceSource }?.toSet().orEmpty()
    }

    var activeTab by remember { mutableStateOf(MainTab.LEARN) }
    var overlayRoute by remember { mutableStateOf<OverlayRoute>(OverlayRoute.None) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(actionMessage) {
        if (actionMessage != null) {
            snackbarHostState.showSnackbar(actionMessage!!)
            mainViewModel.clearActionMessage()
        }
    }

    LaunchedEffect(profileSyncError) {
        if (!profileSyncError.isNullOrBlank()) {
            snackbarHostState.showSnackbar(profileSyncError)
            onDismissProfileSyncError()
        }
    }

    val toggleLanguage = {
        val next = if (currentLanguage == AppLanguage.ENGLISH) AppLanguage.BANGLA else AppLanguage.ENGLISH
        onChangeLanguage(next)
    }

    when (val overlay = overlayRoute) {
        is OverlayRoute.Quiz -> {
            val quizViewModel: QuizViewModel = viewModel(
                key = "quiz_${currentUserId}_${overlay.lesson.id}",
                factory = viewModelFactory {
                    initializer {
                        QuizViewModel(
                            currentUserId = currentUserId,
                            lesson = overlay.lesson,
                            initialHearts = userProfile?.hearts ?: MAX_HEARTS,
                            learningRepository = learningRepository,
                            userRepository = userRepository,
                            vaultRepository = vaultRepository,
                            preloadedQuestions = overlay.preloadedQuestions
                        )
                    }
                }
            )
            QuizScreen(
                lesson = overlay.lesson,
                userProfile = userProfile,
                quizViewModel = quizViewModel,
                language = currentLanguage,
                onExit = { overlayRoute = OverlayRoute.None },
                onAskAiMufti = { ctx ->
                    aiMuftiViewModel.attachContext(ctx)
                    overlayRoute = OverlayRoute.None
                    activeTab = MainTab.AI_MUFTI
                }
            )
        }

        OverlayRoute.Notifications -> {
            NotificationsScreen(
                notificationsState = notificationsState,
                noticesState = noticesState,
                language = currentLanguage,
                onMarkRead = { mainViewModel.markNotificationRead(it) },
                onMarkAllRead = { mainViewModel.markAllNotificationsRead() },
                onBack = { overlayRoute = OverlayRoute.None }
            )
        }

        OverlayRoute.AdminPanel -> {
            if (userProfile != null && userProfile.isAdminAccess) {
                val adminViewModel: AdminViewModel = viewModel(
                    key = "admin_$currentUserId",
                    factory = viewModelFactory {
                        initializer {
                            AdminViewModel(
                                adminRepository = adminRepository,
                                learningRepository = learningRepository,
                                imageUploadService = imageUploadService,
                                aiMuftiService = aiMuftiService
                            )
                        }
                    }
                )
                AdminPanelScreen(
                    currentUserProfile = userProfile,
                    adminViewModel = adminViewModel,
                    language = currentLanguage,
                    onBack = { overlayRoute = OverlayRoute.None }
                )
            } else {
                overlayRoute = OverlayRoute.None
            }
        }

        OverlayRoute.None -> {
            val tabTitle = { tab: MainTab ->
                when (tab) {
                    MainTab.LEARN -> strings.navLearn
                    MainTab.AI_MUFTI -> strings.navAiMufti
                    MainTab.VAULT -> strings.navVault
                    MainTab.LEADERBOARD -> strings.navLeaderboard
                    MainTab.PROFILE -> strings.navProfile
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize().background(PureWhite)) {
                val useRail = maxWidth >= 700.dp

                Scaffold(
                    containerColor = PureWhite,
                    contentWindowInsets = WindowInsets.navigationBars,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        IslamicQuizTopBar(
                            streakCount = userProfile?.streakCount ?: 0L,
                            xp = userProfile?.xp ?: 0L,
                            hearts = if (activeTab == MainTab.LEARN) (userProfile?.hearts ?: MAX_HEARTS) else null,
                            unreadNotifications = unreadNotifications,
                            currentLanguage = currentLanguage,
                            onToggleLanguage = toggleLanguage,
                            onOpenNotifications = { overlayRoute = OverlayRoute.Notifications }
                        )
                    },
                    bottomBar = {
                        if (!useRail) {
                            NavigationBar(
                                containerColor = PureWhite,
                                tonalElevation = 4.dp,
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                MainTab.entries.forEach { tab ->
                                    val selected = activeTab == tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { activeTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tabTitle(tab)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = tabTitle(tab),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = EmeraldPrimary,
                                            selectedTextColor = EmeraldDark,
                                            indicatorColor = MintTintSurface,
                                            unselectedIconColor = TextSecondary,
                                            unselectedTextColor = TextSecondary
                                        ),
                                        modifier = Modifier.testTag(tab.testTag)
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
                            NavigationRail(
                                containerColor = PureWhite,
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                MainTab.entries.forEach { tab ->
                                    val selected = activeTab == tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { activeTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tabTitle(tab)
                                            )
                                        },
                                        label = { Text(tabTitle(tab), maxLines = 1) },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = EmeraldPrimary,
                                            selectedTextColor = EmeraldDark,
                                            indicatorColor = MintTintSurface,
                                            unselectedIconColor = TextSecondary,
                                            unselectedTextColor = TextSecondary
                                        )
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .background(SubtleBorder)
                            )
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            when (activeTab) {
                                MainTab.LEARN -> {
                                    LearnScreen(
                                        userProfile = userProfile,
                                        categoriesState = categoriesState,
                                        lessonsState = lessonsState,
                                        dailyHadithsState = dailyHadithsState,
                                        noticesState = noticesState,
                                        savedBookmarkRefs = savedBookmarkRefs,
                                        language = currentLanguage,
                                        onStartLesson = { lesson ->
                                            val fallbackQuestions = IslamicKnowledgeLibrary.getQuestionsForLesson(lesson.id)
                                                .takeIf { it.isNotEmpty() }
                                            overlayRoute = OverlayRoute.Quiz(lesson, fallbackQuestions)
                                        },
                                        onBookmarkHadith = { hadith -> mainViewModel.bookmarkDailyHadith(hadith) },
                                        onAskAiMufti = { ctx ->
                                            aiMuftiViewModel.attachContext(ctx)
                                            activeTab = MainTab.AI_MUFTI
                                        },
                                        onOpenAiStudio = { mode ->
                                            aiMuftiViewModel.setMode(mode)
                                            activeTab = MainTab.AI_MUFTI
                                        },
                                        onOpenAdminPanel = { overlayRoute = OverlayRoute.AdminPanel }
                                    )
                                }

                                MainTab.AI_MUFTI -> {
                                    AiMuftiScreen(
                                        viewModel = aiMuftiViewModel,
                                        language = currentLanguage,
                                        onLaunchAiQuiz = { lesson, questions ->
                                            overlayRoute = OverlayRoute.Quiz(lesson, questions)
                                        }
                                    )
                                }

                                MainTab.VAULT -> {
                                    VaultScreen(
                                        bookmarksState = bookmarksState,
                                        dailyHadithsState = dailyHadithsState,
                                        language = currentLanguage,
                                        onUpdateNote = { id, note -> mainViewModel.updateBookmarkNote(id, note) },
                                        onDeleteBookmark = { id -> mainViewModel.deleteBookmark(id) },
                                        onAskAiMufti = { ctx ->
                                            aiMuftiViewModel.attachContext(ctx)
                                            activeTab = MainTab.AI_MUFTI
                                        }
                                    )
                                }

                                MainTab.LEADERBOARD -> {
                                    LeaderboardScreen(
                                        leaderboardState = leaderboardState,
                                        currentUserId = currentUserId
                                    )
                                }

                                MainTab.PROFILE -> {
                                    ProfileScreen(
                                        currentUserId = currentUserId,
                                        userProfile = userProfile,
                                        currentLanguage = currentLanguage,
                                        isUploadingPhoto = isUploadingPhoto,
                                        isImageHostingConfigured = mainViewModel.isImageHostingConfigured(),
                                        authManager = authManager,
                                        userRepository = userRepository,
                                        onSelectLanguage = onChangeLanguage,
                                        onUpdateName = { mainViewModel.updateUserName(it) },
                                        onUploadPhoto = { uri -> mainViewModel.uploadAndSetProfilePhoto(context, uri) },
                                        onSetDirectPhotoUrl = { url -> mainViewModel.setDirectProfilePhotoUrl(url) },
                                        onOpenAdminPanel = { overlayRoute = OverlayRoute.AdminPanel },
                                        onSignOut = {
                                            scope.launch { authManager.signOut(context) }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
