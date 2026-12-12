package com.bnyro.wallpaper.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.bnyro.wallpaper.R
import com.bnyro.wallpaper.util.ImageFilters

const val FILTERS_ON_BANNER_TAG = "filters_on_banner"

/**
 * Shows that the global Edit filters are on, because they're also used for later wallpapers
 * and by the wallpaper changer. Shows nothing when no filter is on.
 */
@Composable
fun FiltersOnBanner(
    filters: ImageFilters,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
    showDescription: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    if (!filters.isActive) return

    val context = LocalContext.current
    Surface(
        modifier = modifier.testTag(FILTERS_ON_BANNER_TAG),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
    ) {
        Row(
            modifier = Modifier
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoFixHigh,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f, fill = false)) {
                Text(
                    text = stringResource(R.string.filters_on, filters.describe(context)),
                    style = MaterialTheme.typography.labelLarge
                )
                if (showDescription) {
                    Text(
                        text = stringResource(R.string.filters_on_desc),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            TextButton(onClick = onReset) {
                Text(stringResource(R.string.reset))
            }
        }
    }
}
