package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.res.Configuration
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.data.DataStorePreferencesRepository
import com.example.data.StartupThemeStore
import com.example.domain.ThemeMode
import com.example.platform.BrowserLaunchResult
import com.example.platform.ExternalBrowserLauncher
import com.example.ui.FindlyUiEvent
import com.example.ui.FindlyViewModel
import com.example.ui.LocalReducedMotion
import com.example.ui.createLocalizedConfiguration
import com.example.ui.createLocalizedContext
import com.example.ui.layoutDirectionFor
import com.example.ui.resolveLocale
import com.example.ui.screens.FindlySplashScreen
import com.example.ui.screens.SearchBuilderScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.FindlyTheme
import com.example.ui.theme.FindlyThemeTokens
import com.example.ui.theme.findlyTypographyForLocale
import java.util.Locale

object FindlyRoutes {
    const val ROUTE_BUILDER = "search_builder"
    const val ROUTE_SETTINGS = "settings"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        val preferencesRepository = DataStorePreferencesRepository(applicationContext)
        val initialPreferences = StartupThemeStore.loadInitialPreferences(
            context = applicationContext,
            fallbackRepository = preferencesRepository,
        )
        val systemNight =
            (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
        val initialDarkTheme = when (initialPreferences.themeMode) {
            ThemeMode.SYSTEM -> systemNight
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }
        window.setBackgroundDrawable(
            ColorDrawable(if (initialDarkTheme) 0xFF08080A.toInt() else 0xFFF8F9FC.toInt())
        )
        enableEdgeToEdge(
            statusBarStyle = if (initialDarkTheme) {
                SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(
                    android.graphics.Color.TRANSPARENT,
                    android.graphics.Color.TRANSPARENT,
                )
            },
            navigationBarStyle = if (initialDarkTheme) {
                SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(
                    android.graphics.Color.TRANSPARENT,
                    android.graphics.Color.TRANSPARENT,
                )
            },
        )

        val activityContext = this

        setContent {
            val viewModel: FindlyViewModel = viewModel(
                factory = FindlyViewModel.Factory(
                    preferencesRepository = preferencesRepository,
                    initialPreferences = initialPreferences,
                    onPreferencesSynced = { prefs ->
                        StartupThemeStore.saveMirror(applicationContext, prefs)
                        StartupThemeStore.applyApplicationNightModeIfNeeded(
                            applicationContext,
                            prefs.themeMode,
                        )
                    },
                    onThemeModeSaved = { mode ->
                        StartupThemeStore.saveThemeMode(applicationContext, mode)
                    },
                )
            )
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (uiState.preferences.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            LaunchedEffect(darkTheme) {
                window.setBackgroundDrawable(
                    ColorDrawable(if (darkTheme) 0xFF08080A.toInt() else 0xFFF8F9FC.toInt())
                )
                enableEdgeToEdge(
                    statusBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT,
                        )
                    },
                    navigationBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT,
                        )
                    },
                )
            }

            FindlyTheme(
                darkTheme = darkTheme,
                animateColors = uiState.isInitialized,
            ) {
                FindlyAppNav(
                    viewModel = viewModel,
                    platformContext = activityContext,
                )
            }
        }
    }
}

@Composable
fun FindlyAppNav(
    viewModel: FindlyViewModel,
    platformContext: Context = LocalContext.current,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val baseConfig = LocalConfiguration.current
    val baseContext = LocalContext.current
    val systemLocale = remember(baseConfig) {
        val locales = baseConfig.locales
        if (!locales.isEmpty) locales[0] else Locale.getDefault()
    }
    val locale = remember(uiState.preferences.appLanguage, systemLocale) {
        resolveLocale(uiState.preferences.appLanguage, systemLocale)
    }
    val isArabic = locale.language.lowercase() == "ar"
    val layoutDirection = remember(locale) { layoutDirectionFor(locale) }
    val localizedConfig = remember(baseConfig, locale) {
        createLocalizedConfiguration(baseConfig, locale)
    }
    val localizedContext = remember(baseContext, locale) {
        createLocalizedContext(baseContext, locale)
    }
    val localizedTypography = remember(isArabic) {
        findlyTypographyForLocale(isArabic)
    }

    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalConfiguration provides localizedConfig,
        LocalResources provides localizedContext.resources,
        LocalLayoutDirection provides layoutDirection,
    ) {
        MaterialTheme(
            colorScheme = MaterialTheme.colorScheme,
            typography = localizedTypography,
            shapes = MaterialTheme.shapes,
        ) {
            val reducedMotion = LocalReducedMotion.current
            val splashOutMs = if (reducedMotion) 0 else 130
            val mainInMs = if (reducedMotion) 0 else 180
            val transitionBackdrop = if (FindlyThemeTokens.colors.isDark) {
                Color(0xFF08080A)
            } else {
                Color(0xFFF8F9FC)
            }

            // Solid themed backdrop + sequential fadeOut -> delayed fadeIn prevents
            // overlapping semi-transparent ghosting between splash logo and main UI.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(transitionBackdrop),
            ) {
                AnimatedContent(
                    targetState = uiState.isInitialized,
                    transitionSpec = {
                        fadeIn(
                            animationSpec = tween(
                                durationMillis = mainInMs,
                                delayMillis = splashOutMs,
                                easing = FastOutSlowInEasing,
                            )
                        ) togetherWith fadeOut(
                            animationSpec = tween(
                                durationMillis = splashOutMs,
                                easing = FastOutSlowInEasing,
                            )
                        )
                    },
                    label = "splashToMain",
                ) { initialized ->
                if (!initialized) {
                    FindlySplashScreen()
                } else {
                    val navController = rememberNavController()
                    val snackbarHostState = remember { SnackbarHostState() }
                    val currentLocalizedContext by rememberUpdatedState(localizedContext)
                    val navFadeMs = if (reducedMotion) 0 else 190
                    val navSlideMs = if (reducedMotion) 0 else 220

                    LaunchedEffect(viewModel) {
                        viewModel.events.collect { event ->
                            when (event) {
                                is FindlyUiEvent.CopyQuery -> {
                                    copyToClipboard(platformContext, event.query)
                                    snackbarHostState.showSnackbar(
                                        currentLocalizedContext.getString(R.string.msg_copied),
                                    )
                                }
                                is FindlyUiEvent.LaunchBrowser -> {
                                    val result = ExternalBrowserLauncher.launch(
                                        context = platformContext,
                                        url = event.url,
                                        preference = event.browserPreference,
                                    )
                                    if (result == BrowserLaunchResult.NoBrowserFound) {
                                        snackbarHostState.showSnackbar(
                                            currentLocalizedContext.getString(R.string.msg_no_browser),
                                        )
                                    }
                                }
                                is FindlyUiEvent.ShowMessage -> {
                                    snackbarHostState.showSnackbar(event.message)
                                }
                                is FindlyUiEvent.ShowMessageRes -> {
                                    snackbarHostState.showSnackbar(
                                        currentLocalizedContext.getString(event.resId),
                                    )
                                }
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = FindlyRoutes.ROUTE_BUILDER,
                        enterTransition = {
                            fadeIn(tween(navFadeMs)) + slideIntoContainer(
                                AnimatedContentTransitionScope.SlideDirection.Start,
                                tween(navSlideMs),
                            )
                        },
                        exitTransition = { fadeOut(tween(navFadeMs)) },
                        popEnterTransition = { fadeIn(tween(navFadeMs)) },
                        popExitTransition = {
                            fadeOut(tween(navFadeMs)) + slideOutOfContainer(
                                AnimatedContentTransitionScope.SlideDirection.End,
                                tween(navSlideMs),
                            )
                        },
                    ) {
                        composable(FindlyRoutes.ROUTE_BUILDER) {
                            SearchBuilderScreen(
                                state = uiState,
                                viewModel = viewModel,
                                snackbarHostState = snackbarHostState,
                                onOpenSettings = { navController.navigate(FindlyRoutes.ROUTE_SETTINGS) },
                            )
                        }
                        composable(FindlyRoutes.ROUTE_SETTINGS) {
                            SettingsScreen(
                                preferences = uiState.preferences,
                                onSetDefaultEngine = viewModel::onSetDefaultEngine,
                                onSetThemeMode = viewModel::onSetThemeMode,
                                onSetAppLanguage = viewModel::onSetAppLanguage,
                                onSetBrowserPreference = viewModel::onSetBrowserPreference,
                                onNavigateBack = { navController.popBackStack() },
                            )
                        }
                    }
                }
            }
            }
        }
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText("Findly search query", text)
    clipboard.setPrimaryClip(clip)
}
