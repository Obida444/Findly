package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.domain.AppLanguage
import com.example.domain.BrowserPreference
import com.example.domain.SearchEngine
import com.example.domain.ThemeMode
import com.example.domain.UserPreferences
import com.example.ui.components.FindlySegmentedControl
import com.example.ui.components.FindlySegmentedOption
import com.example.ui.components.SectionCard
import com.example.ui.theme.FindlyBrandIconForeground
import com.example.ui.theme.FindlyBrandIndigo
import com.example.ui.theme.FindlyThemeTokens

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    onSetDefaultEngine: (SearchEngine) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetAppLanguage: (AppLanguage) -> Unit,
    onSetBrowserPreference: (BrowserPreference) -> Unit,
    onNavigateBack: () -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Top bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("settings_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_navigate_back),
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_title_text"),
                    )
                }

                // Appearance
                SettingsSectionHeader(stringResource(R.string.settings_section_appearance))
                SectionCard {
                    val themeOptions = listOf(
                        FindlySegmentedOption(
                            value = ThemeMode.SYSTEM,
                            label = stringResource(R.string.settings_theme_system),
                            icon = Icons.Rounded.SettingsBrightness,
                            testTag = "theme_option_system",
                        ),
                        FindlySegmentedOption(
                            value = ThemeMode.LIGHT,
                            label = stringResource(R.string.settings_theme_light),
                            icon = Icons.Rounded.LightMode,
                            testTag = "theme_option_light",
                        ),
                        FindlySegmentedOption(
                            value = ThemeMode.DARK,
                            label = stringResource(R.string.settings_theme_dark),
                            icon = Icons.Rounded.DarkMode,
                            testTag = "theme_option_dark",
                        ),
                    )
                    FindlySegmentedControl(
                        options = themeOptions,
                        selectedValue = preferences.themeMode,
                        onSelect = onSetThemeMode,
                        role = Role.RadioButton,
                    )
                }

                // Language
                SettingsSectionHeader(stringResource(R.string.settings_section_language))
                SectionCard {
                    val languageOptions = listOf(
                        FindlySegmentedOption(
                            value = AppLanguage.SYSTEM,
                            label = stringResource(R.string.settings_language_system),
                            testTag = "language_option_system",
                        ),
                        FindlySegmentedOption(
                            value = AppLanguage.ENGLISH,
                            label = stringResource(R.string.settings_language_english),
                            testTag = "language_option_english",
                        ),
                        FindlySegmentedOption(
                            value = AppLanguage.ARABIC,
                            label = stringResource(R.string.settings_language_arabic),
                            testTag = "language_option_arabic",
                        ),
                    )
                    FindlySegmentedControl(
                        options = languageOptions,
                        selectedValue = preferences.appLanguage,
                        onSelect = onSetAppLanguage,
                        role = Role.RadioButton,
                    )
                }

                // Search Defaults
                SettingsSectionHeader(stringResource(R.string.settings_section_search))
                SectionCard {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.settings_default_engine_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.settings_default_engine_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    SearchEngine.entries.forEachIndexed { index, engine ->
                        if (index > 0) {
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = FindlyThemeTokens.colors.divider,
                            )
                        }
                        SettingsRadioRow(
                            title = engine.displayName,
                            subtitle = null,
                            selected = preferences.defaultEngine == engine,
                            onClick = { onSetDefaultEngine(engine) },
                            testTag = "default_engine_${engine.name.lowercase()}",
                        )
                    }
                }

                // Browser Preference
                SectionCard {
                    Text(
                        text = stringResource(R.string.settings_browser_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    SettingsRadioRow(
                        title = stringResource(R.string.settings_browser_chrome),
                        subtitle = stringResource(R.string.settings_browser_chrome_desc),
                        selected = preferences.browserPreference == BrowserPreference.CHROME_PREFERRED,
                        onClick = { onSetBrowserPreference(BrowserPreference.CHROME_PREFERRED) },
                        testTag = "browser_pref_chrome",
                    )
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = FindlyThemeTokens.colors.divider,
                    )
                    SettingsRadioRow(
                        title = stringResource(R.string.settings_browser_system),
                        subtitle = stringResource(R.string.settings_browser_system_desc),
                        selected = preferences.browserPreference == BrowserPreference.SYSTEM_DEFAULT,
                        onClick = { onSetBrowserPreference(BrowserPreference.SYSTEM_DEFAULT) },
                        testTag = "browser_pref_system",
                    )
                }

                // About Findly
                SettingsSectionHeader(stringResource(R.string.settings_section_about))
                SectionCard {
                    Row(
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
                        Column {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.settings_about_tagline),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.settings_about_privacy),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    HorizontalDivider(
                        thickness = 1.dp,
                        color = FindlyThemeTokens.colors.divider,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.settings_version_label),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = BuildConfig.VERSION_NAME,
                            style = MaterialTheme.typography.labelLarge.copy(
                                textDirection = TextDirection.Ltr,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}

@Composable
private fun SettingsRadioRow(
    title: String,
    subtitle: String?,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .semantics {
                this.selected = selected
                this.role = Role.RadioButton
            }
            .clickable(onClick = onClick)
            .testTag(testTag)
            .padding(vertical = 8.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Icon(
            imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            },
            modifier = Modifier.size(22.dp),
        )
    }
}
