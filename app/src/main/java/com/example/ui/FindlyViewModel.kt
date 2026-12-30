package com.example.ui

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.PreferencesRepository
import com.example.domain.AppLanguage
import com.example.domain.BrowserPreference
import com.example.domain.InputValidators
import com.example.domain.PresetCatalog
import com.example.domain.QueryBuildResult
import com.example.domain.SearchCriteria
import com.example.domain.SearchEngine
import com.example.domain.SearchPreset
import com.example.domain.SearchQueryBuilder
import com.example.domain.ThemeMode
import com.example.domain.UserPreferences
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class BuilderUiState(
    val criteria: SearchCriteria = SearchCriteria(),
    val activeEngine: SearchEngine = SearchEngine.GOOGLE,
    val activePresetId: String? = null,
    val customExtensionInput: String = "",
    val customExtensionError: String? = null,
    val advancedExpanded: Boolean = false,
    val isEditingManualQuery: Boolean = false,
    val manualQueryOverride: String? = null,
    val manualEditEngine: SearchEngine? = null,
    val showEmptyQueryError: Boolean = false,
    val pendingSearchConfirmation: Boolean = false,
    val preferences: UserPreferences = UserPreferences(),
    val isInitialized: Boolean = false,
    val queryResult: QueryBuildResult = SearchQueryBuilder.build(SearchCriteria(), SearchEngine.GOOGLE),
) {
    /**
     * True when the user manually edited the query under one engine and then
     * switched to a different engine — warns that manual syntax is not auto-adapted.
     */
    val showManualEngineSwitchWarning: Boolean
        get() = manualQueryOverride != null &&
            manualEditEngine != null &&
            manualEditEngine != activeEngine
}

sealed interface FindlyUiEvent {
    data class CopyQuery(val query: String) : FindlyUiEvent
    data class LaunchBrowser(val url: String, val browserPreference: BrowserPreference) : FindlyUiEvent
    data class ShowMessage(val message: String) : FindlyUiEvent
    data class ShowMessageRes(@StringRes val resId: Int) : FindlyUiEvent
}

class FindlyViewModel(
    private val preferencesRepository: PreferencesRepository,
    initialPreferences: UserPreferences = UserPreferences(),
    private val onPreferencesSynced: (UserPreferences) -> Unit = {},
    private val onThemeModeSaved: (ThemeMode) -> Unit = {},
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        BuilderUiState(
            activeEngine = initialPreferences.defaultEngine,
            preferences = initialPreferences,
            queryResult = SearchQueryBuilder.build(SearchCriteria(), initialPreferences.defaultEngine),
        )
    )
    val uiState: StateFlow<BuilderUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<FindlyUiEvent>()
    val events: SharedFlow<FindlyUiEvent> = _events.asSharedFlow()

    private var appliedInitialDefaultEngine = false

    init {
        viewModelScope.launch {
            preferencesRepository.preferencesFlow.collect { prefs ->
                onPreferencesSynced(prefs)
                _uiState.update { current ->
                    val nextEngine = if (!appliedInitialDefaultEngine) {
                        appliedInitialDefaultEngine = true
                        prefs.defaultEngine
                    } else {
                        current.activeEngine
                    }
                    current.copy(
                        preferences = prefs,
                        isInitialized = true,
                        activeEngine = nextEngine,
                        queryResult = SearchQueryBuilder.build(
                            criteria = current.criteria,
                            engine = nextEngine,
                            manualQueryOverride = current.manualQueryOverride,
                        ),
                    )
                }
            }
        }
    }

    private fun updateState(transform: (BuilderUiState) -> BuilderUiState) {
        _uiState.update { current ->
            val updated = transform(current)
            updated.copy(
                queryResult = SearchQueryBuilder.build(
                    criteria = updated.criteria,
                    engine = updated.activeEngine,
                    manualQueryOverride = updated.manualQueryOverride,
                ),
            )
        }
    }

    fun onTopicChange(value: String) {
        updateState {
            it.copy(
                criteria = it.criteria.copy(topic = value),
                showEmptyQueryError = false,
            )
        }
    }

    fun onTogglePreset(preset: SearchPreset) {
        updateState { state ->
            val isSamePreset = state.activePresetId == preset.id
            val nextFormats = if (isSamePreset) emptySet() else preset.formats
            state.copy(
                activePresetId = if (isSamePreset) null else preset.id,
                criteria = state.criteria.copy(selectedFormats = nextFormats),
                showEmptyQueryError = false,
            )
        }
    }

    fun onToggleFormat(extension: String) {
        val ext = extension.lowercase()
        updateState { state ->
            val current = state.criteria.selectedFormats
            val updated = if (ext in current) current - ext else current + ext
            val matchingPreset = PresetCatalog.presets.firstOrNull { it.formats == updated }?.id
            state.copy(
                activePresetId = matchingPreset,
                criteria = state.criteria.copy(selectedFormats = updated),
                showEmptyQueryError = false,
            )
        }
    }

    fun onCustomExtensionInputChange(value: String) {
        _uiState.update {
            it.copy(
                customExtensionInput = value,
                customExtensionError = null,
            )
        }
    }

    fun onAddCustomExtension() {
        val raw = _uiState.value.customExtensionInput
        val sanitized = InputValidators.sanitizeExtension(raw)
        if (sanitized == null) {
            _uiState.update {
                it.copy(customExtensionError = "Use 1 to 10 letters or numbers (for example: pdf, epub).")
            }
            return
        }

        val builtInExtensions = PresetCatalog.allFormats.map { it.extension }.toSet()
        updateState { state ->
            if (sanitized in builtInExtensions) {
                val updatedBuiltIns = state.criteria.selectedFormats + sanitized
                state.copy(
                    criteria = state.criteria.copy(selectedFormats = updatedBuiltIns),
                    customExtensionInput = "",
                    customExtensionError = null,
                    showEmptyQueryError = false,
                )
            } else {
                val updatedCustom = state.criteria.customFormats + sanitized
                state.copy(
                    criteria = state.criteria.copy(customFormats = updatedCustom),
                    customExtensionInput = "",
                    customExtensionError = null,
                    showEmptyQueryError = false,
                )
            }
        }
    }

    fun onRemoveCustomExtension(extension: String) {
        val ext = extension.lowercase()
        updateState { state ->
            state.copy(criteria = state.criteria.copy(customFormats = state.criteria.customFormats - ext))
        }
    }

    fun onSiteDomainChange(value: String) {
        updateState {
            it.copy(
                criteria = it.criteria.copy(siteDomain = value),
                showEmptyQueryError = false,
            )
        }
    }

    fun onExactPhraseChange(value: String) {
        updateState {
            it.copy(
                criteria = it.criteria.copy(exactPhrase = value),
                showEmptyQueryError = false,
            )
        }
    }

    fun onExcludedTermsChange(value: String) {
        updateState {
            it.copy(
                criteria = it.criteria.copy(excludedTerms = value),
                showEmptyQueryError = false,
            )
        }
    }

    fun onToggleAdvancedExpanded() {
        _uiState.update { it.copy(advancedExpanded = !it.advancedExpanded) }
    }

    fun onInTitleChange(value: String) {
        updateState { it.copy(criteria = it.criteria.copy(inTitle = value), showEmptyQueryError = false) }
    }

    fun onInUrlChange(value: String) {
        updateState { it.copy(criteria = it.criteria.copy(inUrl = value), showEmptyQueryError = false) }
    }

    fun onInTextChange(value: String) {
        updateState { it.copy(criteria = it.criteria.copy(inText = value), showEmptyQueryError = false) }
    }

    fun onAlternativeTermsChange(value: String) {
        updateState { it.copy(criteria = it.criteria.copy(alternativeTerms = value), showEmptyQueryError = false) }
    }

    fun onAfterDateChange(date: LocalDate?) {
        updateState { it.copy(criteria = it.criteria.copy(afterDate = date), showEmptyQueryError = false) }
    }

    fun onBeforeDateChange(date: LocalDate?) {
        updateState { it.copy(criteria = it.criteria.copy(beforeDate = date), showEmptyQueryError = false) }
    }

    /**
     * Switches the active engine without losing any form fields or manual edits.
     * If a manual edit is active, manualQueryOverride is preserved verbatim and
     * showManualEngineSwitchWarning becomes true whenever activeEngine != manualEditEngine.
     */
    fun onSelectEngine(engine: SearchEngine) {
        updateState { state ->
            state.copy(
                activeEngine = engine,
                pendingSearchConfirmation = false,
            )
        }
    }

    fun onStartManualEdit() {
        _uiState.update { state ->
            val seed = state.manualQueryOverride ?: state.queryResult.autoGeneratedQuery
            state.copy(
                isEditingManualQuery = true,
                manualQueryOverride = seed,
                manualEditEngine = state.manualEditEngine ?: state.activeEngine,
                queryResult = SearchQueryBuilder.build(
                    criteria = state.criteria,
                    engine = state.activeEngine,
                    manualQueryOverride = seed,
                ),
            )
        }
    }

    fun onManualQueryChange(value: String) {
        updateState { state ->
            state.copy(
                manualQueryOverride = value,
                manualEditEngine = state.manualEditEngine ?: state.activeEngine,
                showEmptyQueryError = false,
            )
        }
    }

    fun onFinishManualEdit() {
        _uiState.update { state ->
            val cleaned = state.manualQueryOverride?.trim().orEmpty()
            val finalOverride = cleaned.ifEmpty { null }
            val nextEditEngine = if (finalOverride != null) {
                state.manualEditEngine ?: state.activeEngine
            } else {
                null
            }
            state.copy(
                isEditingManualQuery = false,
                manualQueryOverride = finalOverride,
                manualEditEngine = nextEditEngine,
                queryResult = SearchQueryBuilder.build(
                    criteria = state.criteria,
                    engine = state.activeEngine,
                    manualQueryOverride = finalOverride,
                ),
            )
        }
    }

    fun onRestoreAutoGenerated() {
        updateState { state ->
            state.copy(
                isEditingManualQuery = false,
                manualQueryOverride = null,
                manualEditEngine = null,
            )
        }
    }

    fun onCopyClick() {
        val query = _uiState.value.queryResult.effectiveQuery
        if (query.isBlank()) {
            _uiState.update { it.copy(showEmptyQueryError = true) }
            return
        }
        viewModelScope.launch {
            _events.emit(FindlyUiEvent.CopyQuery(query))
        }
    }

    fun onResetClick() {
        updateState { state ->
            state.copy(
                criteria = SearchCriteria(),
                activePresetId = null,
                customExtensionInput = "",
                customExtensionError = null,
                isEditingManualQuery = false,
                manualQueryOverride = null,
                manualEditEngine = null,
                showEmptyQueryError = false,
                pendingSearchConfirmation = false,
            )
        }
        viewModelScope.launch {
            _events.emit(FindlyUiEvent.ShowMessageRes(R.string.msg_reset))
        }
    }

    fun onSearchClick() {
        val state = _uiState.value
        val result = state.queryResult

        if (result.effectiveQuery.isBlank()) {
            _uiState.update { it.copy(showEmptyQueryError = true) }
            return
        }
        if (!result.isManualOverride && (result.domainError != null || result.dateError != null)) {
            viewModelScope.launch {
                val resId = if (result.domainError != null) {
                    R.string.error_invalid_domain
                } else {
                    R.string.error_date_order
                }
                _events.emit(FindlyUiEvent.ShowMessageRes(resId))
            }
            return
        }

        // Never silently launch a reduced query when selected filters are unsupported & omitted.
        if (!result.isManualOverride && result.omittedFilters.isNotEmpty()) {
            _uiState.update { it.copy(pendingSearchConfirmation = true) }
            return
        }

        launchExternalSearch(result.searchUrl, state.preferences.browserPreference)
    }

    fun onDismissSearchConfirmation() {
        _uiState.update { it.copy(pendingSearchConfirmation = false) }
    }

    fun onConfirmSearchAnyway() {
        val state = _uiState.value
        _uiState.update { it.copy(pendingSearchConfirmation = false) }
        val url = state.queryResult.searchUrl
        if (url.isNotBlank()) {
            launchExternalSearch(url, state.preferences.browserPreference)
        }
    }

    private fun launchExternalSearch(url: String, browserPreference: BrowserPreference) {
        viewModelScope.launch {
            _events.emit(FindlyUiEvent.LaunchBrowser(url, browserPreference))
        }
    }

    fun onSetDefaultEngine(engine: SearchEngine) {
        viewModelScope.launch {
            preferencesRepository.setDefaultEngine(engine)
        }
    }

    fun onSetThemeMode(themeMode: ThemeMode) {
        onThemeModeSaved(themeMode)
        viewModelScope.launch {
            preferencesRepository.setThemeMode(themeMode)
        }
    }

    fun onSetBrowserPreference(browserPreference: BrowserPreference) {
        viewModelScope.launch {
            preferencesRepository.setBrowserPreference(browserPreference)
        }
    }

    fun onSetAppLanguage(language: AppLanguage) {
        viewModelScope.launch {
            preferencesRepository.setAppLanguage(language)
        }
    }

    class Factory(
        private val preferencesRepository: PreferencesRepository,
        private val initialPreferences: UserPreferences = UserPreferences(),
        private val onPreferencesSynced: (UserPreferences) -> Unit = {},
        private val onThemeModeSaved: (ThemeMode) -> Unit = {},
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(FindlyViewModel::class.java)) {
                return FindlyViewModel(
                    preferencesRepository = preferencesRepository,
                    initialPreferences = initialPreferences,
                    onPreferencesSynced = onPreferencesSynced,
                    onThemeModeSaved = onThemeModeSaved,
                ) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
