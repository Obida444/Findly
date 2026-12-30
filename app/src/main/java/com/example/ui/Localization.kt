package com.example.ui

import android.content.Context
import android.content.res.Configuration
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import com.example.R
import com.example.domain.AppLanguage
import com.example.domain.CompatibilityNotice
import com.example.domain.NoticeCode
import com.example.domain.OmittedCode
import com.example.domain.OmittedFilter
import java.util.Locale

val LocalReducedMotion = staticCompositionLocalOf { false }

fun resolveLocale(appLanguage: AppLanguage, systemLocale: Locale = Locale.getDefault()): Locale =
    when (appLanguage) {
        AppLanguage.SYSTEM -> systemLocale
        AppLanguage.ENGLISH -> Locale.ENGLISH
        AppLanguage.ARABIC -> Locale.forLanguageTag("ar")
    }

fun layoutDirectionFor(locale: Locale): LayoutDirection =
    if (locale.language.lowercase() == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr

fun createLocalizedConfiguration(base: Configuration, locale: Locale): Configuration =
    Configuration(base).apply {
        setLocale(locale)
        setLayoutDirection(locale)
    }

fun createLocalizedContext(base: Context, locale: Locale): Context {
    val config = createLocalizedConfiguration(base.resources.configuration, locale)
    return base.createConfigurationContext(config)
}

@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            )
            scale == 0f
        }.getOrDefault(false)
    }
}

@Composable
fun localizedPresetLabel(presetId: String): String = when (presetId) {
    "pdf_guides" -> stringResource(R.string.preset_pdf_guides)
    "office_docs" -> stringResource(R.string.preset_office_docs)
    "data_sheets" -> stringResource(R.string.preset_data_sheets)
    "slides" -> stringResource(R.string.preset_slides)
    "installers" -> stringResource(R.string.preset_installers)
    "archives" -> stringResource(R.string.preset_archives)
    else -> presetId
}

@Composable
fun localizedNoticeMessage(notice: CompatibilityNotice): String = when (notice.code) {
    NoticeCode.GOOGLE_OR_UNVERIFIED -> stringResource(R.string.notice_google_or_unverified)
    NoticeCode.DDG_OR_ALT_UNSUPPORTED -> stringResource(
        R.string.notice_ddg_or_alt_unsupported,
        notice.args.getOrElse(0) { "" },
        notice.args.getOrElse(1) { "" },
    )
    NoticeCode.GOOGLE_INTITLE_UNVERIFIED -> stringResource(R.string.notice_google_intitle_unverified)
    NoticeCode.BING_INTITLE_MULTI -> stringResource(R.string.notice_bing_intitle_multi)
    NoticeCode.GOOGLE_INURL_UNVERIFIED -> stringResource(R.string.notice_google_inurl_unverified)
    NoticeCode.INURL_UNSUPPORTED -> stringResource(
        R.string.notice_inurl_unsupported,
        notice.args.getOrElse(0) { "" },
        notice.args.getOrElse(1) { "" },
    )
    NoticeCode.BING_INTEXT_ADAPTED -> stringResource(R.string.notice_bing_intext_adapted)
    NoticeCode.GOOGLE_INTEXT_UNVERIFIED -> stringResource(R.string.notice_google_intext_unverified)
    NoticeCode.INTEXT_UNSUPPORTED -> stringResource(
        R.string.notice_intext_unsupported,
        notice.args.getOrElse(0) { "" },
        notice.args.getOrElse(1) { "" },
    )
    NoticeCode.DATE_UNSUPPORTED -> stringResource(
        R.string.notice_date_unsupported,
        notice.args.getOrElse(0) { "" },
        notice.args.getOrElse(1) { "" },
    )
    NoticeCode.BING_TERM_WARNING -> stringResource(
        R.string.notice_bing_term_warning,
        notice.args.getOrElse(0) { "0" }.toIntOrNull() ?: 0,
    )
    NoticeCode.BING_TERM_CAUTION -> stringResource(
        R.string.notice_bing_term_caution,
        notice.args.getOrElse(0) { "0" }.toIntOrNull() ?: 0,
        notice.args.getOrElse(1) { "0" }.toIntOrNull() ?: 0,
    )
    NoticeCode.DDG_SYNTAX_GENERAL -> stringResource(R.string.notice_ddg_syntax_general)
    NoticeCode.DDG_EXT_UNSUPPORTED -> stringResource(
        R.string.notice_ddg_ext_unsupported,
        notice.args.getOrElse(0) { "" },
    )
    NoticeCode.DDG_MULTI_DOC_UNSUPPORTED -> stringResource(
        R.string.notice_ddg_multi_doc_unsupported,
        notice.args.getOrElse(0) { "" },
    )
    NoticeCode.NON_DOC_UNVERIFIED -> stringResource(
        R.string.notice_non_doc_unverified,
        notice.args.getOrElse(0) { "" },
        notice.args.getOrElse(1) { "" },
    )
    null -> notice.message
}

@Composable
fun localizedOmittedLabel(item: OmittedFilter): String = when (item.code) {
    OmittedCode.OR_ALT -> stringResource(R.string.omitted_label_or_alt)
    OmittedCode.INURL -> stringResource(R.string.omitted_label_inurl)
    OmittedCode.INTEXT -> stringResource(R.string.omitted_label_intext)
    OmittedCode.DATE_RANGE -> stringResource(R.string.omitted_label_date)
    OmittedCode.FILETYPE_OTHER -> stringResource(R.string.omitted_label_filetype_other)
    OmittedCode.MULTI_DOC -> stringResource(R.string.omitted_label_multi_doc)
    null -> item.label
}

@Composable
fun localizedOmittedReason(item: OmittedFilter): String = when (item.code) {
    OmittedCode.OR_ALT -> stringResource(R.string.omitted_reason_or_alt, item.reasonArg.orEmpty())
    OmittedCode.INURL -> stringResource(R.string.omitted_reason_inurl, item.reasonArg.orEmpty())
    OmittedCode.INTEXT -> stringResource(R.string.omitted_reason_intext, item.reasonArg.orEmpty())
    OmittedCode.DATE_RANGE -> stringResource(R.string.omitted_reason_date, item.reasonArg.orEmpty())
    OmittedCode.FILETYPE_OTHER -> stringResource(R.string.omitted_reason_filetype_other)
    OmittedCode.MULTI_DOC -> stringResource(R.string.omitted_reason_multi_doc)
    null -> item.reason
}
