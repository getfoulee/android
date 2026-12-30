package com.eno33.foulee

import android.app.Activity
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadows.ShadowActivity

/** Records the recents-screenshot flag: the framework forwards it over binder and keeps no readable copy. */
@Implements(Activity::class)
open class RecentsScreenshotShadow : ShadowActivity() {
    /** Last value passed to `setRecentsScreenshotEnabled`, null if it was never called. */
    var recentsScreenshotEnabled: Boolean? = null
        private set

    @Implementation
    protected fun setRecentsScreenshotEnabled(enabled: Boolean) {
        recentsScreenshotEnabled = enabled
    }
}
