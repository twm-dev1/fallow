package com.fallow.app

/** True while an activity is at least started. The milestone alarm skips its banner then. */
object AppVisibility {
    @Volatile
    var foreground: Boolean = false
}
