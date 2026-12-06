package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.BookmarkEntity
import com.example.data.model.BrowserSettings
import com.example.data.model.QuickShortcut
import com.example.ui.BrowserDestination
import com.example.ui.theme.LocalNovaAccents
import java.util.Calendar

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomePage(
    settings: BrowserSettings,
    bookmarks: List<BookmarkEntity>,
    shortcuts: List<QuickShortcut>,
    onSearchSubmit: (String) -> Unit,
    onNavigateDestination: (BrowserDestination) -> Unit,
    onToggleQuickShortcuts: (Boolean) -> Unit,
) {
    val accents = LocalNovaAccents.current
    var homeQuery by remember { mutableStateOf("") }

    val transition = rememberInfiniteTransition(label = "nova_glow")
    val glowAlpha by transition.animateFloat(
        initialValue = 0.28f,
        targetValue = 0.52f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "glow_alpha",
    )

    val greetingText = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour < 12 -> "Good morning — Browse without a trace"
            hour < 18 -> "Good afternoon — Always Private"
            else -> "Good evening — Save Nothing"
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        if (accents.isDark) {
            Image(
                painter = painterResource(id = R.drawable.img_nova_backdrop_1796468640617),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.32f),
            )
        }

        // Subtle atmospheric gradient overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            accents.glowSecondary.copy(alpha = glowAlpha * 0.25f),
                            accents.glowPrimary.copy(alpha = glowAlpha * 0.14f),
                            Color.Transparent,
                        ),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier.widthIn(max = 640.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Privacy Status Pill
                Surface(
                    shape = CircleShape,
                    color = accents.glassSurface,
                    border = BorderStroke(1.dp, accents.glassBorder),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onNavigateDestination(BrowserDestination.PRIVACY) }
                        .testTag("home_privacy_pill"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            tint = accents.secureColor,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Always Private • Save Nothing",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Emblem + TX NOVA Brand Mark
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFF050C1F),
                    border = BorderStroke(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(listOf(accents.glowPrimary, accents.glowSecondary)),
                    ),
                    shadowElevation = 12.dp,
                    modifier = Modifier.size(76.dp),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.tx_nova_icon_fg_1796468639472),
                        contentDescription = "TX NOVA Logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "TX NOVA",
                    style = MaterialTheme.typography.displayLarge.copy(
                        brush = Brush.linearGradient(
                            listOf(accents.glowPrimary, accents.glowSecondary),
                        ),
                    ),
                    textAlign = TextAlign.Center,
                )

                Text(
                    text = "A Browser by Metrix Studio",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                if (settings.showGreeting) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = greetingText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }

                Spacer(modifier = Modifier.height(26.dp))

                // Large DuckDuckGo Search Bar
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .testTag("home_search_bar"),
                    shape = RoundedCornerShape(20.dp),
                    color = accents.glassSurface,
                    border = BorderStroke(
                        width = 1.5.dp,
                        brush = Brush.horizontalGradient(listOf(accents.glowPrimary, accents.glowSecondary)),
                    ),
                    shadowElevation = 8.dp,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = accents.glowPrimary,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (homeQuery.isEmpty()) {
                                Text(
                                    text = "Search privately with ${settings.searchEngine.displayName} or type URL",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            BasicTextField(
                                value = homeQuery,
                                onValueChange = { homeQuery = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                ),
                                cursorBrush = SolidColor(accents.glowPrimary),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Uri,
                                    imeAction = ImeAction.Search,
                                ),
                                keyboardActions = KeyboardActions(
                                    onSearch = {
                                        if (homeQuery.isNotBlank()) {
                                            onSearchSubmit(homeQuery)
                                        }
                                    },
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("home_search_input"),
                            )
                        }
                        if (homeQuery.isNotBlank()) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .clickable { onSearchSubmit(homeQuery) }
                                    .testTag("home_search_submit"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = "Search",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                // Quick Navigation Tiles (Bookmarks, Downloads, Privacy, Settings)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HomeActionChip(
                        icon = Icons.Default.Bookmark,
                        label = "Bookmarks (${bookmarks.size})",
                        onClick = { onNavigateDestination(BrowserDestination.BOOKMARKS) },
                        testTag = "home_bookmarks_chip",
                    )
                    HomeActionChip(
                        icon = Icons.Default.Download,
                        label = "Downloads",
                        onClick = { onNavigateDestination(BrowserDestination.DOWNLOADS) },
                        testTag = "home_downloads_chip",
                    )
                    HomeActionChip(
                        icon = Icons.Default.Shield,
                        label = "Privacy",
                        onClick = { onNavigateDestination(BrowserDestination.PRIVACY) },
                        testTag = "home_privacy_chip",
                    )
                    HomeActionChip(
                        icon = Icons.Default.Settings,
                        label = "Settings",
                        onClick = { onNavigateDestination(BrowserDestination.SETTINGS) },
                        testTag = "home_settings_chip",
                    )
                }

                // Quick Bookmarks Strip (intentionally separate local bookmarks)
                if (bookmarks.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(26.dp))
                    SectionHeader(
                        title = "Saved Bookmarks",
                        actionLabel = "Manage",
                        onAction = { onNavigateDestination(BrowserDestination.BOOKMARKS) },
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        bookmarks.take(6).forEach { bookmark ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = accents.glassSurface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onSearchSubmit(bookmark.url) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Bookmark,
                                        contentDescription = null,
                                        tint = accents.glowPrimary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = bookmark.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                // Frequently Visited / Quick Shortcuts — only visible when user explicitly enables
                Spacer(modifier = Modifier.height(24.dp))
                if (settings.showQuickShortcuts) {
                    SectionHeader(
                        title = "Quick Shortcuts",
                        actionLabel = "Hide",
                        onAction = { onToggleQuickShortcuts(false) },
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        shortcuts.forEach { shortcut ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = accents.glassSurface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .widthIn(min = 140.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onSearchSubmit(shortcut.url) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Public,
                                        contentDescription = null,
                                        tint = accents.glowSecondary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = shortcut.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1,
                                        )
                                        Text(
                                            text = shortcut.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Shortcuts hidden for privacy",
                                    style = MaterialTheme.typography.labelLarge,
                                )
                                Text(
                                    text = "TX NOVA never records browsing history. Enable optional starter shortcuts anytime.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Enable",
                                style = MaterialTheme.typography.labelLarge,
                                color = accents.glowPrimary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onToggleQuickShortcuts(true) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("enable_shortcuts_button"),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeActionChip(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String,
) {
    val accents = LocalNovaAccents.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = accents.glassSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accents.glowPrimary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String,
    onAction: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = actionLabel,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onAction)
                .padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}
