package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.CompatibilityNotice
import com.example.domain.OperatorSupport
import com.example.domain.QueryToken
import com.example.domain.QueryTokenType
import com.example.domain.SearchEngine
import com.example.ui.LocalReducedMotion
import com.example.ui.localizedNoticeMessage
import com.example.ui.theme.FindlyThemeTokens
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val extColors = FindlyThemeTokens.colors
    val shape = RoundedCornerShape(20.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (extColors.cardElevation > 0.dp) {
                    Modifier.shadow(
                        elevation = extColors.cardElevation,
                        shape = shape,
                        ambientColor = Color.Black.copy(alpha = 0.08f),
                        spotColor = Color.Black.copy(alpha = 0.06f),
                    )
                } else {
                    Modifier
                }
            ),
        shape = shape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extColors.cardBorder),
        tonalElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

@Composable
fun FindlyTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    errorText: String? = null,
    helperText: String? = null,
    singleLine: Boolean = true,
    forceLtr: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    testTag: String? = null,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        val fieldContent: @Composable () -> Unit = {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
                placeholder = {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            textDirection = if (forceLtr) TextDirection.Ltr else TextDirection.ContentOrLtr,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.9f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                leadingIcon = leadingIcon?.let { icon ->
                    {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (errorText != null) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(20.dp),
                        )
                    }
                },
                trailingIcon = if (value.isNotEmpty()) {
                    {
                        IconButton(onClick = { onValueChange("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_clear_input),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                } else {
                    null
                },
                isError = errorText != null,
                singleLine = singleLine,
                shape = RoundedCornerShape(14.dp),
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    textDirection = if (forceLtr) TextDirection.Ltr else TextDirection.Content,
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = FindlyThemeTokens.colors.inputBorder,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = FindlyThemeTokens.colors.inputBackground,
                    errorBorderColor = MaterialTheme.colorScheme.error,
                    errorContainerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f),
                ),
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
            )
        }

        if (forceLtr) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                fieldContent()
            }
        } else {
            fieldContent()
        }

        if (errorText != null) {
            Text(
                text = errorText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        } else if (helperText != null) {
            Text(
                text = helperText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}

@Composable
fun FindlySelectableChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    isCustomRemovable: Boolean = false,
    testTag: String? = null,
) {
    val extColors = FindlyThemeTokens.colors
    val reducedMotion = LocalReducedMotion.current
    val animDuration = if (reducedMotion) 0 else 160
    val colorSpec = tween<Color>(durationMillis = animDuration, easing = FastOutSlowInEasing)

    val bgColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            extColors.chipBackground
        },
        animationSpec = colorSpec,
        label = "chipBg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = colorSpec,
        label = "chipFg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            extColors.chipBorder
        },
        animationSpec = colorSpec,
        label = "chipBorder",
    )

    val pillShape = RoundedCornerShape(10.dp)
    val interactionSource = remember { MutableInteractionSource() }

    // Keep outer Box as a 48dp accessible touch target with NO ripple so pressed
    // feedback never bleeds outside the visible pill bounds.
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .semantics {
                this.selected = selected
                this.role = Role.Checkbox
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .padding(vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .clip(pillShape)
                .background(bgColor, pillShape)
                .indication(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true),
                )
                .border(1.dp, borderColor, pillShape)
                .padding(horizontal = 13.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (isCustomRemovable) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cd_remove_format, label),
                    tint = contentColor,
                    modifier = Modifier.size(14.dp),
                )
            } else {
                AnimatedVisibility(
                    visible = selected || leadingIcon != null,
                    enter = fadeIn(tween(animDuration)) + scaleIn(tween(animDuration), initialScale = 0.7f),
                    exit = fadeOut(tween(animDuration)) + scaleOut(tween(animDuration), targetScale = 0.7f),
                ) {
                    AnimatedContent(
                        targetState = selected,
                        transitionSpec = {
                            (fadeIn(tween(animDuration)) + scaleIn(tween(animDuration), initialScale = 0.75f)) togetherWith
                                (fadeOut(tween(animDuration)) + scaleOut(tween(animDuration), targetScale = 0.75f))
                        },
                        label = "chipIcon",
                    ) { isSelected ->
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(14.dp),
                            )
                        } else if (leadingIcon != null) {
                            Icon(
                                imageVector = leadingIcon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = contentColor,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

data class FindlySegmentedOption<T>(
    val value: T,
    val label: String,
    val icon: ImageVector? = null,
    val testTag: String,
)

@Composable
fun <T> FindlySegmentedControl(
    options: List<FindlySegmentedOption<T>>,
    selectedValue: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    role: Role = Role.Tab,
) {
    val extColors = FindlyThemeTokens.colors
    val reducedMotion = LocalReducedMotion.current
    val animDuration = if (reducedMotion) 0 else 210
    val selectedIndex = options.indexOfFirst { it.value == selectedValue }.coerceAtLeast(0)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(extColors.segmentTrack)
            .border(1.dp, extColors.cardBorder, RoundedCornerShape(13.dp))
            .padding(4.dp),
    ) {
        val count = options.size.coerceAtLeast(1)
        val slotWidth = maxWidth / count
        val indicatorOffset by animateDpAsState(
            targetValue = slotWidth * selectedIndex,
            animationSpec = tween(durationMillis = animDuration, easing = FastOutSlowInEasing),
            label = "segmentIndicatorOffset",
        )

        // Sliding active pill (padding(start = ...) mirrors automatically in RTL)
        Box(
            modifier = Modifier
                .padding(start = indicatorOffset)
                .width(slotWidth)
                .height(48.dp)
                .then(
                    if (!extColors.isDark) {
                        Modifier.shadow(
                            elevation = 1.dp,
                            shape = RoundedCornerShape(10.dp),
                            ambientColor = Color.Black.copy(alpha = 0.08f),
                            spotColor = Color.Black.copy(alpha = 0.06f),
                        )
                    } else {
                        Modifier
                    }
                )
                .clip(RoundedCornerShape(10.dp))
                .background(extColors.segmentActiveBg)
                .then(
                    if (!extColors.isDark) {
                        Modifier.border(1.dp, extColors.cardBorder, RoundedCornerShape(10.dp))
                    } else {
                        Modifier
                    }
                ),
        )

        Row(modifier = Modifier.fillMaxWidth()) {
            options.forEach { option ->
                val isSelected = option.value == selectedValue
                val fg by animateColorAsState(
                    targetValue = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = tween(durationMillis = animDuration, easing = FastOutSlowInEasing),
                    label = "segmentFg",
                )

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .semantics {
                            this.selected = isSelected
                            this.role = role
                        }
                        .clickable { onSelect(option.value) }
                        .testTag(option.testTag)
                        .padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (option.icon != null) {
                        Icon(
                            imageVector = option.icon,
                            contentDescription = null,
                            tint = fg,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.size(5.dp))
                    }
                    Text(
                        text = option.label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = if (option.icon != null) 12.5.sp else 13.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun EngineSegmentedSelector(
    selectedEngine: SearchEngine,
    onSelectEngine: (SearchEngine) -> Unit,
    modifier: Modifier = Modifier,
) {
    val options = SearchEngine.entries.map { engine ->
        FindlySegmentedOption(
            value = engine,
            label = engine.shortName,
            testTag = "engine_tab_${engine.name.lowercase()}",
        )
    }
    FindlySegmentedControl(
        options = options,
        selectedValue = selectedEngine,
        onSelect = onSelectEngine,
        modifier = modifier,
        role = Role.Tab,
    )
}

@Composable
fun rememberHighlightedQuery(tokens: List<QueryToken>): AnnotatedString {
    val extColors = FindlyThemeTokens.colors
    val textColor = MaterialTheme.colorScheme.onSurface
    return buildAnnotatedString {
        tokens.forEach { token ->
            val style = when (token.type) {
                QueryTokenType.OPERATOR -> SpanStyle(
                    color = extColors.queryOperator,
                    fontWeight = FontWeight.SemiBold,
                )
                QueryTokenType.BOOLEAN -> SpanStyle(
                    color = extColors.queryBoolean,
                    fontWeight = FontWeight.SemiBold,
                )
                QueryTokenType.EXCLUDE -> SpanStyle(
                    color = extColors.queryExclude,
                    fontWeight = FontWeight.Medium,
                )
                QueryTokenType.PHRASE -> SpanStyle(
                    color = extColors.queryPhrase,
                    fontWeight = FontWeight.SemiBold,
                )
                QueryTokenType.TEXT -> SpanStyle(
                    color = textColor,
                    fontWeight = FontWeight.Normal,
                )
            }
            pushStyle(style)
            append(token.text)
            pop()
        }
    }
}

@Composable
fun CompatibilityNoticeRow(
    notice: CompatibilityNotice,
    modifier: Modifier = Modifier,
) {
    val extColors = FindlyThemeTokens.colors
    val (containerColor, contentColor, icon) = when (notice.support) {
        OperatorSupport.ADAPTABLE -> Triple(
            extColors.infoContainer,
            extColors.onInfoContainer,
            Icons.Rounded.AutoFixHigh,
        )
        OperatorSupport.UNSUPPORTED -> Triple(
            MaterialTheme.colorScheme.errorContainer.copy(alpha = if (extColors.isDark) 0.55f else 0.72f),
            MaterialTheme.colorScheme.onErrorContainer,
            Icons.Rounded.WarningAmber,
        )
        OperatorSupport.UNVERIFIED -> Triple(
            extColors.warningContainer,
            extColors.onWarningContainer,
            Icons.Rounded.Info,
        )
        OperatorSupport.SUPPORTED -> Triple(
            extColors.infoContainer,
            extColors.onInfoContainer,
            Icons.Rounded.Info,
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(containerColor)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier
                .padding(top = 1.dp)
                .size(16.dp),
        )
        Text(
            text = localizedNoticeMessage(notice),
            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 16.5.sp),
            color = contentColor,
        )
    }
}

@Composable
fun MonospaceQueryText(
    tokens: List<QueryToken>,
    modifier: Modifier = Modifier,
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Text(
            text = rememberHighlightedQuery(tokens),
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 14.sp,
                lineHeight = 21.sp,
                textDirection = TextDirection.Ltr,
            ),
            modifier = modifier.fillMaxWidth(),
        )
    }
}
