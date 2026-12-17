package dev.daytoday.android.ui

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import dev.daytoday.android.R

/** Launcher icon choices recovered from the App Store IPA's Assets.car. */
data class LauncherIconOption(
    val key: String,
    val res: Int,
    val alias: String,
)

val launcherIconOptions = listOf(
    LauncherIconOption("original", R.mipmap.ic_alt_original, "dev.daytoday.android.launcher.IconOriginal"),
    LauncherIconOption("sorbet", R.mipmap.ic_alt_sorbet, "dev.daytoday.android.launcher.IconSorbet"),
    LauncherIconOption("storm", R.mipmap.ic_alt_storm, "dev.daytoday.android.launcher.IconStorm"),
    LauncherIconOption("film", R.mipmap.ic_alt_film, "dev.daytoday.android.launcher.IconFilm"),
    LauncherIconOption("earth", R.mipmap.ic_alt_earth, "dev.daytoday.android.launcher.IconEarth"),
    LauncherIconOption("snow", R.mipmap.ic_alt_snow, "dev.daytoday.android.launcher.IconSnow"),
    LauncherIconOption("rain", R.mipmap.ic_alt_rain, "dev.daytoday.android.launcher.IconRain"),
    LauncherIconOption("ink", R.mipmap.ic_alt_ink, "dev.daytoday.android.launcher.IconInk"),
)

private const val ICON_PREFS = "daytoday_launcher_icon"
private const val ICON_KEY = "selected_icon"

fun savedLauncherIcon(context: Context): String =
    context.getSharedPreferences(ICON_PREFS, Context.MODE_PRIVATE)
        .getString(ICON_KEY, "original")
        ?.takeIf { saved -> launcherIconOptions.any { it.key == saved } }
        ?: "original"

/**
 * Enables exactly one launcher activity-alias and disables the rest. This is
 * the local, unpaid equivalent of the original Supporter Pack's app icons.
 */
fun applyLauncherIcon(context: Context, key: String) {
    val selected = launcherIconOptions.firstOrNull { it.key == key } ?: launcherIconOptions.first()
    val packageManager = context.packageManager
    for (option in launcherIconOptions) {
        val state = if (option.key == selected.key) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        } else {
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        }
        runCatching {
            packageManager.setComponentEnabledSetting(
                ComponentName(context.packageName, option.alias),
                state,
                PackageManager.DONT_KILL_APP,
            )
        }
    }
    context.getSharedPreferences(ICON_PREFS, Context.MODE_PRIVATE)
        .edit()
        .putString(ICON_KEY, selected.key)
        .apply()
}
