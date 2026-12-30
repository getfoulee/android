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

/** System property naming the directory the pictures go to; only the `testPictures` task sets it. */
const val PICTURES_DIR_PROPERTY = "pictures.dir"

/**
 * Renders [content] in [FouleeTheme], in French, [PICTURE_WIDTH_DP] dp wide and [heightDp] dp high, light then dark,
 * and writes `<name>-light.png` and `<name>-dark.png` to the directory of the `pictures.dir` property, or nowhere when
 * it is unset. At mdpi 1 px is 1 dp, as in `design/screens/`.
 * A composable that throws while drawn fails the calling test.
 */
fun picture(name: String, heightDp: Int, content: @Composable () -> Unit) {
    val dir = System.getProperty(PICTURES_DIR_PROPERTY)?.takeIf { it.isNotBlank() }?.let(::File)?.also { it.mkdirs() }
    for ((suffix, night) in listOf("light" to "notnight", "dark" to "night")) {
        // The locale must come first in the qualifier string.
        RuntimeEnvironment.setQualifiers("fr-w${PICTURE_WIDTH_DP}dp-h${heightDp}dp-$night-mdpi")
        runAndroidComposeUiTest<PrivacyActivity> {
            // PrivacyActivity sets its own content; the activity-compose setContent replaces it, as HomeScreenTest does.
            runOnUiThread { requireNotNull(activity).setContent { FouleeTheme { content() } } }
            val bitmap = onRoot().captureToImage().asAndroidBitmap()
            dir?.let { File(it, "$name-$suffix.png").outputStream().use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) } }
        }
    }
}
