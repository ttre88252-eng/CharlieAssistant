package com.charlie.assistant.commands

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri

/** Resultado de intentar buscar dentro de una app: qué intent lanzar y si hubo fallback web. */
data class SearchLaunch(val intent: Intent, val usedFallback: Boolean, val appLabel: String)

interface AppSearchProvider {
    val packageName: String
    val appLabel: String
    fun buildSearchLaunch(context: Context, query: String): SearchLaunch
}

private fun isInstalled(context: Context, pkg: String): Boolean = try {
    context.packageManager.getPackageInfo(pkg, 0)
    true
} catch (e: PackageManager.NameNotFoundException) {
    false
}

object YoutubeSearchProvider : AppSearchProvider {
    override val packageName = "com.google.android.youtube"
    override val appLabel = "YouTube"
    override fun buildSearchLaunch(context: Context, query: String): SearchLaunch {
        val installed = isInstalled(context, packageName)
        val uri = if (installed)
            Uri.parse("vnd.youtube://results?search_query=${Uri.encode(query)}")
        else
            Uri.parse("https://www.youtube.com/results?search_query=${Uri.encode(query)}")
        return SearchLaunch(Intent(Intent.ACTION_VIEW, uri), !installed, appLabel)
    }
}

object SpotifySearchProvider : AppSearchProvider {
    override val packageName = "com.spotify.music"
    override val appLabel = "Spotify"
    override fun buildSearchLaunch(context: Context, query: String): SearchLaunch {
        val installed = isInstalled(context, packageName)
        val uri = if (installed)
            Uri.parse("spotify:search:${Uri.encode(query)}")
        else
            Uri.parse("https://open.spotify.com/search/${Uri.encode(query)}")
        return SearchLaunch(Intent(Intent.ACTION_VIEW, uri), !installed, appLabel)
    }
}

object InstagramSearchProvider : AppSearchProvider {
    override val packageName = "com.instagram.android"
    override val appLabel = "Instagram"
    override fun buildSearchLaunch(context: Context, query: String): SearchLaunch {
        val installed = isInstalled(context, packageName)
        // Instagram no ofrece un deep link público estable de búsqueda por texto;
        // se abre la app en su feed de exploración y, si no está instalada, la web.
        val uri = if (installed)
            Uri.parse("https://www.instagram.com/explore/search/keyword/?q=${Uri.encode(query)}")
        else
            Uri.parse("https://www.instagram.com/explore/search/keyword/?q=${Uri.encode(query)}")
        val intent = Intent(Intent.ACTION_VIEW, uri)
        if (installed) intent.setPackage(packageName)
        return SearchLaunch(intent, !installed, appLabel)
    }
}

object PinterestSearchProvider : AppSearchProvider {
    override val packageName = "com.pinterest"
    override val appLabel = "Pinterest"
    override fun buildSearchLaunch(context: Context, query: String): SearchLaunch {
        val installed = isInstalled(context, packageName)
        val uri = if (installed)
            Uri.parse("pinterest://search/pins/?q=${Uri.encode(query)}")
        else
            Uri.parse("https://www.pinterest.com/search/pins/?q=${Uri.encode(query)}")
        return SearchLaunch(Intent(Intent.ACTION_VIEW, uri), !installed, appLabel)
    }
}

object GoogleSearchProvider : AppSearchProvider {
    override val packageName = "com.google.android.googlequicksearchbox"
    override val appLabel = "Google"
    override fun buildSearchLaunch(context: Context, query: String): SearchLaunch {
        val uri = Uri.parse("https://www.google.com/search?q=${Uri.encode(query)}")
        return SearchLaunch(Intent(Intent.ACTION_VIEW, uri), usedFallback = false, appLabel)
    }
}

object AppSearchRegistry {
    private val providers = mapOf(
        "youtube" to YoutubeSearchProvider,
        "spotify" to SpotifySearchProvider,
        "instagram" to InstagramSearchProvider,
        "pinterest" to PinterestSearchProvider,
        "google" to GoogleSearchProvider
    )

    fun get(appKey: String): AppSearchProvider? = providers[quitarAcentos(appKey.lowercase())]
}
