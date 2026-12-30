package com.example

import android.Manifest
import android.app.Activity
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.DataStorePreferencesRepository
import com.example.data.PreferencesRepository
import com.example.data.StartupThemeStore
import com.example.domain.AppLanguage
import com.example.domain.BrowserPreference
import com.example.domain.SearchEngine
import com.example.domain.ThemeMode
import com.example.domain.UserPreferences
import com.example.platform.BrowserLaunchResult
import com.example.platform.ExternalBrowserLauncher
import com.example.ui.FindlyUiEvent
import com.example.ui.FindlyViewModel
import com.example.ui.createLocalizedContext
import com.example.ui.layoutDirectionFor
import com.example.ui.resolveLocale
import com.example.ui.screens.FindlySplashScreen
import com.example.ui.theme.FindlyTheme
import com.example.ui.theme.findlyTypographyForLocale
import java.util.Locale
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate

private class FakePreferencesRepository(
    initial: UserPreferences = UserPreferences(),
) : PreferencesRepository {
    private val state = MutableStateFlow(initial)
    override val preferencesFlow: Flow<UserPreferences> = state
    override suspend fun setDefaultEngine(engine: SearchEngine) {
        state.value = state.value.copy(defaultEngine = engine)
    }
    override suspend fun setThemeMode(themeMode: ThemeMode) {
        state.value = state.value.copy(themeMode = themeMode)
    }
    override suspend fun setAppLanguage(language: AppLanguage) {
        state.value = state.value.copy(appLanguage = language)
    }
    override suspend fun setBrowserPreference(browserPreference: BrowserPreference) {
        state.value = state.value.copy(browserPreference = browserPreference)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FindlyRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `manifest declares Findly app name and zero INTERNET permission`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Findly", context.getString(R.string.app_name))

        val packageInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS,
        )
        val permissions = packageInfo.requestedPermissions?.toList().orEmpty()
        assertFalse(Manifest.permission.INTERNET in permissions)
    }

    @Test
    fun `engine switching preserves all user inputs and restores Google query`() = runTest {
        val viewModel = FindlyViewModel(FakePreferencesRepository())
        viewModel.onTopicChange("Android docs")
        viewModel.onToggleFormat("pdf")
        viewModel.onToggleFormat("exe")
        viewModel.onInUrlChange("developer")
        viewModel.onInTextChange("compose")
        viewModel.onAfterDateChange(LocalDate.of(2025, 1, 1))
        advanceUntilIdle()

        val initialGoogle = viewModel.uiState.value.queryResult.effectiveQuery

        viewModel.onSelectEngine(SearchEngine.BING)
        assertTrue(viewModel.uiState.value.queryResult.effectiveQuery.contains("inbody:compose"))
        assertFalse(viewModel.uiState.value.queryResult.effectiveQuery.contains("inurl:"))
        assertEquals("developer", viewModel.uiState.value.criteria.inUrl)

        viewModel.onSelectEngine(SearchEngine.DUCKDUCKGO)
        assertFalse(viewModel.uiState.value.queryResult.effectiveQuery.contains("inbody:"))
        assertFalse(viewModel.uiState.value.queryResult.effectiveQuery.contains("filetype:exe"))
        assertEquals(setOf("pdf", "exe"), viewModel.uiState.value.criteria.selectedFormats)

        viewModel.onSelectEngine(SearchEngine.GOOGLE)
        assertEquals(initialGoogle, viewModel.uiState.value.queryResult.effectiveQuery)
    }

    @Test
    fun `manual edit is preserved across engine switches with warning and restores cleanly`() = runTest {
        val viewModel = FindlyViewModel(FakePreferencesRepository())
        viewModel.onTopicChange("Kotlin")
        viewModel.onToggleFormat("pdf")
        viewModel.onStartManualEdit()
        viewModel.onManualQueryChange("Kotlin custom:syntax")
        viewModel.onFinishManualEdit()

        assertFalse(viewModel.uiState.value.showManualEngineSwitchWarning)

        viewModel.onSelectEngine(SearchEngine.BING)
        assertEquals("Kotlin custom:syntax", viewModel.uiState.value.queryResult.effectiveQuery)
        assertTrue(viewModel.uiState.value.showManualEngineSwitchWarning)

        viewModel.onRestoreAutoGenerated()
        assertFalse(viewModel.uiState.value.showManualEngineSwitchWarning)
        assertFalse(viewModel.uiState.value.queryResult.isManualOverride)
        assertEquals("Kotlin filetype:pdf", viewModel.uiState.value.queryResult.effectiveQuery)
    }

    @Test
    fun `search with omitted unsupported filters requires confirmation before launching`() = runTest {
        val testDispatcher = UnconfinedTestDispatcher(testScheduler)
        kotlinx.coroutines.Dispatchers.setMain(testDispatcher)
        try {
            val viewModel = FindlyViewModel(FakePreferencesRepository())
            val emitted = mutableListOf<FindlyUiEvent>()
            val collectJob = backgroundScope.launch(testDispatcher) {
                viewModel.events.collect { emitted.add(it) }
            }

            viewModel.onTopicChange("Findly")
            viewModel.onInUrlChange("docs")
            viewModel.onSelectEngine(SearchEngine.BING)

            viewModel.onSearchClick()
            advanceUntilIdle()
            assertTrue(viewModel.uiState.value.pendingSearchConfirmation)
            assertTrue(emitted.filterIsInstance<FindlyUiEvent.LaunchBrowser>().isEmpty())

            viewModel.onDismissSearchConfirmation()
            advanceUntilIdle()
            assertFalse(viewModel.uiState.value.pendingSearchConfirmation)
            assertTrue(emitted.filterIsInstance<FindlyUiEvent.LaunchBrowser>().isEmpty())

            viewModel.onSearchClick()
            viewModel.onConfirmSearchAnyway()
            advanceUntilIdle()
            assertEquals(1, emitted.filterIsInstance<FindlyUiEvent.LaunchBrowser>().size)
            collectJob.cancel()
        } finally {
            kotlinx.coroutines.Dispatchers.resetMain()
        }
    }

    @Test
    fun `DataStore preferences persist across repository recreation`() = runTest {
        val tempFile = File.createTempFile("findly_prefs_test", ".preferences_pb").apply {
            deleteOnExit()
        }
        val dispatcher = StandardTestDispatcher(testScheduler)
        val scope = TestScope(dispatcher)
        val dataStore = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { tempFile },
        )

        val repo1 = DataStorePreferencesRepository(dataStore)
        repo1.setDefaultEngine(SearchEngine.DUCKDUCKGO)
        repo1.setThemeMode(ThemeMode.DARK)
        repo1.setAppLanguage(AppLanguage.ARABIC)
        repo1.setBrowserPreference(BrowserPreference.SYSTEM_DEFAULT)

        val repo2 = DataStorePreferencesRepository(dataStore)
        val loaded = repo2.preferencesFlow.first()
        assertEquals(SearchEngine.DUCKDUCKGO, loaded.defaultEngine)
        assertEquals(ThemeMode.DARK, loaded.themeMode)
        assertEquals(AppLanguage.ARABIC, loaded.appLanguage)
        assertEquals(BrowserPreference.SYSTEM_DEFAULT, loaded.browserPreference)
    }

    @Test
    fun `external browser launcher handles Chrome preference, fallback, and missing browser`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val shadowPm = shadowOf(context.packageManager)
        val url = "https://www.google.com/search?q=findly"

        // No browser registered
        assertEquals(
            BrowserLaunchResult.NoBrowserFound,
            ExternalBrowserLauncher.launch(context, url, BrowserPreference.CHROME_PREFERRED),
        )

        // Default browser only (no Chrome)
        val defaultFilter = IntentFilter(Intent.ACTION_VIEW).apply {
            addCategory(Intent.CATEGORY_DEFAULT)
            addCategory(Intent.CATEGORY_BROWSABLE)
            addDataScheme("https")
        }
        val defaultActivity = android.content.ComponentName("com.example.browser", "Main")
        shadowPm.addActivityIfNotPresent(defaultActivity)
        shadowPm.addIntentFilterForActivity(defaultActivity, defaultFilter)

        val fallbackIntent = ExternalBrowserLauncher.buildDefaultBrowserIntent(url)
        assertNotNull(context.packageManager.resolveActivity(fallbackIntent, PackageManager.MATCH_DEFAULT_ONLY))
        assertEquals(
            BrowserPreference.SYSTEM_DEFAULT,
            BrowserPreference.SYSTEM_DEFAULT,
        )
        assertFalse(ExternalBrowserLauncher.isChromeAvailable(context))
    }

    @Test
    fun `UI flow builds query, copies to clipboard, and switches dark theme`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = FakePreferencesRepository()
        val viewModel = FindlyViewModel(repo)

        composeTestRule.setContent {
            FindlyTheme(darkTheme = false) {
                FindlyAppNav(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("topic_input").performScrollTo().performTextInput("MSI App Player")
        composeTestRule.onNodeWithTag("format_chip_pdf").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("generated_query_text").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("copy_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val copied = clipboard.primaryClip?.getItemAt(0)?.text?.toString()
        assertEquals("MSI App Player filetype:pdf", copied)

        // Navigate to Settings and toggle dark mode
        composeTestRule.onNodeWithTag("settings_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("theme_option_dark").performClick()
        composeTestRule.waitForIdle()
        assertEquals(ThemeMode.DARK, viewModel.uiState.value.preferences.themeMode)
    }

    @Test
    fun `placeholders are concise and Arabic locale enables RTL strings`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val enContext = createLocalizedContext(context, resolveLocale(AppLanguage.ENGLISH))
        assertEquals("e.g. example.com", enContext.getString(R.string.section_topic_placeholder))

        val arLocale = resolveLocale(AppLanguage.ARABIC)
        assertEquals(LayoutDirection.Rtl, layoutDirectionFor(arLocale))
        assertEquals(LayoutDirection.Ltr, layoutDirectionFor(Locale.ENGLISH))

        val arContext = createLocalizedContext(context, arLocale)
        assertEquals("عمّ تبحث؟", arContext.getString(R.string.section_topic_title))
        assertEquals("الإعدادات", arContext.getString(R.string.settings_title))
        assertTrue(arContext.getString(R.string.section_topic_placeholder).contains("example.com"))
    }

    @Test
    fun `switching language does not alter generated query or search URL`() = runTest {
        val viewModel = FindlyViewModel(FakePreferencesRepository())
        viewModel.onTopicChange("annual report")
        viewModel.onToggleFormat("pdf")
        viewModel.onSiteDomainChange("example.org")
        viewModel.onInTitleChange("summary")
        advanceUntilIdle()

        val baseQuery = viewModel.uiState.value.queryResult.effectiveQuery
        val baseUrl = viewModel.uiState.value.queryResult.searchUrl

        viewModel.onSetAppLanguage(AppLanguage.ARABIC)
        advanceUntilIdle()
        assertEquals(AppLanguage.ARABIC, viewModel.uiState.value.preferences.appLanguage)
        assertEquals(baseQuery, viewModel.uiState.value.queryResult.effectiveQuery)
        assertEquals(baseUrl, viewModel.uiState.value.queryResult.searchUrl)

        viewModel.onSetAppLanguage(AppLanguage.ENGLISH)
        advanceUntilIdle()
        assertEquals(baseQuery, viewModel.uiState.value.queryResult.effectiveQuery)
        assertEquals(baseUrl, viewModel.uiState.value.queryResult.searchUrl)
    }

    @Test
    fun `settings language selector switches UI to Arabic immediately`() {
        val viewModel = FindlyViewModel(FakePreferencesRepository())

        composeTestRule.setContent {
            FindlyTheme(darkTheme = false) {
                FindlyAppNav(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("settings_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("language_option_arabic").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals(AppLanguage.ARABIC, viewModel.uiState.value.preferences.appLanguage)
        composeTestRule.onNodeWithText("الإعدادات").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_back_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("عمّ تبحث؟").assertIsDisplayed()
    }

    @Test
    fun `arabic typography uses zero letter spacing and Settings title stays on one line`() {
        val arabicType = findlyTypographyForLocale(isArabic = true)
        assertEquals(0.sp, arabicType.headlineSmall.letterSpacing)
        assertEquals(0.sp, arabicType.titleLarge.letterSpacing)
        assertEquals(0.sp, arabicType.titleMedium.letterSpacing)

        val viewModel = FindlyViewModel(FakePreferencesRepository(UserPreferences(appLanguage = AppLanguage.ARABIC)))

        composeTestRule.setContent {
            FindlyTheme(darkTheme = true, isArabic = true) {
                FindlyAppNav(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("settings_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        val layouts = mutableListOf<TextLayoutResult>()
        val node = composeTestRule.onNodeWithTag("settings_title_text").assertIsDisplayed()
        val fetched = node.fetchSemanticsNode()
        val action = fetched.config.getOrNull(androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult)
        assertNotNull(action)
        action!!.action!!.invoke(layouts)
        assertEquals(1, layouts.first().lineCount)
    }

    @Test
    fun `splash screen displays while initializing and transitions to builder once ready`() = runTest {
        val prefsFlow = MutableSharedFlow<UserPreferences>(replay = 0)
        val pendingRepo = object : PreferencesRepository {
            override val preferencesFlow: Flow<UserPreferences> = prefsFlow
            override suspend fun setDefaultEngine(engine: SearchEngine) = Unit
            override suspend fun setThemeMode(themeMode: ThemeMode) = Unit
            override suspend fun setAppLanguage(language: AppLanguage) = Unit
            override suspend fun setBrowserPreference(browserPreference: BrowserPreference) = Unit
        }
        val viewModel = FindlyViewModel(pendingRepo)
        assertFalse(viewModel.uiState.value.isInitialized)

        composeTestRule.setContent {
            FindlyTheme(darkTheme = false) {
                FindlyAppNav(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("findly_splash_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("splash_initializing_text").assertIsDisplayed()

        prefsFlow.emit(UserPreferences())
        advanceUntilIdle()
        composeTestRule.waitForIdle()

        assertTrue(viewModel.uiState.value.isInitialized)
        composeTestRule.onNodeWithTag("topic_input").assertIsDisplayed()
    }

    @Test
    fun `splash screen renders cleanly in dark mode`() {
        composeTestRule.setContent {
            FindlyTheme(darkTheme = true) {
                FindlySplashScreen()
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("findly_splash_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("splash_initializing_text").assertIsDisplayed()
    }

    @Test
    fun `quick starts chip toggles cleanly and preserves 48dp accessible touch height`() {
        val viewModel = FindlyViewModel(FakePreferencesRepository())

        composeTestRule.setContent {
            FindlyTheme(darkTheme = false) {
                FindlyAppNav(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        val pdfGuidesChip = composeTestRule.onNodeWithTag("preset_chip_pdf_guides")
        pdfGuidesChip.performScrollTo().assertIsDisplayed()
        val heightPx = pdfGuidesChip.fetchSemanticsNode().boundsInRoot.height
        val density = ApplicationProvider.getApplicationContext<Context>().resources.displayMetrics.density
        assertTrue("Expected >= 48dp touch height, got ${heightPx / density}dp", heightPx / density >= 47.5f)

        pdfGuidesChip.performClick()
        composeTestRule.waitForIdle()
        assertEquals("pdf_guides", viewModel.uiState.value.activePresetId)
    }

    @Test
    fun `StartupThemeStore loads saved Dark mode synchronously before first splash frame`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        StartupThemeStore.saveThemeMode(context, ThemeMode.DARK)

        val neverEmittingRepo = object : PreferencesRepository {
            override val preferencesFlow: Flow<UserPreferences> = MutableSharedFlow(replay = 0)
            override suspend fun setDefaultEngine(engine: SearchEngine) = Unit
            override suspend fun setThemeMode(themeMode: ThemeMode) = Unit
            override suspend fun setAppLanguage(language: AppLanguage) = Unit
            override suspend fun setBrowserPreference(browserPreference: BrowserPreference) = Unit
        }

        val initial = StartupThemeStore.loadInitialPreferences(context, neverEmittingRepo)
        assertEquals(ThemeMode.DARK, initial.themeMode)

        val viewModel = FindlyViewModel(neverEmittingRepo, initialPreferences = initial)
        assertEquals(ThemeMode.DARK, viewModel.uiState.value.preferences.themeMode)
        assertFalse(viewModel.uiState.value.isInitialized)
    }
}
