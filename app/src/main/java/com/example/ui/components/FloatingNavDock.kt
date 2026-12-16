package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DamasTheme

enum class HomeDockTab(
    val labelEs: String,
    val tag: String
) {
    PLAY("Jugar", "dock_tab_play"),
    APPEARANCE("Apariencia", "dock_tab_appearance"),
    PROFILE("Perfil", "dock_tab_profile")
}

/**
 * Floating 3-option Flat Design capsule dock shared across Home (Jugar), Apariencia, and Perfil.
 * Solid surface color + 1dp subtle border, pill radius (999dp), active accent icon & bottom dot.
 */
@Composable
fun FloatingNavDock(
    selectedTab: HomeDockTab,
    onSelectTab: (HomeDockTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val ui = DamasTheme.palette
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = ui.bgCardBottom,
            border = BorderStroke(1.dp, ui.borderSubtle),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = Modifier
                .widthIn(max = 380.dp)
                .fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DockItemButton(
                    label = HomeDockTab.PLAY.labelEs,
                    icon = Icons.Rounded.Star,
                    selected = selectedTab == HomeDockTab.PLAY,
                    onClick = { onSelectTab(HomeDockTab.PLAY) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag(HomeDockTab.PLAY.tag)
                )
                DockItemButton(
                    label = HomeDockTab.APPEARANCE.labelEs,
                    icon = Icons.Rounded.Palette,
                    selected = selectedTab == HomeDockTab.APPEARANCE,
                    onClick = { onSelectTab(HomeDockTab.APPEARANCE) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag(HomeDockTab.APPEARANCE.tag)
                )
                DockItemButton(
                    label = HomeDockTab.PROFILE.labelEs,
                    icon = Icons.Rounded.EmojiEvents,
                    selected = selectedTab == HomeDockTab.PROFILE,
                    onClick = { onSelectTab(HomeDockTab.PROFILE) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag(HomeDockTab.PROFILE.tag)
                )
            }
        }
    }
}

@Composable
private fun DockItemButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ui = DamasTheme.palette
    Column(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) ui.accent else ui.textSecondary,
            modifier = Modifier.size(21.dp)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) ui.textPrimary else ui.textSecondary,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .size(if (selected) 4.dp else 0.dp)
                .clip(CircleShape)
                .background(ui.accent)
        )
    }
}
