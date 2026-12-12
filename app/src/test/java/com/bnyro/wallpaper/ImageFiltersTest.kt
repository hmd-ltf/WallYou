package com.bnyro.wallpaper

import com.bnyro.wallpaper.util.ImageFilters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageFiltersTest {
    @Test
    fun defaultsAreOff() {
        assertFalse(ImageFilters().isActive)
        assertTrue(ImageFilters().activeFilterNames().isEmpty())
    }

    @Test
    fun eachFilterCountsAsOn() {
        listOf(
            ImageFilters(blur = 5f),
            ImageFilters(contrast = 0.5f),
            ImageFilters(brightness = 2f),
            ImageFilters(hue = 0.3f),
            ImageFilters(grayscale = true),
            ImageFilters(invert = true)
        ).forEach { assertTrue(it.toString(), it.isActive) }
    }

    @Test
    fun blurBelowOnePixelIsOff() {
        // the blur radius is applied as a whole number of pixels, so it has no effect below 1
        assertFalse(ImageFilters(blur = 0.6f).isActive)
    }

    @Test
    fun namesFollowTheEditSheetOrder() {
        assertEquals(
            listOf(R.string.blur, R.string.grayscale),
            ImageFilters(blur = 3f, grayscale = true).activeFilterNames()
        )
    }
}
