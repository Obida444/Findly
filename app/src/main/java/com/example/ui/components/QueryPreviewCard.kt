package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.BingTermStatus
import com.example.domain.SearchEngine
import com.example.ui.BuilderUiState
import com.example.ui.LocalReducedMotion
import com.example.ui.theme.FindlyThemeTokens
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun QueryPreviewCard(
    state: BuilderUiState,
    onSelectEngine: (SearchEngine) -> Unit,
    onStartEdit: () -> Unit,
    onManualQueryChange: (String) -> Unit,
    onFinishEdit: () -> Unit,
    onRestoreAuto: () -> Unit,
    onCopy: () -> Unit,
    onReset: () -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val result = state.queryResult
    val extColors = FindlyThemeTokens.colors
    val cardShape = RoundedCornerShape(20.dp)
    val reducedMotion = LocalReducedMotion.current
    val animDuration = if (reducedMotion) 0 else 210

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = tween(durationMillis = animDuration, easing = FastOutSlowInEasing))
            .then(
                if (extColors.cardElevation > 0.dp) {
                    Modifier.shadow(
                        elevation = extColors.cardElevation,
                        shape = cardShape,
                        ambientColor = Color.Black.copy(alpha = 0.08f),
                        spotColor = Color.Black.copy(alpha = 0.06f),
                    )
                } else {
                    Modifier
                }
            ),
        shape = cardShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extColors.cardBorder),
        tonalElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header row: label + optional Bing term estimate / Manual badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.query_card_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (result.isManualOverride) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(extColors.infoContainer)
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.query_manual_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = extColors.onInfoContainer,
                            )
                        }
                    }
                }

                result.bingTermEstimate?.let { estimate ->
                    val (pillBg, pillFg) = when (estimate.status) {
                        BingTermStatus.WARNING ->
                            MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
                        BingTermStatus.CAUTION ->
                            extColors.warningContainer to extColors.onWarningContainer
                        BingTermStatus.OK ->
                            MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(pillBg)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                            .testTag("bing_term_badge"),
                    ) {
                        AnimatedContent(
                            targetState = estimate.estimatedTerms,
                            transitionSpec = {
                                fadeIn(tween(animDuration)) togetherWith fadeOut(tween(animDuration))
                            },
                            label = "bingTermCount",
                        ) { count ->
                            Text(
                                text = stringResource(R.string.query_bing_term_count, count),
                                style = MaterialTheme.typography.labelSmall,
                                color = pillFg,
                            )
                        }
                    }
                }
            }

            // Engine selector
            EngineSegmentedSelector(
                selectedEngine = state.activeEngine,
                onSelectEngine = onSelectEngine,
            )

            // Manual edit engine-switch warning banner
            AnimatedVisibility(
                visible = state.showManualEngineSwitchWarning,
                enter = expandVertically(tween(animDuration, easing = FastOutSlowInEasing)) + fadeIn(tween(animDuration)),
                exit = shrinkVertically(tween(animDuration, easing = FastOutSlowInEasing)) + fadeOut(tween(animDuration)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(extColors.warningContainer)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("manual_engine_warning"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = extColors.onWarningContainer,
                        modifier = Modifier
                            .padding(top = 1.dp)
                            .size(16.dp),
                    )
                    Text(
                        text = stringResource(
                            R.string.query_manual_engine_warning,
                            state.activeEngine.displayName,
                        ),
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 16.5.sp),
                        color = extColors.onWarningContainer,
                    )
                }
            }

            // Query preview or manual editor box
            if (state.isEditingManualQuery) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        OutlinedTextField(
                            value = state.manualQueryOverride.orEmpty(),
                            onValueChange = onManualQueryChange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("manual_query_input"),
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                textDirection = TextDirection.Ltr,
                            ),
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.query_manual_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            },
                            minLines = 3,
                            maxLines = 6,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = extColors.inputBorder,
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedContainerColor = extColors.inputBackground,
                            ),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(
                            onClick = onRestoreAuto,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("restore_auto_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Restore,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(text = stringResource(R.string.query_restore_auto))
                        }
                        Button(
                            onClick = onFinishEdit,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("manual_done_button"),
                        ) {
                            Text(text = stringResource(R.string.query_manual_done))
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(extColors.queryCardBackground)
                        .border(1.dp, extColors.inputBorder, RoundedCornerShape(14.dp))
                        .padding(14.dp)
                        .testTag("generated_query_box"),
                ) {
                    if (result.isEmpty) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = stringResource(R.string.query_card_empty_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = stringResource(R.string.query_card_empty_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                            )
                        }
                    } else {
                        MonospaceQueryText(
                            tokens = result.tokens,
                            modifier = Modifier.testTag("generated_query_text"),
                        )
                    }
                }

                // Restore button when manual override exists outside active editing
                if (result.isManualOverride) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        TextButton(
                            onClick = onRestoreAuto,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("restore_auto_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Restore,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(text = stringResource(R.string.query_restore_auto))
                        }
                    }
                }
            }

            // Empty validation message
            AnimatedVisibility(
                visible = state.showEmptyQueryError,
                enter = expandVertically(tween(animDuration, easing = FastOutSlowInEasing)) + fadeIn(tween(animDuration)),
                exit = shrinkVertically(tween(animDuration, easing = FastOutSlowInEasing)) + fadeOut(tween(animDuration)),
            ) {
                Text(
                    text = stringResource(R.string.error_empty_query),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("empty_query_error"),
                )
            }

            // Compatibility notices (hidden only for non-term notices if user wrote manual syntax)
            val visibleNotices = if (result.isManualOverride) {
                result.notices.filter { it.isTermLimitWarning }
            } else {
                result.notices
            }
            if (visibleNotices.isNotEmpty()) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.testTag("compatibility_notices"),
                ) {
                    visibleNotices.forEach { notice ->
                        CompatibilityNoticeRow(notice = notice)
                    }
                }
            }

            // Secondary actions row: Copy · Edit · Reset
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onCopy,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("copy_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, extColors.chipBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = extColors.chipBackground,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_copy),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                    )
                }

                OutlinedButton(
                    onClick = onStartEdit,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("edit_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, extColors.chipBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = extColors.chipBackground,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_edit),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                    )
                }

                OutlinedButton(
                    onClick = onReset,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("reset_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, extColors.chipBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = extColors.chipBackground,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_reset),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                    )
                }
            }

            // Primary Search CTA
            Button(
                onClick = onSearch,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("search_button"),
                shape = RoundedCornerShape(14.dp),
                elevation = ButtonDefaults.buttonElevation(
                    defaultElevation = if (extColors.isDark) 0.dp else 2.dp,
                    pressedElevation = 0.dp,
                ),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                AnimatedContent(
                    targetState = state.activeEngine.displayName,
                    transitionSpec = {
                        fadeIn(tween(if (reducedMotion) 0 else 170)) togetherWith
                            fadeOut(tween(if (reducedMotion) 0 else 140))
                    },
                    label = "searchButtonLabel",
                ) { engineName ->
                    Text(
                        text = stringResource(R.string.action_search, engineName),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                }
            }
        }
    }
}
