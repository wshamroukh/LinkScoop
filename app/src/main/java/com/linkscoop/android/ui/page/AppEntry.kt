package com.linkscoop.android.ui.page

import android.webkit.CookieManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.linkscoop.android.R
import com.linkscoop.android.ui.common.Route
import com.linkscoop.android.ui.common.animatedComposable
import com.linkscoop.android.ui.common.arg
import com.linkscoop.android.ui.common.id
import com.linkscoop.android.ui.common.slideInVerticallyComposable
import com.linkscoop.android.ui.page.command.TaskListPage
import com.linkscoop.android.ui.page.command.TaskLogPage
import com.linkscoop.android.ui.page.downloadv2.DownloadPageV2
import com.linkscoop.android.ui.page.downloadv2.DownloadSheets
import com.linkscoop.android.ui.page.downloadv2.configure.DownloadDialogViewModel
import com.linkscoop.android.ui.page.settings.SettingsPage
import com.linkscoop.android.ui.page.settings.about.AboutPage
import com.linkscoop.android.ui.page.settings.about.CreditsPage
import com.linkscoop.android.ui.page.settings.about.SponsorsPage
import com.linkscoop.android.ui.page.settings.about.UpdatePage
import com.linkscoop.android.ui.page.settings.appearance.AppearancePreferences
import com.linkscoop.android.ui.page.settings.appearance.DarkThemePreferences
import com.linkscoop.android.ui.page.settings.appearance.LanguagePage
import com.linkscoop.android.ui.page.settings.command.TemplateEditPage
import com.linkscoop.android.ui.page.settings.command.TemplateListPage
import com.linkscoop.android.ui.page.settings.directory.DownloadDirectoryPreferences
import com.linkscoop.android.ui.page.settings.format.DownloadFormatPreferences
import com.linkscoop.android.ui.page.settings.format.SubtitlePreference
import com.linkscoop.android.ui.page.settings.general.GeneralDownloadPreferences
import com.linkscoop.android.ui.page.settings.network.CookieProfilePage
import com.linkscoop.android.ui.page.settings.network.CookiesViewModel
import com.linkscoop.android.ui.page.settings.network.NetworkPreferences
import com.linkscoop.android.ui.page.settings.network.WebViewPage
import com.linkscoop.android.ui.page.settings.troubleshooting.TroubleShootingPage
import com.linkscoop.android.ui.page.videolist.VideoListPage
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

private enum class MainTab(val label: Int, val icon: ImageVector) {
    Queue(R.string.nav_queue, Icons.Outlined.Home),
    Downloads(R.string.downloads_history, Icons.Outlined.Download),
    Settings(R.string.settings, Icons.Outlined.Settings),
}

@Composable
fun AppEntry(dialogViewModel: DownloadDialogViewModel) {

    val navController = rememberNavController()
    val sheetValue by dialogViewModel.sheetValueFlow.collectAsStateWithLifecycle()
    val cookiesViewModel: CookiesViewModel = koinViewModel()
    val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route

    val onNavigateBack: () -> Unit = {
        with(navController) {
            if (currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED) {
                popBackStack()
            }
        }
    }

    LaunchedEffect(sheetValue, currentRoute) {
        if (
            sheetValue == DownloadDialogViewModel.SheetValue.Expanded &&
                currentRoute != null &&
                currentRoute != Route.HOME
        ) {
            navController.popBackStack(route = Route.HOME, inclusive = false)
        }
    }

    val onNavigateTo: (String) -> Unit = { route ->
        navController.navigate(route) { launchSingleTop = true }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(navController = navController, startDestination = Route.HOME) {
            animatedComposable(Route.HOME) {
                MainTabs(
                    dialogViewModel = dialogViewModel,
                    isActive = currentRoute == Route.HOME,
                    showQueue = sheetValue == DownloadDialogViewModel.SheetValue.Expanded,
                    onNavigateTo = onNavigateTo,
                )
            }
            animatedComposable(Route.TASK_LIST) {
                TaskListPage(
                    onNavigateBack = onNavigateBack,
                    onNavigateToDetail = { onNavigateTo(Route.TASK_LOG id it) },
                )
            }
            slideInVerticallyComposable(
                Route.TASK_LOG arg Route.TASK_HASHCODE,
                arguments = listOf(navArgument(Route.TASK_HASHCODE) { type = NavType.IntType }),
            ) {
                TaskLogPage(
                    onNavigateBack = onNavigateBack,
                    taskHashCode = it.arguments?.getInt(Route.TASK_HASHCODE) ?: -1,
                )
            }
            settingsGraph(onNavigateBack, onNavigateTo, cookiesViewModel)
        }
        DownloadSheets(dialogViewModel)
        AppUpdater()
        YtdlpUpdater()
    }
}

@Composable
private fun MainTabs(
    dialogViewModel: DownloadDialogViewModel,
    isActive: Boolean,
    showQueue: Boolean,
    onNavigateTo: (String) -> Unit,
) {
    val tabs = MainTab.entries
    val pagerState = rememberPagerState { tabs.size }
    val scope = rememberCoroutineScope()

    BackHandler(enabled = isActive && pagerState.currentPage != MainTab.Queue.ordinal) {
        scope.launch { pagerState.animateScrollToPage(MainTab.Queue.ordinal) }
    }
    LaunchedEffect(showQueue) { if (showQueue) pagerState.scrollToPage(MainTab.Queue.ordinal) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            Box(
                modifier =
                    Modifier.fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                NavigationBar(
                    modifier =
                        Modifier.widthIn(max = 440.dp)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(28.dp)),
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    windowInsets = WindowInsets(0, 0, 0, 0),
                ) {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = pagerState.currentPage == tab.ordinal,
                            colors =
                                NavigationBarItemDefaults.colors(
                                    selectedIconColor =
                                        MaterialTheme.colorScheme.onPrimaryContainer,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                            onClick = {
                                scope.launch { pagerState.animateScrollToPage(tab.ordinal) }
                            },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = {
                                Text(
                                    stringResource(tab.label),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        )
                    }
                }
            }
        },
    ) { padding ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding),
        ) { page ->
            val isCurrentPage = isActive && pagerState.settledPage == page
            when (tabs[page]) {
                MainTab.Queue ->
                    DownloadPageV2(
                        dialogViewModel = dialogViewModel,
                        onOpenCommandTasks = { onNavigateTo(Route.TASK_LIST) },
                    )
                MainTab.Downloads -> VideoListPage(isActive = isCurrentPage)
                MainTab.Settings ->
                    SettingsPage(isActive = isCurrentPage, onNavigateTo = onNavigateTo)
            }
        }
    }
}

private fun NavGraphBuilder.settingsGraph(
    onNavigateBack: () -> Unit,
    onNavigateTo: (route: String) -> Unit,
    cookiesViewModel: CookiesViewModel,
) {
    animatedComposable(Route.DOWNLOAD_DIRECTORY) { DownloadDirectoryPreferences(onNavigateBack) }
    animatedComposable(Route.GENERAL_DOWNLOAD_PREFERENCES) {
        GeneralDownloadPreferences(onNavigateBack = { onNavigateBack() }) {
            onNavigateTo(Route.TEMPLATE)
        }
    }
    animatedComposable(Route.DOWNLOAD_FORMAT) {
        DownloadFormatPreferences(onNavigateBack = onNavigateBack) {
            onNavigateTo(Route.SUBTITLE_PREFERENCES)
        }
    }
    animatedComposable(Route.SUBTITLE_PREFERENCES) { SubtitlePreference { onNavigateBack() } }
    animatedComposable(Route.ABOUT) {
        AboutPage(
            onNavigateBack = onNavigateBack,
            onNavigateToCreditsPage = { onNavigateTo(Route.CREDITS) },
            onNavigateToUpdatePage = { onNavigateTo(Route.AUTO_UPDATE) },
            onNavigateToDonatePage = { onNavigateTo(Route.DONATE) },
        )
    }
    animatedComposable(Route.DONATE) { SponsorsPage(onNavigateBack) }
    animatedComposable(Route.CREDITS) { CreditsPage(onNavigateBack) }
    animatedComposable(Route.AUTO_UPDATE) { UpdatePage(onNavigateBack) }
    animatedComposable(Route.APPEARANCE) {
        AppearancePreferences(onNavigateBack = onNavigateBack, onNavigateTo = onNavigateTo)
    }
    animatedComposable(Route.LANGUAGES) { LanguagePage { onNavigateBack() } }
    animatedComposable(Route.TEMPLATE) {
        TemplateListPage(onNavigateBack = onNavigateBack) {
            onNavigateTo(Route.TEMPLATE_EDIT id it)
        }
    }
    animatedComposable(
        Route.TEMPLATE_EDIT arg Route.TEMPLATE_ID,
        arguments = listOf(navArgument(Route.TEMPLATE_ID) { type = NavType.IntType }),
    ) {
        TemplateEditPage(onNavigateBack, it.arguments?.getInt(Route.TEMPLATE_ID) ?: -1)
    }
    animatedComposable(Route.DARK_THEME) { DarkThemePreferences { onNavigateBack() } }
    animatedComposable(Route.NETWORK_PREFERENCES) {
        NetworkPreferences(
            navigateToCookieProfilePage = { onNavigateTo(Route.COOKIE_PROFILE) }
        ) {
            onNavigateBack()
        }
    }
    animatedComposable(Route.COOKIE_PROFILE) {
        CookieProfilePage(
            cookiesViewModel = cookiesViewModel,
            navigateToCookieGeneratorPage = { onNavigateTo(Route.COOKIE_GENERATOR_WEBVIEW) },
        ) {
            onNavigateBack()
        }
    }
    animatedComposable(Route.COOKIE_GENERATOR_WEBVIEW) {
        WebViewPage(cookiesViewModel = cookiesViewModel) {
            onNavigateBack()
            CookieManager.getInstance().flush()
        }
    }
    animatedComposable(Route.TROUBLESHOOTING) {
        TroubleShootingPage(onNavigateTo = onNavigateTo, onBack = onNavigateBack)
    }
}
