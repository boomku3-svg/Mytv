package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LauncherLayoutKind
import com.example.ui.theme.TvLauncherLook

private val MINI_TILE_COLORS = listOf(
    Color(0xFFE50914), // Netflix Red
    Color(0xFFFF0000), // YouTube Red
    Color(0xFF00A8E1), // Prime Blue
    Color(0xFF1DB954), // Spotify Green
    Color(0xFF6366F1), // Hotstar Indigo
    Color(0xFFE5A00D)  // Plex Gold
)

/**
 * Crisp 16:9 miniature TV Launcher preview card (ClearTV gallery style) with zero bitmap bloat.
 */
@Composable
fun LauncherLookPreviewCard(
    look: TvLauncherLook,
    isSelected: Boolean,
    isActiveOnTv: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onSelect)
            .testTag("launcher_look_card_${look.id}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isSelected) 2.2.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        )
    ) {
        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
                    .clip(RoundedCornerShape(11.dp))
                    .background(Brush.verticalGradient(listOf(look.bgTop, look.bgBottom)))
                    .border(
                        width = if (look.isFrostedGlass) 1.dp else 0.5.dp,
                        color = if (look.isFrostedGlass) Color.White.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(11.dp)
                    )
                    .padding(7.dp)
            ) {
                MiniLookStage(look = look)

                if (isActiveOnTv) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.Check,
                            contentDescription = "Active look",
                            tint = Color(0xFF080A0F),
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = look.name,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = look.category,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun MiniLookStage(look: TvLauncherLook) {
    when (look.layoutKind) {
        LauncherLayoutKind.HERO_DOCK -> {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Box(modifier = Modifier.width(34.dp).height(6.dp).clip(RoundedCornerShape(3.dp)).background(Color.White.copy(alpha = 0.75f)))
                    Text("20:45", fontSize = 8.sp, color = Color.White.copy(alpha = 0.9f), fontWeight = FontWeight.Bold)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Brush.horizontalGradient(listOf(look.accent.copy(alpha = 0.55f), look.cardColor)))
                        .border(0.7.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(6.dp))
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                    repeat(5) { idx ->
                        MiniAppDot(color = MINI_TILE_COLORS[idx % MINI_TILE_COLORS.size], focused = idx == 0, accent = look.accent, modifier = Modifier.weight(1f).height(14.dp))
                    }
                }
            }
        }

        LauncherLayoutKind.PROJECTIVY_ROWS -> {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Box(modifier = Modifier.width(26.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(look.accent))
                    Text("9:41", fontSize = 7.sp, color = Color.White.copy(alpha = 0.8f))
                }
                repeat(2) { rowIdx ->
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
                        Box(modifier = Modifier.width(28.dp).height(3.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.55f)))
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxSize()) {
                            repeat(4) { col ->
                                MiniAppDot(
                                    color = MINI_TILE_COLORS[(rowIdx * 3 + col) % MINI_TILE_COLORS.size],
                                    focused = rowIdx == 0 && col == 0,
                                    accent = look.accent,
                                    modifier = Modifier.weight(1f).fillMaxHeight()
                                )
                            }
                        }
                    }
                }
            }
        }

        LauncherLayoutKind.SIX_COLUMNS -> {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(3) { r ->
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
                        repeat(6) { c ->
                            MiniAppDot(
                                color = MINI_TILE_COLORS[(r + c) % MINI_TILE_COLORS.size],
                                focused = r == 0 && c == 0,
                                accent = look.accent,
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            )
                        }
                    }
                }
            }
        }

        LauncherLayoutKind.BIG_CARDS -> {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                Text("My TV", fontSize = 8.sp, color = Color.White, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth().height(34.dp)) {
                    repeat(3) { idx ->
                        MiniAppDot(
                            color = MINI_TILE_COLORS[idx % MINI_TILE_COLORS.size],
                            focused = idx == 0,
                            accent = look.accent,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                    }
                }
            }
        }

        LauncherLayoutKind.BIG_SHELF -> {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1.2f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Brush.linearGradient(listOf(look.accent.copy(alpha = 0.65f), look.cardColor)))
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth().weight(0.9f)) {
                    repeat(4) { idx ->
                        MiniAppDot(MINI_TILE_COLORS[idx % MINI_TILE_COLORS.size], idx == 1, look.accent, Modifier.weight(1f).fillMaxHeight())
                    }
                }
            }
        }

        LauncherLayoutKind.APP_STRIP, LauncherLayoutKind.PHOTO_FRAME -> {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(if (look.layoutKind == LauncherLayoutKind.PHOTO_FRAME) "Album" else "21:10", fontSize = 9.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(look.accent))
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color.Black.copy(alpha = 0.45f))
                        .padding(4.dp)
                ) {
                    repeat(5) { idx ->
                        MiniAppDot(MINI_TILE_COLORS[idx % MINI_TILE_COLORS.size], idx == 0, look.accent, Modifier.weight(1f).height(11.dp))
                    }
                }
            }
        }

        LauncherLayoutKind.DASHBOARD_TELEMETRY -> {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth().height(20.dp)) {
                    Row(
                        modifier = Modifier
                            .weight(1.2f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(5.dp))
                            .background(look.cardColor)
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.Filled.WbSunny, contentDescription = null, tint = look.accent, modifier = Modifier.size(10.dp))
                        Text("24°", fontSize = 8.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(5.dp))
                            .background(look.accent.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("RAM OK", fontSize = 7.sp, color = look.accent, fontWeight = FontWeight.Bold)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth().weight(1f)) {
                    repeat(4) { idx ->
                        MiniAppDot(MINI_TILE_COLORS[idx % MINI_TILE_COLORS.size], idx == 0, look.accent, Modifier.weight(1f).fillMaxHeight())
                    }
                }
            }
        }

        LauncherLayoutKind.QUICK_FIND -> {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color.White.copy(alpha = 0.14f))
                        .padding(horizontal = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = look.accent, modifier = Modifier.size(9.dp))
                    Text("Quick Find...", fontSize = 7.sp, color = Color.White.copy(alpha = 0.8f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth().weight(1f)) {
                    repeat(4) { idx ->
                        MiniAppDot(MINI_TILE_COLORS[idx % MINI_TILE_COLORS.size], idx == 0, look.accent, Modifier.weight(1f).fillMaxHeight())
                    }
                }
            }
        }

        LauncherLayoutKind.SIDEBAR_RAIL -> {
            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Column(
                    modifier = Modifier
                        .width(18.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(5.dp))
                        .background(look.accent.copy(alpha = 0.35f))
                        .padding(3.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    repeat(4) { i ->
                        Box(modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(if (i == 0) look.accent else Color.White.copy(alpha = 0.5f)))
                    }
                }
                Column(modifier = Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(2) { r ->
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                            repeat(3) { c ->
                                MiniAppDot(MINI_TILE_COLORS[(r * 3 + c) % MINI_TILE_COLORS.size], r == 0 && c == 0, look.accent, Modifier.weight(1f).fillMaxHeight())
                            }
                        }
                    }
                }
            }
        }

        LauncherLayoutKind.FOCUS_ZEN -> {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                Text("21:00", fontSize = 13.sp, color = Color.White, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                    repeat(4) { idx ->
                        MiniAppDot(MINI_TILE_COLORS[idx % MINI_TILE_COLORS.size], idx == 1, look.accent, Modifier.weight(1f).height(14.dp))
                    }
                }
            }
        }

        LauncherLayoutKind.APP_GRID -> {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(2) { r ->
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                        repeat(4) { c ->
                            MiniAppDot(
                                color = MINI_TILE_COLORS[(r * 2 + c) % MINI_TILE_COLORS.size],
                                focused = r == 0 && c == 0,
                                accent = look.accent,
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniAppDot(
    color: Color,
    focused: Boolean,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(color.copy(alpha = if (focused) 0.95f else 0.72f))
            .border(
                width = if (focused) 1.3.dp else 0.dp,
                color = if (focused) Color.White else Color.Transparent,
                shape = RoundedCornerShape(4.dp)
            )
    )
}
