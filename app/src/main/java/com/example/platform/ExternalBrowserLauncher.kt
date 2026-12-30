package com.example.platform

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import com.example.domain.BrowserPreference

sealed interface BrowserLaunchResult {
    data object LaunchedChrome : BrowserLaunchResult
    data object LaunchedDefaultBrowser : BrowserLaunchResult
    data object NoBrowserFound : BrowserLaunchResult
}

object ExternalBrowserLauncher {

    const val CHROME_PACKAGE = "com.android.chrome"

    fun buildChromeIntent(url: String): Intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addCategory(Intent.CATEGORY_BROWSABLE)
        setPackage(CHROME_PACKAGE)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun buildDefaultBrowserIntent(url: String): Intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addCategory(Intent.CATEGORY_BROWSABLE)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun isChromeAvailable(context: Context, sampleUrl: String = "https://www.google.com"): Boolean {
        val intent = buildChromeIntent(sampleUrl)
        val pm = context.packageManager
        val resolved = pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        return resolved != null
    }

    fun launch(
        context: Context,
        url: String,
        preference: BrowserPreference,
    ): BrowserLaunchResult {
        if (url.isBlank()) return BrowserLaunchResult.NoBrowserFound

        val pm = context.packageManager

        if (preference == BrowserPreference.CHROME_PREFERRED) {
            val chromeIntent = buildChromeIntent(url)
            if (pm.resolveActivity(chromeIntent, PackageManager.MATCH_DEFAULT_ONLY) != null) {
                try {
                    context.startActivity(chromeIntent)
                    return BrowserLaunchResult.LaunchedChrome
                } catch (_: ActivityNotFoundException) {
                    // Fall through to default browser
                }
            }
        }

        val defaultIntent = buildDefaultBrowserIntent(url)
        if (pm.resolveActivity(defaultIntent, PackageManager.MATCH_DEFAULT_ONLY) != null) {
            return try {
                context.startActivity(defaultIntent)
                BrowserLaunchResult.LaunchedDefaultBrowser
            } catch (_: ActivityNotFoundException) {
                BrowserLaunchResult.NoBrowserFound
            }
        }

        return BrowserLaunchResult.NoBrowserFound
    }
}
