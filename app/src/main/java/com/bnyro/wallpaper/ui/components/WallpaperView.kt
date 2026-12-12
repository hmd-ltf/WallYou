package com.bnyro.wallpaper.ui.components

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import coil3.compose.rememberAsyncImagePainter
import coil3.toBitmap
import com.bnyro.wallpaper.R
import com.bnyro.wallpaper.db.DatabaseHolder.Database
import com.bnyro.wallpaper.db.obj.Wallpaper
import com.bnyro.wallpaper.enums.MultiState
import com.bnyro.wallpaper.ext.rememberZoomState
import com.bnyro.wallpaper.ext.zoomArea
import com.bnyro.wallpaper.ext.zoomImage
import com.bnyro.wallpaper.ui.components.bottombar.WallpaperToolbar
import com.bnyro.wallpaper.ui.components.bottombar.WallpaperViewTopBar
import com.bnyro.wallpaper.ui.components.dialogs.FavoriteTagsDialog
import com.bnyro.wallpaper.ui.components.dialogs.MultiStateDialog
import com.bnyro.wallpaper.ui.components.infosheet.WallpaperInfoSheet
import com.bnyro.wallpaper.ui.models.WallpaperHelperModel
import com.bnyro.wallpaper.util.FavoritesHelper
import com.bnyro.wallpaper.util.ImageFilters
import com.bnyro.wallpaper.util.ImageHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant

@Composable
fun WallpaperView(
    wallpaper: Wallpaper,
    showUiState: () -> MutableState<Boolean>,
    onClickBack: () -> Unit,
    wallpaperHelperModel: WallpaperHelperModel = viewModel(factory = WallpaperHelperModel.Factory)
) {
    val context = LocalContext.current

    var showUi by showUiState()
    var showEditView by remember { mutableStateOf(false) }
    var showInfoSheet by remember { mutableStateOf(false) }
    var showModeSelection by remember { mutableStateOf(false) }
    var showPreview by remember { mutableStateOf(false) }
    var showThemeSheet by remember { mutableStateOf(false) }
    var showTagsDialog by remember { mutableStateOf(false) }
    val storedWallpaper by remember(wallpaper.imgSrc) {
        Database.favoritesDao().findByImgSrcFlow(wallpaper.imgSrc)
    }.collectAsState(initial = null)
    var liked by remember { mutableStateOf(false) }
    LaunchedEffect(storedWallpaper) {
        liked = storedWallpaper?.favorite == true
    }

    var cachedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val imageFilters by ImageFilters.rememberStored()

    val saveImageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/png")
    ) {
        wallpaperHelperModel.saveWallpaper(
            cachedBitmap ?: return@rememberLauncherForActivityResult,
            uri = it
        )
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                detectTapGestures {
                    showUi = !showUi
                }
            },
        contentAlignment = Alignment.Center
    ) {
        val zoomState = rememberZoomState()

        val alpha by animateFloatAsState(
            targetValue = if (showUi) 0.5f else 0f,
            label = "backgroundAlpha",
            animationSpec = tween(500)
        )
        AsyncImage(
            model = ImageHelper.buildRequest(context, wallpaper.preview),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier
                .fillMaxSize()
                .blur(50.dp)
                .alpha(alpha)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .zoomArea(zoomState),
            contentAlignment = Alignment.Center
        ) {
            val lowRes = rememberAsyncImagePainter(
                model = ImageHelper.buildRequest(context, wallpaper.preview),
                onSuccess = {
                    if (cachedBitmap == null) cachedBitmap = it.result.image.toBitmap()
                }
            )
            AsyncImage(
                model = ImageHelper.buildRequest(context, wallpaper.fullImage),
                contentDescription = stringResource(id = R.string.wallpaper),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .zoomImage(zoomState),
                placeholder = lowRes,
                // show when image fails to load
                error = lowRes,
                onSuccess = {
                    cachedBitmap = it.result.image.toBitmap()
                }
            )
            AnimatedVisibility(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                visible = showUi
            ) {
                Column {
                    WallpaperViewTopBar(
                        onClickBack = onClickBack,
                        onClickInfo = {
                            showInfoSheet = true
                        },
                        onClickTags = if (liked) {
                            { showTagsDialog = true }
                        } else {
                            null
                        },
                        tagCount = storedWallpaper?.tags?.size ?: 0,
                        title = wallpaper.title ?: stringResource(id = R.string.wallpaper)
                    )
                    // the Edit filters stay on for every wallpaper, so make that visible
                    FiltersOnBanner(
                        filters = imageFilters,
                        onReset = { ImageFilters.reset() },
                        onClick = { showEditView = true },
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }
            val scope = rememberCoroutineScope()

            WallpaperToolbar(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 30.dp),
                expanded = showUi,
                onClickEdit = {
                    showEditView = true
                },
                onClickWallpaper = {
                    showModeSelection = true
                },
                onClickPreview = {
                    showPreview = true
                },
                onClickTheme = {
                    showThemeSheet = true
                },
                onClickDownload = {
                    val prefix = wallpaper.title ?: wallpaper.category ?: wallpaper.author
                    val timeStamp = Instant.now().epochSecond
                    saveImageLauncher.launch("$prefix-$timeStamp.png")
                },
                onClickFavourite = {
                    liked = !liked
                    scope.launch(Dispatchers.IO) {
                        if (!liked) {
                            FavoritesHelper.removeFromFavorites(context, wallpaper)
                        } else {
                            FavoritesHelper.addToFavorites(context, wallpaper)
                        }
                    }
                },
                isFavourite = liked
            )
        }

        cachedBitmap?.takeIf { showEditView }?.let { cachedBitmap ->
            WallpaperFilterEditor(
                wallpaper = wallpaper,
                bitmap = cachedBitmap,
                wallpaperHelperModel = wallpaperHelperModel
            ) {
                showEditView = false
            }
        }
    }
    if (showPreview) {
        WallpaperPreview(
            wallpaper = wallpaper,
            onApply = {
                showPreview = false
                showModeSelection = true
            },
            onDismissRequest = { showPreview = false }
        )
    }
    if (showThemeSheet) {
        WallpaperThemeSheet(
            bitmap = cachedBitmap,
            onDismissRequest = { showThemeSheet = false }
        )
    }
    if (showTagsDialog) {
        val scope = rememberCoroutineScope()
        var allTags by remember { mutableStateOf(listOf<String>()) }
        LaunchedEffect(Unit) {
            allTags = withContext(Dispatchers.IO) {
                FavoritesHelper.getAllTags(Database.favoritesDao().getFavorites())
            }
        }

        FavoriteTagsDialog(
            initialTags = storedWallpaper?.tags.orEmpty(),
            suggestions = allTags,
            onDismissRequest = { showTagsDialog = false },
            onSave = { tags ->
                scope.launch(Dispatchers.IO) {
                    Database.favoritesDao().setTags(wallpaper.imgSrc, tags)
                }
            }
        )
    }
    if (showInfoSheet) {
        WallpaperInfoSheet(onDismissRequest = { showInfoSheet = false }, wallpaper = wallpaper)
    }
    cachedBitmap?.takeIf { showModeSelection }?.let { cachedBitmap ->
        ApplyWallpaperDialog(
            wallpaper,
            cachedBitmap,
            wallpaperHelperModel,
            onDismissRequest = { showModeSelection = false }
        )
    }

    MultiStateDialog(
        state = wallpaperHelperModel.saveWallpaperState,
        title = stringResource(R.string.saving_wallpaper)
    ) {
        wallpaperHelperModel.saveWallpaperState = MultiState.IDLE
    }
    MultiStateDialog(
        state = wallpaperHelperModel.setWallpaperState,
        title = stringResource(R.string.applying_wallpaper)
    ) {
        wallpaperHelperModel.setWallpaperState = MultiState.IDLE
    }
}

