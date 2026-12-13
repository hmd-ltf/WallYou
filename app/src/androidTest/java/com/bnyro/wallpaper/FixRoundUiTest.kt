package com.bnyro.wallpaper

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performScrollToIndex
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bnyro.wallpaper.db.obj.Wallpaper
import com.bnyro.wallpaper.enums.MultiState
import com.bnyro.wallpaper.enums.ResizeMethod
import com.bnyro.wallpaper.ui.components.FILTERS_ON_BANNER_TAG
import com.bnyro.wallpaper.ui.components.GRID_HEART_TAG
import com.bnyro.wallpaper.ui.components.PREVIEW_CLOCK_TAG
import com.bnyro.wallpaper.ui.components.WallpaperFilterEditor
import com.bnyro.wallpaper.ui.components.WallpaperGrid
import com.bnyro.wallpaper.ui.components.WallpaperPreview
import com.bnyro.wallpaper.ui.models.MainModel
import com.bnyro.wallpaper.ui.models.WallpaperHelperModel
import com.bnyro.wallpaper.ui.pages.WallpaperPageDefaults
import com.bnyro.wallpaper.ui.pages.WallpaperPageFabs
import com.bnyro.wallpaper.util.ImageFilters
import com.bnyro.wallpaper.util.Preferences
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** UI checks for the layout and Edit issues found when testing v19.0. */
@RunWith(AndroidJUnit4::class)
class FixRoundUiTest {
    @get:Rule
    val rule = createComposeRule()

    private val app = ApplicationProvider.getApplicationContext<App>()
    private val wallpaper = Wallpaper(imgSrc = "file:///nonexistent/wallpaper.jpg")

    @Before
    @After
    fun resetFilters() {
        ImageFilters.reset()
        Preferences.edit { remove(Preferences.resizeMethodKey) }
    }

    private fun bounds(tag: String): Rect = rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    @Test
    fun previewCloseButtonDoesNotCoverTheClock() {
        rule.setContent {
            MaterialTheme { WallpaperPreview(wallpaper = wallpaper, onApply = {}, onDismissRequest = {}) }
        }
        val close = rule.onNodeWithContentDescription(app.getString(R.string.go_back))
            .fetchSemanticsNode().boundsInRoot

        // home screen mock-up (the default), then the lock screen
        assertFalse("home: $close overlaps ${bounds(PREVIEW_CLOCK_TAG)}", close.overlaps(bounds(PREVIEW_CLOCK_TAG)))
        rule.onNodeWithText(app.getString(R.string.lockscreen)).performClick()
        rule.waitForIdle()
        assertFalse("lock: $close overlaps ${bounds(PREVIEW_CLOCK_TAG)}", close.overlaps(bounds(PREVIEW_CLOCK_TAG)))
    }

    @Test
    fun lastRowHeartsScrollClearOfTheButtons() {
        val count = 30
        val mainModel = MainModel()
        rule.setContent {
            MaterialTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    WallpaperGrid(
                        viewModel = mainModel,
                        wallpapers = List(count) { Wallpaper(imgSrc = "file:///nonexistent/$it.jpg") },
                        onClickWallpaper = {},
                        contentPadding = WallpaperPageDefaults.gridContentPadding
                    )
                    WallpaperPageFabs(
                        modifier = Modifier.align(Alignment.BottomEnd),
                        showFilter = true,
                        onShuffle = {},
                        onFilter = {}
                    )
                }
            }
        }
        rule.onNode(hasScrollAction()).performScrollToIndex(count - 1)
        rule.waitForIdle()

        val fabs = bounds(WallpaperPageDefaults.FAB_COLUMN_TAG)
        // the last tile is in the bottom right corner, next to the buttons
        val heart = bounds("$GRID_HEART_TAG${count - 1}")
        assertFalse("$heart overlaps $fabs", heart.overlaps(fabs))
    }

    @Test
    fun editSheetClosesAfterApplying() {
        val model = WallpaperHelperModel(app)
        var dismissed = false
        rule.setContent {
            MaterialTheme {
                WallpaperFilterEditor(
                    wallpaper = wallpaper,
                    bitmap = Bitmap.createBitmap(90, 160, Bitmap.Config.ARGB_8888),
                    wallpaperHelperModel = model
                ) { dismissed = true }
            }
        }
        rule.waitForIdle()
        assertFalse(dismissed)

        rule.runOnIdle { model.setWallpaperState = MultiState.SUCCESS }
        rule.waitForIdle()
        assertTrue(dismissed)
    }

    @Test
    fun editSheetShowsFiltersOnAndResetsThem() {
        Preferences.edit { putBoolean(Preferences.grayscaleKey, true) }
        val model = WallpaperHelperModel(app)
        rule.setContent {
            MaterialTheme {
                WallpaperFilterEditor(
                    wallpaper = wallpaper,
                    bitmap = Bitmap.createBitmap(90, 160, Bitmap.Config.ARGB_8888),
                    wallpaperHelperModel = model
                ) {}
            }
        }
        rule.onNodeWithTag(FILTERS_ON_BANNER_TAG).assertExists()
        rule.onNodeWithText(
            app.getString(R.string.filters_on, app.getString(R.string.grayscale))
        ).assertExists()

        rule.onNode(
            hasText(app.getString(R.string.reset)) and hasAnyAncestor(hasTestTag(FILTERS_ON_BANNER_TAG))
        ).performClick()
        rule.waitForIdle()

        rule.onNodeWithTag(FILTERS_ON_BANNER_TAG).assertDoesNotExist()
        assertFalse(ImageFilters.fromPrefs().isActive)
    }

    @Test
    fun editResetRestoresTheDefaultResizeMethod() {
        Preferences.edit { putString(Preferences.resizeMethodKey, ResizeMethod.FIT_WIDTH.name) }
        val model = WallpaperHelperModel(app)
        rule.setContent {
            MaterialTheme {
                WallpaperFilterEditor(
                    wallpaper = wallpaper,
                    bitmap = Bitmap.createBitmap(90, 160, Bitmap.Config.ARGB_8888),
                    wallpaperHelperModel = model
                ) {}
            }
        }
        rule.onNodeWithText(app.getString(R.string.fit_width)).assertExists()

        // no filter is on, so the "Filters on" box (with its own Reset) isn't shown
        rule.onNodeWithTag(FILTERS_ON_BANNER_TAG).assertDoesNotExist()
        rule.onNodeWithText(app.getString(R.string.reset))
            .performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()

        // the default is Zoom (keeps aspect ratio); Reset used to set Crop
        assertEquals(
            ResizeMethod.ZOOM.name,
            Preferences.getString(Preferences.resizeMethodKey, "unset")
        )
        rule.onNodeWithText(app.getString(R.string.zoom)).assertExists()
        rule.onNodeWithText(app.getString(R.string.fit_width)).assertDoesNotExist()
    }
}
