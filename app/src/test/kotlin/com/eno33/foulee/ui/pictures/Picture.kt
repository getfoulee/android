package com.eno33.foulee.ui.pictures

import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.v2.runAndroidComposeUiTest
import androidx.compose.ui.graphics.asAndroidBitmap
import com.eno33.foulee.ui.theme.FouleeTheme
import com.eno33.foulee.ui.PrivacyActivity
import java.io.File
import org.robolectric.RuntimeEnvironment

const val PICTURE_WIDTH_DP = 412

/** Where the pictures go; relative to the module directory, which is the working directory of the tests. */
val PICTURES_DIR = File("build/pictures")

/**
 * Renders [content] in [FouleeTheme], in French, [PICTURE_WIDTH_DP] dp wide and [heightDp] dp high, light then dark,
 * and writes `build/pictures/<name>-light.png` and `<name>-dark.png`. At mdpi 1 px is 1 dp, as in `design/screens/`.
 * A composable that throws while drawn fails the calling test.
 */
fun picture(name: String, heightDp: Int, content: @Composable () -> Unit) {
    PICTURES_DIR.mkdirs()
    for ((suffix, night) in listOf("light" to "notnight", "dark" to "night")) {
        // The locale must come first in the qualifier string.
        RuntimeEnvironment.setQualifiers("fr-w${PICTURE_WIDTH_DP}dp-h${heightDp}dp-$night-mdpi")
        runAndroidComposeUiTest<PrivacyActivity> {
            // PrivacyActivity sets its own content; the activity-compose setContent replaces it, as HomeScreenTest does.
            runOnUiThread { requireNotNull(activity).setContent { FouleeTheme { content() } } }
            val bitmap = onRoot().captureToImage().asAndroidBitmap()
            File(PICTURES_DIR, "$name-$suffix.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
}
