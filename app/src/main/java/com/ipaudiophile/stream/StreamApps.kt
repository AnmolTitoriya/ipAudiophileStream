package com.ipaudiophile.stream

import android.content.Context
import android.content.Intent

class StreamApp(val pkg: String, val label: String)

object StreamApps {
    private val known = listOf("com.spotify.music", "com.google.android.apps.youtube.music", "com.amazon.mp3")

    // system services that publish a media browse tree but are not music players
    private val skip = setOf("com.google.android.bluetooth", "com.google.android.googlequicksearchbox", "com.google.android.youtube", "com.android.bluetooth")

    /** Music apps installed on this phone: the well-known streaming apps plus anything that registers as a music player. */
    fun list(ctx: Context): List<StreamApp> {
        val pm = ctx.packageManager
        val pkgs = LinkedHashSet<String>()
        known.filterTo(pkgs) { p -> pm.getLaunchIntentForPackage(p) != null }
        pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MUSIC), 0).forEach { pkgs += it.activityInfo.packageName }
        pm.queryIntentServices(Intent("android.media.browse.MediaBrowserService"), 0).forEach { pkgs += it.serviceInfo.packageName }
        return pkgs.filter { it != ctx.packageName && it !in skip && pm.getLaunchIntentForPackage(it) != null }
            .mapNotNull { p -> try { StreamApp(p, pm.getApplicationInfo(p, 0).loadLabel(pm).toString()) } catch (_: Exception) { null } }
            .sortedBy { it.label.lowercase() }
    }
}
