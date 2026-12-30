package app.trashalert

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

private const val PREFS_NAME = "locale_prefs"
private const val KEY_LANGUAGE = "language"

fun getStoredLanguage(context: Context): String =
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_LANGUAGE, "en") ?: "en"

fun setStoredLanguage(context: Context, languageCode: String) {
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putString(KEY_LANGUAGE, languageCode)
        .apply()
}

fun Context.wrapWithStoredLocale(): Context {
    val locale = Locale.forLanguageTag(getStoredLanguage(this))
    Locale.setDefault(locale)
    val config = Configuration(resources.configuration)
    config.setLocale(locale)
    return createConfigurationContext(config)
}
