package com.example.urcast.components

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * A tappable star that reflects and toggles whether a weather station is a
 * favourite. The button consumes the tap so it can sit inside rows that are
 * themselves clickable without opening them.
 *
 * @param isFavourite whether the station is currently favourited.
 * @param onToggle invoked when the user taps the star.
 * @param enabled when false the star is shown dimmed and does not respond.
 * @param size the icon size.
 * @param tint colour of the outline (non-favourite) star.
 * @param activeTint colour of the filled (favourite) star.
 */
@Composable
fun FavouriteStarButton(
    isFavourite: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = 24.dp,
    tint: Color = LocalContentColor.current,
    activeTint: Color = MaterialTheme.colorScheme.primary
) {
    IconButton(
        onClick = onToggle,
        enabled = enabled,
        modifier = modifier
    ) {
        Icon(
            imageVector = if (isFavourite) {
                Icons.Filled.Star
            } else {
                Icons.Outlined.StarOutline
            },
            contentDescription = if (isFavourite) {
                "Remove from favourites"
            } else {
                "Add to favourites"
            },
            tint = when {
                !enabled -> tint.copy(alpha = 0.38f)
                isFavourite -> activeTint
                else -> tint
            },
            modifier = Modifier.size(size)
        )
    }
}
