package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shop
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.InstalledTvApp

@Immutable
data class TvAppVisualSpec(
    val displayTitle: String,
    val badge: String,
    val bgStart: Color,
    val bgEnd: Color,
    val icon: ImageVector,
    val category: String
)

object TvAppVisualCatalog {

    private val FALLBACK_PALETTES = listOf(
        Color(0xFF1D4ED8) to Color(0xFF38BDF8),
        Color(0xFF7C3AED) to Color(0xFFC084FC),
        Color(0xFF047857) to Color(0xFF34D399),
        Color(0xFFB45309) to Color(0xFFFBBF24),
        Color(0xFFBE123C) to Color(0xFFFB7185),
        Color(0xFF0F766E) to Color(0xFF2DD4BF)
    )

    val POPULAR_QUICK_APPS: List<InstalledTvApp> = listOf(
        InstalledTvApp("com.google.android.youtube.tv", "YouTube"),
        InstalledTvApp("com.netflix.ninja", "Netflix"),
        InstalledTvApp("com.amazon.amazonvideo.livingroom", "Prime Video"),
        InstalledTvApp("in.startv.hotstar", "JioHotstar"),
        InstalledTvApp("com.jio.media.ondemand", "JioCinema"),
        InstalledTvApp("com.sonyliv", "SonyLIV"),
        InstalledTvApp("com.spotify.tv.android", "Spotify"),
        InstalledTvApp("com.plexapp.android", "Plex"),
        InstalledTvApp("org.xbmc.kodi", "Kodi"),
        InstalledTvApp("com.android.vending", "Play Store")
    )

    fun specFor(packageName: String, rawLabel: String): TvAppVisualSpec {
        val k = "$packageName $rawLabel".lowercase()
        return when {
            "smarttube" in k || "teamsmart" in k -> TvAppVisualSpec("SmartTube", "AD-FREE", Color(0xFFD90429), Color(0xFFFF595E), Icons.Filled.SmartDisplay, "Video")
            "youtube" in k -> TvAppVisualSpec("YouTube", "VIDEO", Color(0xFFCC0000), Color(0xFFFF3B30), Icons.Filled.PlayCircleFilled, "Video")
            "netflix" in k -> TvAppVisualSpec("Netflix", "CINEMA", Color(0xFF8B0000), Color(0xFFE50914), Icons.Filled.Movie, "Cinema")
            "prime" in k || "amazonvideo" in k -> TvAppVisualSpec("Prime Video", "PRIME", Color(0xFF005B96), Color(0xFF00A8E1), Icons.Filled.PlayArrow, "Cinema")
            "hotstar" in k || "disney" in k -> TvAppVisualSpec("JioHotstar", "LIVE", Color(0xFF0B256B), Color(0xFF2563EB), Icons.Filled.LiveTv, "Sports")
            "jiocinema" in k || "jio.media" in k -> TvAppVisualSpec("JioCinema", "LIVE", Color(0xFF831843), Color(0xFFEC4899), Icons.Filled.Movie, "Cinema")
            "sonyliv" in k -> TvAppVisualSpec("SonyLIV", "TV", Color(0xFF1E1B4B), Color(0xFF6366F1), Icons.Filled.Tv, "TV")
            "zee5" in k || "graymatrix" in k -> TvAppVisualSpec("ZEE5", "TV", Color(0xFF3B0764), Color(0xFFA855F7), Icons.Filled.Tv, "TV")
            "spotify" in k -> TvAppVisualSpec("Spotify", "MUSIC", Color(0xFF065F46), Color(0xFF1DB954), Icons.Filled.MusicNote, "Music")
            "plex" in k -> TvAppVisualSpec("Plex", "MEDIA", Color(0xFF78350F), Color(0xFFE5A00D), Icons.Filled.VideoLibrary, "Media")
            "kodi" in k -> TvAppVisualSpec("Kodi", "MEDIA", Color(0xFF0C4A6E), Color(0xFF38BDF8), Icons.Filled.VideoLibrary, "Media")
            "vlc" in k -> TvAppVisualSpec("VLC Player", "MEDIA", Color(0xFF9A3412), Color(0xFFF97316), Icons.Filled.PlayCircleFilled, "Media")
            "mxtech" in k || "mxplayer" in k -> TvAppVisualSpec("MX Player", "MEDIA", Color(0xFF1E40AF), Color(0xFF60A5FA), Icons.Filled.PlayArrow, "Media")
            "chrome" in k || "browser" in k || "tvbro" in k -> TvAppVisualSpec(rawLabel.ifBlank { "Browser" }, "WEB", Color(0xFF1D4ED8), Color(0xFF22D3EE), Icons.Filled.Public, "Web")
            "vending" in k || "play store" in k -> TvAppVisualSpec("Play Store", "STORE", Color(0xFF047857), Color(0xFF34D399), Icons.Filled.Shop, "Store")
            "settings" in k -> TvAppVisualSpec("TV Settings", "SYSTEM", Color(0xFF334155), Color(0xFF64748B), Icons.Filled.Settings, "System")
            "game" in k || "steam" in k || "retroarch" in k || "geforce" in k -> TvAppVisualSpec(rawLabel.ifBlank { "Game" }, "GAME", Color(0xFF4C1D95), Color(0xFF8B5CF6), Icons.Filled.SportsEsports, "Games")
            else -> {
                val pair = FALLBACK_PALETTES[kotlin.math.abs(packageName.hashCode()) % FALLBACK_PALETTES.size]
                val cleanName = rawLabel.ifBlank {
                    packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() }
                }
                TvAppVisualSpec(cleanName, "APP", pair.first, pair.second, Icons.Filled.Apps, "Apps")
            }
        }
    }
}

/**
 * Rich visual image-style app tile for launching TV apps directly from the phone with 1 tap.
 */
@Composable
fun VisualTvAppCard(
    app: InstalledTvApp,
    customLabel: String? = null,
    onLaunch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spec = remember(app.packageName, app.label) {
        TvAppVisualCatalog.specFor(app.packageName, app.label)
    }
    val title = customLabel?.takeIf { it.isNotBlank() } ?: spec.displayTitle

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onLaunch)
            .testTag("visual_tv_app_${app.packageName}"),
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
    ) {
        Box(
            modifier = Modifier
                .background(Brush.linearGradient(listOf(spec.bgStart, spec.bgEnd)))
                .padding(10.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = spec.icon,
                            contentDescription = title,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.Black.copy(alpha = 0.34f)
                    ) {
                        Text(
                            text = spec.badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun QuickLaunchTvAppsStrip(
    title: String,
    installedApps: List<InstalledTvApp>,
    appRenames: Map<String, String>,
    onLaunchApp: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val displayApps = remember(installedApps) {
        val userEnabled = installedApps.filter { it.isEnabled && !it.isSystem }
        if (userEnabled.isNotEmpty()) userEnabled.take(18) else TvAppVisualCatalog.POPULAR_QUICK_APPS
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
            Text(
                text = "${displayApps.size} apps",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(end = 4.dp)
        ) {
            items(displayApps, key = { it.packageName }) { app ->
                VisualTvAppCard(
                    app = app,
                    customLabel = appRenames[app.packageName],
                    onLaunch = { onLaunchApp(app.packageName) },
                    modifier = Modifier.width(126.dp).height(84.dp)
                )
            }
        }
    }
}
