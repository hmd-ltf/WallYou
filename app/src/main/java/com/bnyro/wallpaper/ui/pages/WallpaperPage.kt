package com.bnyro.wallpaper.ui.pages

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.bnyro.wallpaper.R
import com.bnyro.wallpaper.ui.components.NothingHere
import com.bnyro.wallpaper.ui.components.ShimmerGrid
import com.bnyro.wallpaper.ui.components.WallpaperGrid
import com.bnyro.wallpaper.ui.components.WallpaperPageView
import com.bnyro.wallpaper.ui.components.dialogs.FilterDialog
import com.bnyro.wallpaper.ui.models.MainModel
import kotlinx.coroutines.CancellationException
import net.youapps.wallpaper_apis.WallpaperApi
import kotlin.random.Random

@Composable
fun WallpaperPage(
    viewModel: MainModel
) {
    val context = LocalContext.current
    var showFilterDialog by remember {
        mutableStateOf(false)
    }

    var selectedIndex by rememberSaveable { mutableStateOf<Int?>(null) }

    var fetchedWallpapers by rememberSaveable {
        mutableStateOf(false)
    }

    fun fetchMoreWallpapers() {
        viewModel.fetchWallpapers { exception, responsibleApi ->
            // suppress errors when a request is cancelled by user navigation
            if (exception !is CancellationException) {
                Toast.makeText(
                    context,
                    "${responsibleApi.name}: ${exception.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    LaunchedEffect(Unit) {
        // prevent loading the same page a second time
        if (fetchedWallpapers) return@LaunchedEffect

        viewModel.clearWallpapers()
        fetchMoreWallpapers()

        fetchedWallpapers = true
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
    ) {
        if (viewModel.wallpapers.isNotEmpty()) {
            WallpaperGrid(
                viewModel = viewModel,
                wallpapers = viewModel.wallpapers,
                onClickWallpaper = {
                    selectedIndex = it
                },
                contentPadding = WallpaperPageDefaults.gridContentPadding
            ) {
                fetchMoreWallpapers()
            }
            selectedIndex?.let {
                WallpaperPageView(initialPage = it, wallpapers = viewModel.wallpapers) {
                    selectedIndex = null
                }
            }

            // sources without their own search may not find more matches in the next few pages
            if (!viewModel.isLoading && viewModel.lastPageEmpty && viewModel.hasMoreResults) {
                ExtendedFloatingActionButton(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp),
                    onClick = { fetchMoreWallpapers() },
                    icon = { Icon(Icons.Default.Search, contentDescription = null) },
                    text = { Text(stringResource(R.string.search_further)) }
                )
            }
        } else if (viewModel.isLoading || !fetchedWallpapers) {
            ShimmerGrid()
        } else if (viewModel.loadingFailed) {
            NothingHere(
                text = stringResource(R.string.loading_failed),
                icon = Icons.Default.CloudOff
            ) {
                Button(onClick = { fetchMoreWallpapers() }) {
                    Text(stringResource(R.string.try_again))
                }
            }
        } else {
            val hasTags = viewModel.api.selectedTags.isNotEmpty()
            NothingHere(
                text = stringResource(R.string.no_wallpapers_found),
                icon = Icons.Default.SearchOff,
                description = when {
                    !hasTags -> null
                    viewModel.api.tagSearch == WallpaperApi.TagSearch.LOCAL ->
                        stringResource(R.string.no_wallpapers_found_local_desc, viewModel.api.name)
                    else -> stringResource(R.string.no_wallpapers_found_desc)
                }
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (viewModel.hasMoreResults) {
                        Button(onClick = { fetchMoreWallpapers() }) {
                            Text(stringResource(R.string.search_further))
                        }
                    }
                    OutlinedButton(onClick = { showFilterDialog = true }) {
                        Text(stringResource(R.string.filter))
                    }
                }
            }
        }

        WallpaperPageFabs(
            modifier = Modifier.align(Alignment.BottomEnd),
            showFilter = viewModel.api.availableFilters.isNotEmpty() ||
                viewModel.api.supportsTags ||
                viewModel.api.requiresCommunityName,
            onShuffle = {
                selectedIndex =
                    if (viewModel.wallpapers.isNotEmpty()) Random.nextInt(viewModel.wallpapers.size) else null
            },
            onFilter = { showFilterDialog = true }
        )

        if (showFilterDialog) {
            FilterDialog(
                api = viewModel.api
            ) { changed ->
                showFilterDialog = false
                if (changed) {
                    viewModel.clearWallpapers()
                    fetchMoreWallpapers()
                }
            }
        }
    }
}

/** The Shuffle and Filter buttons in the bottom right corner. */
@Composable
fun WallpaperPageFabs(
    modifier: Modifier = Modifier,
    showFilter: Boolean,
    onShuffle: () -> Unit,
    onFilter: () -> Unit
) {
    Column(
        modifier = modifier
            .padding(16.dp)
            .testTag(WallpaperPageDefaults.FAB_COLUMN_TAG),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        SmallFloatingActionButton(
            onClick = onShuffle,
            containerColor = MaterialTheme.colorScheme.tertiaryContainer
        ) {
            Icon(
                imageVector = Icons.Default.Shuffle,
                contentDescription = null
            )
        }

        if (showFilter) {
            FloatingActionButton(onClick = onFilter) {
                Icon(
                    imageVector = Icons.Default.FilterList,
                    contentDescription = null
                )
            }
        }
    }
}

object WallpaperPageDefaults {
    const val FAB_COLUMN_TAG = "wallpaper_page_fabs"

    /**
     * Space below the last row of the grid, so that it can be scrolled clear of the
     * Shuffle and Filter buttons (16 dp padding + 40 dp + 4 dp + 56 dp, plus space) and the tiles' hearts stay reachable.
     */
    val gridContentPadding = PaddingValues(start = 8.dp, top = 8.dp, end = 8.dp, bottom = 136.dp)
}
