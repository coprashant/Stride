package com.stride.app.core.locale

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import java.util.Locale

// Keeps the chosen app language for code that has no activity
// Notifications and the widget read strings from the application context
// Android 13 and above handle this by themselves so only older versions need the help
object AppLocale {

    private const val FILE = "stride_locale"
    private const val KEY = "tag"

    // Called from the language buttons
    fun apply(context: Context, tag: String) {
        val app = context.applicationContext
        app.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString(KEY, tag).apply()
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) refresh(app, tag)
    }

    // Called when the application is created so services start with the saved language
    fun wrap(base: Context): Context {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return base
        val tag = base.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(KEY, null)
        if (tag.isNullOrEmpty()) return base
        val locale = Locale.forLanguageTag(tag)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        return base.createConfigurationContext(config)
    }

    @Suppress("DEPRECATION")
    private fun refresh(app: Context, tag: String) {
        val locale = Locale.forLanguageTag(tag)
        Locale.setDefault(locale)
        val resources = app.resources
        val config = Configuration(resources.configuration)
        config.setLocale(locale)
        resources.updateConfiguration(config, resources.displayMetrics)
    }
}
