package com.bnyro.wallpaper.enums

enum class ResizeMethod {
    NONE,
    CROP,
    ZOOM,
    FIT_WIDTH,
    FIT_HEIGHT;

    companion object {
        /** Used when no resize method was chosen yet, and restored by the Edit sheet's Reset. */
        val DEFAULT = ZOOM
    }
}
