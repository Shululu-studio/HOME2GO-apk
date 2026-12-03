package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppLanguage
import com.example.model.AppScreen
import com.example.ui.LocalizedCopy
import com.example.ui.theme.Home2GoTokens

@Composable
fun Home2GoTopHeader(
    isConnected: Boolean,
    isRefreshing: Boolean,
    selectedLanguage: AppLanguage,
    copy: LocalizedCopy,
    onRefresh: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = Home2GoTokens.colors

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = tokens.deepWell,
                    border = BorderStroke(1.dp, tokens.border),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_home2go_mark),
                            contentDescription = stringResource(R.string.cd_home2go_logo),
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.brand_wordmark),
                        style = MaterialTheme.typography.headlineSmall,
                        color = tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.testTag("header_connection_badge")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (isConnected) tokens.cyan else tokens.textSecondary)
                        )
                        Text(
                            text = if (isConnected) copy.connectedBadge else copy.notConnected,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isConnected) tokens.cyan else tokens.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onRefresh,
                    enabled = !isRefreshing,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("header_refresh_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(tokens.deepWell)
                            .border(1.dp, tokens.border, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isRefreshing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = tokens.cyan
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = copy.refreshCd,
                                tint = tokens.cyan,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                LangButton(
                    label = stringResource(R.string.lang_sw_code),
                    cd = stringResource(R.string.lang_sw_cd),
                    isSelected = selectedLanguage == AppLanguage.SW,
                    onClick = { onSelectLanguage(AppLanguage.SW) },
                    modifier = Modifier.testTag("lang_sw_button")
                )
                LangButton(
                    label = stringResource(R.string.lang_en_code),
                    cd = stringResource(R.string.lang_en_cd),
                    isSelected = selectedLanguage == AppLanguage.EN,
                    onClick = { onSelectLanguage(AppLanguage.EN) },
                    modifier = Modifier.testTag("lang_en_button")
                )
            }
        }
        HorizontalDivider(color = tokens.border, thickness = 1.dp)
    }
}

@Composable
private fun LangButton(
    label: String,
    cd: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = Home2GoTokens.colors
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSelected) MaterialTheme.colorScheme.surface else tokens.deepWell)
            .border(
                width = 1.dp,
                color = if (isSelected) tokens.cyan else tokens.border,
                shape = RoundedCornerShape(8.dp)
            )
            .semantics {
                contentDescription = cd
                selected = isSelected
            }
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (isSelected) tokens.cyan else tokens.textSecondary
        )
    }
}

@Composable
fun Home2GoPillBottomBar(
    currentScreen: AppScreen,
    copy: LocalizedCopy,
    onSelectScreen: (AppScreen) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = Home2GoTokens.colors

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = tokens.deepWell,
            border = BorderStroke(1.dp, tokens.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppScreen.entries.forEach { screen ->
                    val isSelected = screen == currentScreen
                    val label = copy.navLabel(screen)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.surface else tokens.deepWell
                            )
                            .border(
                                width = if (isSelected) 1.dp else 0.dp,
                                color = if (isSelected) tokens.cyan else tokens.deepWell,
                                shape = RoundedCornerShape(20.dp)
                            )
                            .semantics {
                                contentDescription = label
                                selected = isSelected
                            }
                            .clickable(role = Role.Tab) { onSelectScreen(screen) }
                            .padding(vertical = 6.dp, horizontal = 2.dp)
                            .testTag("nav_${screen.name.lowercase()}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = screenIcon(screen, isSelected),
                            contentDescription = null,
                            tint = if (isSelected) tokens.cyan else tokens.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) tokens.cyan else tokens.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun Home2GoNavRail(
    currentScreen: AppScreen,
    copy: LocalizedCopy,
    onSelectScreen: (AppScreen) -> Unit
) {
    val tokens = Home2GoTokens.colors

    NavigationRail(
        containerColor = tokens.deepWell
    ) {
        AppScreen.entries.forEach { screen ->
            val isSelected = screen == currentScreen
            NavigationRailItem(
                selected = isSelected,
                onClick = { onSelectScreen(screen) },
                modifier = Modifier.testTag("rail_${screen.name.lowercase()}"),
                icon = {
                    Icon(
                        imageVector = screenIcon(screen, isSelected),
                        contentDescription = copy.navLabel(screen)
                    )
                },
                label = {
                    Text(
                        text = copy.navLabel(screen),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = tokens.cyan,
                    selectedTextColor = tokens.cyan,
                    indicatorColor = MaterialTheme.colorScheme.surface,
                    unselectedIconColor = tokens.textSecondary,
                    unselectedTextColor = tokens.textSecondary
                )
            )
        }
    }
}

private fun screenIcon(screen: AppScreen, selected: Boolean): ImageVector = when (screen) {
    AppScreen.OVERVIEW -> if (selected) Icons.Rounded.Dashboard else Icons.Outlined.Dashboard
    AppScreen.SPEED -> if (selected) Icons.Rounded.Speed else Icons.Outlined.Speed
    AppScreen.DEVICES -> if (selected) Icons.Rounded.Devices else Icons.Outlined.Devices
    AppScreen.PAIRING -> if (selected) Icons.Rounded.Link else Icons.Outlined.Link
    AppScreen.SETTINGS -> if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings
}
