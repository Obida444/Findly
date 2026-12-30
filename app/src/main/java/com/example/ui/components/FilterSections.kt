package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AltRoute
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.FileFormatCategory
import com.example.domain.PresetCatalog
import com.example.domain.SearchEngine
import com.example.domain.SearchPreset
import com.example.ui.BuilderUiState
import com.example.ui.LocalReducedMotion
import com.example.ui.localizedPresetLabel
import com.example.ui.theme.FindlyThemeTokens
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@Composable
fun TopicAndPresetsCard(
    state: BuilderUiState,
    onTopicChange: (String) -> Unit,
    onTogglePreset: (SearchPreset) -> Unit,
) {
    SectionCard {
        Text(
            text = stringResource(R.string.section_topic_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        FindlyTextField(
            value = state.criteria.topic,
            onValueChange = onTopicChange,
            placeholder = stringResource(R.string.section_topic_placeholder),
            leadingIcon = Icons.Rounded.Search,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            testTag = "topic_input",
        )

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.section_presets_label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PresetCatalog.presets.forEach { preset ->
                    FindlySelectableChip(
                        label = localizedPresetLabel(preset.id),
                        selected = state.activePresetId == preset.id,
                        onClick = { onTogglePreset(preset) },
                        leadingIcon = Icons.Rounded.AutoAwesome,
                        testTag = "preset_chip_${preset.id}",
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FileFormatsCard(
    state: BuilderUiState,
    onToggleFormat: (String) -> Unit,
    onCustomExtensionInputChange: (String) -> Unit,
    onAddCustomExtension: () -> Unit,
    onRemoveCustomExtension: (String) -> Unit,
) {
    SectionCard {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.section_formats_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                val count = state.criteria.allFormats.size
                if (count > 0) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.formats_selected_count, count),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }
            Text(
                text = stringResource(R.string.section_formats_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        val categoryLabels = mapOf(
            FileFormatCategory.DOCUMENTS to R.string.format_group_documents,
            FileFormatCategory.DATA_SLIDES to R.string.format_group_data_slides,
            FileFormatCategory.APPS_ARCHIVES to R.string.format_group_apps_archives,
            FileFormatCategory.MEDIA to R.string.format_group_media,
        )

        FileFormatCategory.entries.forEachIndexed { index, category ->
            if (index > 0) {
                HorizontalDivider(
                    thickness = 1.dp,
                    color = FindlyThemeTokens.colors.divider,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(categoryLabels.getValue(category)),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    PresetCatalog.formatsByCategory[category].orEmpty().forEach { option ->
                        FindlySelectableChip(
                            label = option.label,
                            selected = option.extension in state.criteria.selectedFormats,
                            onClick = { onToggleFormat(option.extension) },
                            testTag = "format_chip_${option.extension}",
                        )
                    }
                }
            }
        }

        val reducedMotion = LocalReducedMotion.current
        val animDuration = if (reducedMotion) 0 else 200

        // Custom extensions list (removable chips)
        AnimatedVisibility(
            visible = state.criteria.customFormats.isNotEmpty(),
            enter = expandVertically(tween(animDuration, easing = FastOutSlowInEasing)) + fadeIn(tween(animDuration)),
            exit = shrinkVertically(tween(animDuration, easing = FastOutSlowInEasing)) + fadeOut(tween(animDuration)),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                HorizontalDivider(
                    thickness = 1.dp,
                    color = FindlyThemeTokens.colors.divider,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    state.criteria.customFormats.forEach { ext ->
                        FindlySelectableChip(
                            label = ".${ext.uppercase()}",
                            selected = true,
                            isCustomRemovable = true,
                            onClick = { onRemoveCustomExtension(ext) },
                            testTag = "custom_format_chip_$ext",
                        )
                    }
                }
            }
        }

        HorizontalDivider(
            thickness = 1.dp,
            color = FindlyThemeTokens.colors.divider,
        )

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.custom_extension_label),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FindlyTextField(
                    value = state.customExtensionInput,
                    onValueChange = onCustomExtensionInputChange,
                    placeholder = stringResource(R.string.custom_extension_placeholder),
                    errorText = if (state.customExtensionError != null) {
                        stringResource(R.string.error_invalid_extension)
                    } else {
                        null
                    },
                    forceLtr = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onAddCustomExtension() }),
                    modifier = Modifier.weight(1f),
                    testTag = "custom_extension_input",
                )
                Button(
                    onClick = onAddCustomExtension,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(56.dp)
                        .testTag("custom_extension_add_button"),
                    border = BorderStroke(
                        1.dp,
                        FindlyThemeTokens.colors.primaryContainerBorder,
                    ),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.custom_extension_add),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
fun CoreFiltersCard(
    state: BuilderUiState,
    onSiteDomainChange: (String) -> Unit,
    onExactPhraseChange: (String) -> Unit,
    onExcludedTermsChange: (String) -> Unit,
) {
    SectionCard {
        // Website filter
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = stringResource(R.string.section_website_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            FindlyTextField(
                value = state.criteria.siteDomain,
                onValueChange = onSiteDomainChange,
                placeholder = stringResource(R.string.section_website_placeholder),
                helperText = stringResource(R.string.section_website_subtitle),
                errorText = if (state.queryResult.domainError != null) {
                    stringResource(R.string.error_invalid_domain)
                } else {
                    null
                },
                forceLtr = true,
                leadingIcon = Icons.Rounded.Language,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Next,
                ),
                testTag = "site_input",
            )
        }

        HorizontalDivider(thickness = 1.dp, color = FindlyThemeTokens.colors.divider)

        // Exact phrase
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = stringResource(R.string.section_exact_phrase_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            FindlyTextField(
                value = state.criteria.exactPhrase,
                onValueChange = onExactPhraseChange,
                placeholder = stringResource(R.string.section_exact_phrase_placeholder),
                helperText = stringResource(R.string.section_exact_phrase_subtitle),
                leadingIcon = Icons.Rounded.FormatQuote,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                testTag = "exact_phrase_input",
            )
        }

        HorizontalDivider(thickness = 1.dp, color = FindlyThemeTokens.colors.divider)

        // Exclude words
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = stringResource(R.string.section_exclude_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            FindlyTextField(
                value = state.criteria.excludedTerms,
                onValueChange = onExcludedTermsChange,
                placeholder = stringResource(R.string.section_exclude_placeholder),
                helperText = stringResource(R.string.section_exclude_subtitle),
                leadingIcon = Icons.Rounded.Block,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                testTag = "exclude_input",
            )
        }
    }
}

@Composable
fun AdvancedFiltersCard(
    state: BuilderUiState,
    onToggleExpanded: () -> Unit,
    onInTitleChange: (String) -> Unit,
    onInUrlChange: (String) -> Unit,
    onInTextChange: (String) -> Unit,
    onAlternativeTermsChange: (String) -> Unit,
    onPickAfterDate: () -> Unit,
    onClearAfterDate: () -> Unit,
    onPickBeforeDate: () -> Unit,
    onClearBeforeDate: () -> Unit,
) {
    val reducedMotion = LocalReducedMotion.current
    val animDuration = if (reducedMotion) 0 else 220
    val chevronRotation by animateFloatAsState(
        targetValue = if (state.advancedExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = animDuration, easing = FastOutSlowInEasing),
        label = "chevronRotation",
    )
    val activeAdvancedCount = listOf(
        state.criteria.inTitle.isNotBlank(),
        state.criteria.inUrl.isNotBlank(),
        state.criteria.inText.isNotBlank(),
        state.criteria.alternativeTerms.isNotBlank(),
        state.criteria.afterDate != null,
        state.criteria.beforeDate != null,
    ).count { it }

    SectionCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onToggleExpanded)
                .testTag("advanced_filters_toggle"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.section_advanced_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (activeAdvancedCount > 0) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.colorScheme.secondaryContainer)
                                    .padding(horizontal = 6.dp, vertical = 1.dp),
                            ) {
                                Text(
                                    text = "$activeAdvancedCount",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                        }
                    }
                    Text(
                        text = stringResource(R.string.section_advanced_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Icon(
                imageVector = Icons.Rounded.ExpandMore,
                contentDescription = stringResource(R.string.cd_toggle_advanced),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(24.dp)
                    .rotate(chevronRotation),
            )
        }

        AnimatedVisibility(
            visible = state.advancedExpanded,
            enter = expandVertically(tween(animDuration, easing = FastOutSlowInEasing)) + fadeIn(tween(animDuration)),
            exit = shrinkVertically(tween(animDuration, easing = FastOutSlowInEasing)) + fadeOut(tween(animDuration)),
        ) {
            Column(
                modifier = Modifier.padding(top = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                HorizontalDivider(thickness = 1.dp, color = FindlyThemeTokens.colors.divider)

                AdvancedInputRow(
                    title = stringResource(R.string.adv_intitle_label),
                    helper = stringResource(R.string.adv_intitle_helper),
                    placeholder = stringResource(R.string.adv_intitle_placeholder),
                    value = state.criteria.inTitle,
                    onValueChange = onInTitleChange,
                    icon = Icons.Rounded.Title,
                    testTag = "intitle_input",
                )

                AdvancedInputRow(
                    title = stringResource(R.string.adv_inurl_label),
                    helper = stringResource(R.string.adv_inurl_helper),
                    placeholder = stringResource(R.string.adv_inurl_placeholder),
                    value = state.criteria.inUrl,
                    onValueChange = onInUrlChange,
                    icon = Icons.Rounded.Link,
                    testTag = "inurl_input",
                )

                AdvancedInputRow(
                    title = stringResource(R.string.adv_intext_label),
                    helper = stringResource(R.string.adv_intext_helper),
                    placeholder = stringResource(R.string.adv_intext_placeholder),
                    value = state.criteria.inText,
                    onValueChange = onInTextChange,
                    icon = Icons.Rounded.Description,
                    testTag = "intext_input",
                )

                AdvancedInputRow(
                    title = stringResource(R.string.adv_or_label),
                    helper = stringResource(R.string.adv_or_helper),
                    placeholder = stringResource(R.string.adv_or_placeholder),
                    value = state.criteria.alternativeTerms,
                    onValueChange = onAlternativeTermsChange,
                    icon = Icons.Rounded.AltRoute,
                    testTag = "or_terms_input",
                )

                HorizontalDivider(thickness = 1.dp, color = FindlyThemeTokens.colors.divider)

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.adv_date_label),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.adv_date_helper),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        DateSelectorField(
                            label = stringResource(R.string.adv_after_date),
                            date = state.criteria.afterDate,
                            onClick = onPickAfterDate,
                            onClear = onClearAfterDate,
                            modifier = Modifier.weight(1f),
                            testTag = "after_date_button",
                        )
                        DateSelectorField(
                            label = stringResource(R.string.adv_before_date),
                            date = state.criteria.beforeDate,
                            onClick = onPickBeforeDate,
                            onClear = onClearBeforeDate,
                            modifier = Modifier.weight(1f),
                            testTag = "before_date_button",
                        )
                    }

                    if (state.queryResult.dateError != null) {
                        Text(
                            text = stringResource(R.string.error_date_order),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.testTag("date_error_text"),
                        )
                    }

                    if (state.activeEngine != SearchEngine.GOOGLE) {
                        Text(
                            text = stringResource(
                                R.string.adv_date_manual_hint,
                                state.activeEngine.displayName,
                            ),
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 16.5.sp),
                            color = FindlyThemeTokens.colors.onWarningContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(FindlyThemeTokens.colors.warningContainer)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdvancedInputRow(
    title: String,
    helper: String,
    placeholder: String,
    value: String,
    onValueChange: (String) -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    testTag: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        FindlyTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = placeholder,
            helperText = helper,
            leadingIcon = icon,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            testTag = testTag,
        )
    }
}

@Composable
private fun DateSelectorField(
    label: String,
    date: LocalDate?,
    onClick: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String,
) {
    val extColors = FindlyThemeTokens.colors
    val formatted = date?.format(DateTimeFormatter.ISO_LOCAL_DATE)
        ?: stringResource(R.string.adv_pick_date)

    Row(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(extColors.inputBackground)
            .border(
                1.dp,
                if (date != null) MaterialTheme.colorScheme.primary else extColors.inputBorder,
                RoundedCornerShape(12.dp),
            )
            .clickable(onClick = onClick)
            .testTag(testTag)
            .padding(start = 10.dp, end = if (date != null) 0.dp else 10.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.weight(1f),
        ) {
            Icon(
                imageVector = Icons.Rounded.CalendarToday,
                contentDescription = null,
                tint = if (date != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (date != null) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = formatted,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                textDirection = TextDirection.Ltr,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                    }
                } else {
                    Text(
                        text = formatted,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Normal,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                        maxLines = 1,
                    )
                }
            }
        }
        if (date != null) {
            IconButton(onClick = onClear) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cd_clear_input),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FindlyDatePickerDialog(
    initialDate: LocalDate?,
    onConfirm: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    val initialMillis = initialDate
        ?.atStartOfDay(ZoneOffset.UTC)
        ?.toInstant()
        ?.toEpochMilli()

    val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = pickerState.selectedDateMillis
                    if (millis != null) {
                        val picked = Instant.ofEpochMilli(millis)
                            .atZone(ZoneOffset.UTC)
                            .toLocalDate()
                        onConfirm(picked)
                    } else {
                        onDismiss()
                    }
                },
            ) {
                Text(text = stringResource(R.string.action_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.action_cancel))
            }
        },
    ) {
        DatePicker(state = pickerState)
    }
}
