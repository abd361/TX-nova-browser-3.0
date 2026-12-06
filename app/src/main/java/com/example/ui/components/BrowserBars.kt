package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.BrowserTab
import com.example.data.model.SearchEngine
import com.example.ui.BrowserDestination
import com.example.ui.theme.LocalNovaAccents

@Composable
fun BrowserTopBar(
    activeTab: BrowserTab,
    tabCount: Int,
    addressInput: String,
    isAddressFocused: Boolean,
    suggestions: List<String>,
    searchEngine: SearchEngine,
    isBookmarked: Boolean,
    isCompactLayout: Boolean,
    onAddressChanged: (String) -> Unit,
    onAddressFocusChanged: (Boolean) -> Unit,
    onSubmitUrl: (String) -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReloadOrStop: () -> Unit,
    onHome: () -> Unit,
    onNewTab: () -> Unit,
    onOpenTabSwitcher: () -> Unit,
    onBookmarkClick: () -> Unit,
    onToggleDesktopSite: () -> Unit,
    onToggleFullScreen: () -> Unit,
    onNavigateDestination: (BrowserDestination) -> Unit,
) {
    val accents = LocalNovaAccents.current
    val focusManager = LocalFocusManager.current
    var menuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.96f))
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (!isCompactLayout) {
                IconButton(
                    onClick = onBack,
                    enabled = activeTab.canGoBack || !activeTab.isHomePage,
                    modifier = Modifier.testTag("desktop_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                    )
                }
                IconButton(
                    onClick = onForward,
                    enabled = activeTab.canGoForward,
                    modifier = Modifier.testTag("desktop_forward_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = stringResource(R.string.cd_forward),
                    )
                }
                IconButton(
                    onClick = onReloadOrStop,
                    enabled = !activeTab.isHomePage,
                    modifier = Modifier.testTag("desktop_reload_button"),
                ) {
                    Icon(
                        imageVector = if (activeTab.isLoading) Icons.Default.Close else Icons.Default.Refresh,
                        contentDescription = if (activeTab.isLoading) stringResource(R.string.cd_stop) else stringResource(R.string.cd_reload),
                    )
                }
                IconButton(
                    onClick = onHome,
                    modifier = Modifier.testTag("desktop_home_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Home,
                        contentDescription = stringResource(R.string.cd_home),
                    )
                }
            }

            // Address / Search Omnibox
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("omnibox_container"),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(
                    width = 1.dp,
                    brush = if (isAddressFocused) {
                        Brush.horizontalGradient(listOf(accents.glowPrimary, accents.glowSecondary))
                    } else {
                        SolidColor(MaterialTheme.colorScheme.outlineVariant)
                    },
                ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = when {
                            activeTab.isHomePage -> Icons.Default.Shield
                            activeTab.isSslSecure -> Icons.Default.Lock
                            else -> Icons.Outlined.Public
                        },
                        contentDescription = null,
                        tint = when {
                            activeTab.isHomePage -> accents.glowPrimary
                            activeTab.isSslSecure -> accents.secureColor
                            else -> accents.warningColor
                        },
                        modifier = Modifier
                            .size(18.dp)
                            .clickable(enabled = activeTab.isHomePage) {
                                onNavigateDestination(BrowserDestination.PRIVACY)
                            },
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (addressInput.isEmpty()) {
                            Text(
                                text = "Search ${searchEngine.displayName} or enter URL",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        BasicTextField(
                            value = addressInput,
                            onValueChange = onAddressChanged,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Uri,
                                imeAction = ImeAction.Go,
                            ),
                            keyboardActions = KeyboardActions(
                                onGo = {
                                    focusManager.clearFocus()
                                    onSubmitUrl(addressInput)
                                },
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("address_bar_input")
                                .onFocusChanged { focusState ->
                                    onAddressFocusChanged(focusState.isFocused)
                                },
                        )
                    }

                    if (isAddressFocused && addressInput.isNotEmpty()) {
                        IconButton(
                            onClick = { onAddressChanged("") },
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("clear_url_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.cd_clear_url),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    } else if (!activeTab.isHomePage) {
                        IconButton(
                            onClick = onBookmarkClick,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("omnibox_bookmark_button"),
                        ) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = stringResource(R.string.cd_bookmark_page),
                                tint = if (isBookmarked) accents.glowPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        if (isCompactLayout) {
                            IconButton(
                                onClick = onReloadOrStop,
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("omnibox_reload_button"),
                            ) {
                                Icon(
                                    imageVector = if (activeTab.isLoading) Icons.Default.Close else Icons.Default.Refresh,
                                    contentDescription = if (activeTab.isLoading) stringResource(R.string.cd_stop) else stringResource(R.string.cd_reload),
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (!isCompactLayout) {
                IconButton(
                    onClick = onNewTab,
                    modifier = Modifier.testTag("desktop_new_tab_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = stringResource(R.string.cd_new_tab),
                    )
                }
                TabCountButton(
                    count = tabCount,
                    onClick = onOpenTabSwitcher,
                    modifier = Modifier.testTag("desktop_tab_switcher_button"),
                )
                IconButton(
                    onClick = { onNavigateDestination(BrowserDestination.BOOKMARKS) },
                    modifier = Modifier.testTag("desktop_bookmarks_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.BookmarkBorder,
                        contentDescription = stringResource(R.string.cd_bookmarks),
                    )
                }
                IconButton(
                    onClick = { onNavigateDestination(BrowserDestination.DOWNLOADS) },
                    modifier = Modifier.testTag("desktop_downloads_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = stringResource(R.string.cd_downloads),
                    )
                }
            }

            // Three-dot overflow menu
            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.testTag("overflow_menu_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = stringResource(R.string.cd_menu),
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                ) {
                    DropdownMenuItem(
                        text = { Text("New Private Tab") },
                        leadingIcon = { Icon(Icons.Default.Add, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onNewTab()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Bookmarks") },
                        leadingIcon = { Icon(Icons.Outlined.BookmarkBorder, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onNavigateDestination(BrowserDestination.BOOKMARKS)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Downloads") },
                        leadingIcon = { Icon(Icons.Default.Download, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onNavigateDestination(BrowserDestination.DOWNLOADS)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Privacy Dashboard") },
                        leadingIcon = { Icon(Icons.Outlined.Shield, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onNavigateDestination(BrowserDestination.PRIVACY)
                        },
                    )
                    DropdownMenuItem(
                        text = {
                            Text(if (activeTab.isDesktopMode) "Mobile Site" else "Desktop Site")
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Default.DesktopWindows,
                                contentDescription = null,
                                tint = if (activeTab.isDesktopMode) accents.glowPrimary else MaterialTheme.colorScheme.onSurface,
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onToggleDesktopSite()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Full-Screen Mode") },
                        leadingIcon = { Icon(Icons.Default.Fullscreen, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onToggleFullScreen()
                        },
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("Settings") },
                        leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onNavigateDestination(BrowserDestination.SETTINGS)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("About TX NOVA") },
                        leadingIcon = { Icon(Icons.Outlined.Info, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onNavigateDestination(BrowserDestination.ABOUT)
                        },
                    )
                }
            }
        }

        // Real page load progress bar
        AnimatedVisibility(
            visible = !activeTab.isHomePage && activeTab.isLoading,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            LinearProgressIndicator(
                progress = { (activeTab.progress.coerceIn(5, 100)) / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp),
                color = accents.glowPrimary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )
        }

        // Live DuckDuckGo search suggestions dropdown
        if (isAddressFocused && suggestions.isNotEmpty()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 6.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    suggestions.forEach { suggestion ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    focusManager.clearFocus()
                                    onSubmitUrl(suggestion)
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = accents.glowPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = suggestion,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    }
}

@Composable
fun BrowserBottomBar(
    activeTab: BrowserTab,
    tabCount: Int,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onHome: () -> Unit,
    onNewTab: () -> Unit,
    onOpenTabSwitcher: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
        tonalElevation = 3.dp,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBack,
                enabled = activeTab.canGoBack || !activeTab.isHomePage,
                modifier = Modifier.testTag("bottom_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                )
            }
            IconButton(
                onClick = onForward,
                enabled = activeTab.canGoForward,
                modifier = Modifier.testTag("bottom_forward_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = stringResource(R.string.cd_forward),
                )
            }
            IconButton(
                onClick = onHome,
                modifier = Modifier.testTag("bottom_home_button"),
            ) {
                Icon(
                    imageVector = Icons.Default.Home,
                    contentDescription = stringResource(R.string.cd_home),
                )
            }
            IconButton(
                onClick = onNewTab,
                modifier = Modifier.testTag("bottom_new_tab_button"),
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(R.string.cd_new_tab),
                )
            }
            TabCountButton(
                count = tabCount,
                onClick = onOpenTabSwitcher,
                modifier = Modifier.testTag("bottom_tab_switcher_button"),
            )
        }
    }
}

@Composable
fun TabCountButton(
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accents = LocalNovaAccents.current
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .padding(8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(RoundedCornerShape(8.dp))
                .border(
                    width = 1.8.dp,
                    brush = Brush.linearGradient(listOf(accents.glowPrimary, accents.glowSecondary)),
                    shape = RoundedCornerShape(8.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (count > 99) "99+" else count.toString(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
