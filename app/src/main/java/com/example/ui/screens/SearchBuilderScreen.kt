package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.OmittedFilter
import com.example.ui.BuilderUiState
import com.example.ui.FindlyViewModel
import com.example.ui.components.AdvancedFiltersCard
import com.example.ui.components.CoreFiltersCard
import com.example.ui.components.FileFormatsCard
import com.example.ui.components.FindlyDatePickerDialog
import com.example.ui.components.QueryPreviewCard
import com.example.ui.components.TopicAndPresetsCard
import com.example.ui.localizedOmittedLabel
import com.example.ui.localizedOmittedReason
import com.example.ui.theme.FindlyBrandIconForeground
import com.example.ui.theme.FindlyBrandIndigo
import com.example.ui.theme.FindlyThemeTokens

private enum class ActiveDatePicker { AFTER, BEFORE }

@Composable
fun SearchBuilderScreen(
    state: BuilderUiState,
    viewModel: FindlyViewModel,
    snackbarHostState: SnackbarHostState,
    onOpenSettings: () -> Unit,
) {
    var activeDatePicker by remember { mutableStateOf<ActiveDatePicker?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState)
        },
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            val isWideLayout = maxWidth >= 840.dp

            if (isWideLayout) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1.15f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        FindlyHeader(onOpenSettings = onOpenSettings)
                        FilterCardsColumn(
                            state = state,
                            viewModel = viewModel,
                            onPickAfterDate = { activeDatePicker = ActiveDatePicker.AFTER },
                            onPickBeforeDate = { activeDatePicker = ActiveDatePicker.BEFORE },
                        )
                        Spacer(Modifier.height(20.dp))
                    }

                    Column(
                        modifier = Modifier
                            .weight(0.85f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Spacer(Modifier.height(4.dp))
                        QueryPreviewCard(
                            state = state,
                            onSelectEngine = viewModel::onSelectEngine,
                            onStartEdit = viewModel::onStartManualEdit,
                            onManualQueryChange = viewModel::onManualQueryChange,
                            onFinishEdit = viewModel::onFinishManualEdit,
                            onRestoreAuto = viewModel::onRestoreAutoGenerated,
                            onCopy = viewModel::onCopyClick,
                            onReset = viewModel::onResetClick,
                            onSearch = viewModel::onSearchClick,
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    FindlyHeader(onOpenSettings = onOpenSettings)
                    FilterCardsColumn(
                        state = state,
                        viewModel = viewModel,
                        onPickAfterDate = { activeDatePicker = ActiveDatePicker.AFTER },
                        onPickBeforeDate = { activeDatePicker = ActiveDatePicker.BEFORE },
                    )
                    QueryPreviewCard(
                        state = state,
                        onSelectEngine = viewModel::onSelectEngine,
                        onStartEdit = viewModel::onStartManualEdit,
                        onManualQueryChange = viewModel::onManualQueryChange,
                        onFinishEdit = viewModel::onFinishManualEdit,
                        onRestoreAuto = viewModel::onRestoreAutoGenerated,
                        onCopy = viewModel::onCopyClick,
                        onReset = viewModel::onResetClick,
                        onSearch = viewModel::onSearchClick,
                    )
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }

    // Native Material 3 DatePicker dialog
    when (activeDatePicker) {
        ActiveDatePicker.AFTER -> {
            FindlyDatePickerDialog(
                initialDate = state.criteria.afterDate,
                onConfirm = {
                    viewModel.onAfterDateChange(it)
                    activeDatePicker = null
                },
                onDismiss = { activeDatePicker = null },
            )
        }
        ActiveDatePicker.BEFORE -> {
            FindlyDatePickerDialog(
                initialDate = state.criteria.beforeDate,
                onConfirm = {
                    viewModel.onBeforeDateChange(it)
                    activeDatePicker = null
                },
                onDismiss = { activeDatePicker = null },
            )
        }
        null -> Unit
    }

    // Mandatory confirmation dialog when unsupported filters are omitted
    if (state.pendingSearchConfirmation) {
        UnsupportedFiltersConfirmDialog(
            engineName = state.activeEngine.displayName,
            omittedFilters = state.queryResult.omittedFilters,
            onDismiss = viewModel::onDismissSearchConfirmation,
            onSearchAnyway = viewModel::onConfirmSearchAnyway,
        )
    }
}

@Composable
private fun FindlyHeader(onOpenSettings: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(FindlyBrandIndigo),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_findly_logo),
                    contentDescription = stringResource(R.string.cd_findly_logo),
                    tint = FindlyBrandIconForeground,
                    modifier = Modifier.size(26.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.app_tagline),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        val extColors = FindlyThemeTokens.colors
        Surface(
            modifier = Modifier.then(
                if (extColors.cardElevation > 0.dp) {
                    Modifier.shadow(
                        elevation = extColors.cardElevation,
                        shape = RoundedCornerShape(14.dp),
                        ambientColor = Color.Black.copy(alpha = 0.08f),
                        spotColor = Color.Black.copy(alpha = 0.06f),
                    )
                } else {
                    Modifier
                }
            ),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, extColors.cardBorder),
        ) {
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("settings_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = stringResource(R.string.cd_open_settings),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun FilterCardsColumn(
    state: BuilderUiState,
    viewModel: FindlyViewModel,
    onPickAfterDate: () -> Unit,
    onPickBeforeDate: () -> Unit,
) {
    TopicAndPresetsCard(
        state = state,
        onTopicChange = viewModel::onTopicChange,
        onTogglePreset = viewModel::onTogglePreset,
    )
    FileFormatsCard(
        state = state,
        onToggleFormat = viewModel::onToggleFormat,
        onCustomExtensionInputChange = viewModel::onCustomExtensionInputChange,
        onAddCustomExtension = viewModel::onAddCustomExtension,
        onRemoveCustomExtension = viewModel::onRemoveCustomExtension,
    )
    CoreFiltersCard(
        state = state,
        onSiteDomainChange = viewModel::onSiteDomainChange,
        onExactPhraseChange = viewModel::onExactPhraseChange,
        onExcludedTermsChange = viewModel::onExcludedTermsChange,
    )
    AdvancedFiltersCard(
        state = state,
        onToggleExpanded = viewModel::onToggleAdvancedExpanded,
        onInTitleChange = viewModel::onInTitleChange,
        onInUrlChange = viewModel::onInUrlChange,
        onInTextChange = viewModel::onInTextChange,
        onAlternativeTermsChange = viewModel::onAlternativeTermsChange,
        onPickAfterDate = onPickAfterDate,
        onClearAfterDate = { viewModel.onAfterDateChange(null) },
        onPickBeforeDate = onPickBeforeDate,
        onClearBeforeDate = { viewModel.onBeforeDateChange(null) },
    )
}

@Composable
private fun UnsupportedFiltersConfirmDialog(
    engineName: String,
    omittedFilters: List<OmittedFilter>,
    onDismiss: () -> Unit,
    onSearchAnyway: () -> Unit,
) {
    val extColors = FindlyThemeTokens.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = extColors.onWarningContainer,
            )
        },
        title = {
            Text(
                text = stringResource(R.string.confirm_omitted_title),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.confirm_omitted_body, engineName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(extColors.warningContainer)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    omittedFilters.forEach { item ->
                        Column {
                            Text(
                                text = "${localizedOmittedLabel(item)}: \u2066${item.valueSummary}\u2069",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = extColors.onWarningContainer,
                            )
                            Text(
                                text = localizedOmittedReason(item),
                                style = MaterialTheme.typography.bodySmall,
                                color = extColors.onWarningContainer.copy(alpha = 0.9f),
                            )
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_cancel_button"),
            ) {
                Text(text = stringResource(R.string.action_cancel))
            }
        },
        confirmButton = {
            Button(
                onClick = onSearchAnyway,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_search_anyway_button"),
            ) {
                Text(text = stringResource(R.string.action_search_anyway))
            }
        },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.testTag("unsupported_filters_dialog"),
    )
}
