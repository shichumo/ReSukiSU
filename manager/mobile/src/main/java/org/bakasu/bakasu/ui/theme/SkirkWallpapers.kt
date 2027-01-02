package org.bakasu.bakasu.ui.theme

import android.content.ContentResolver
import android.content.Context
import org.bakasu.bakasu.R

/** Bundled Skirk wallpapers, in the order shown by the wallpaper picker. */
val SkirkWallpaperResources: List<Int> = listOf(
    R.drawable.skirk_wallpaper_1,
    R.drawable.skirk_wallpaper_2,
    R.drawable.skirk_wallpaper_3,
    R.drawable.skirk_wallpaper_4,
    R.drawable.skirk_wallpaper_5,
    R.drawable.skirk_wallpaper_6,
    R.drawable.skirk_wallpaper_7,
)

/** Wallpaper used when the user has not picked a background yet. */
val DefaultSkirkWallpaperResource: Int = R.drawable.skirk_wallpaper_1

fun skirkWallpaperUri(context: Context, resourceId: Int): String =
    "${ContentResolver.SCHEME_ANDROID_RESOURCE}://${context.packageName}/$resourceId"
