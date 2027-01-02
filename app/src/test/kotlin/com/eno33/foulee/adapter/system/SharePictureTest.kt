package com.eno33.foulee.adapter.system

import android.content.ContextWrapper
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.activity.compose.setContent
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.v2.runAndroidComposeUiTest
import com.eno33.foulee.ui.PrivacyActivity
import com.eno33.foulee.ui.components.recordInto
import kotlin.math.roundToInt
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlinx.coroutines.runBlocking
import androidx.core.content.FileProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SharePictureTest {
    private val context = ApplicationProvider.getApplicationContext<android.app.Application>()

    // FileProvider keeps its roots in a static map (androidx.core 1.20.0 `sCache`), but Robolectric gives each test a new cache directory.
    @Before
    fun forgetProviderRoots() {
        (FileProvider::class.java.getDeclaredField("sCache").apply { isAccessible = true }.get(null) as MutableMap<*, *>).clear()
    }

    private fun tiny(): ImageBitmap = android.graphics.Bitmap.createBitmap(100, 50, android.graphics.Bitmap.Config.ARGB_8888).asImageBitmap()

    private fun record(): ImageBitmap {
        lateinit var layer: GraphicsLayer
        lateinit var image: ImageBitmap
        runAndroidComposeUiTest<PrivacyActivity> {
            runOnUiThread {
                requireNotNull(activity).setContent {
                    layer = rememberGraphicsLayer()
                    Box(Modifier.size(100.dp, 50.dp).recordInto(layer).background(Color.Red))
                }
            }
            waitForIdle()
            onRoot().captureToImage() // forces a draw pass, which records the layer
            image = runBlocking { layer.toImageBitmap() }
        }
        return image
    }
    @Test
    fun `writes a png of the composable size and hands a granted content uri to the chooser`() {
        val outcome = SharePicture(context).share(ShareKind.Week, record())

        val decoded = BitmapFactory.decodeFile(File(context.cacheDir, "share/week.png").path)
        val density = context.resources.displayMetrics.density
        assertEquals((100 * density).roundToInt(), decoded.width)
        assertEquals((50 * density).roundToInt(), decoded.height)
        val chooser = (outcome as ShareOutcome.Ready).intent
        assertEquals(Intent.ACTION_CHOOSER, chooser.action)
        val send = requireNotNull(chooser.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java))
        val uri = send.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        assertEquals("content://${context.packageName}.share/share/week.png", uri.toString())
        assertTrue(send.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
        assertEquals(uri, send.clipData?.getItemAt(0)?.uri)
        assertEquals("image/png", send.type)
    }

    @Test
    fun `a second share of the same kind overwrites the file and leaves no temporary file`() {
        val sharer = SharePicture(context)
        sharer.share(ShareKind.Week, tiny())
        sharer.share(ShareKind.Week, tiny())
        assertEquals(listOf("week.png"), File(context.cacheDir, "share").list()?.toList())
    }

    @Test
    fun `revokes the read grants of earlier shares before replacing the file`() {
        val revoked = mutableListOf<Uri>()
        val spy = object : ContextWrapper(context) {
            override fun revokeUriPermission(uri: Uri, modeFlags: Int) {
                assertEquals(Intent.FLAG_GRANT_READ_URI_PERMISSION, modeFlags)
                revoked += uri
            }
        }
        SharePicture(spy).share(ShareKind.Week, tiny())
        assertEquals(listOf("content://${context.packageName}.share/share/week.png"), revoked.map { it.toString() })
    }

    @Test
    fun `fails when the directory cannot be created`() {
        // A plain file sits where the exposed folder should be: the provider accepts the path, mkdirs fails.
        File(context.cacheDir, "share").apply { deleteRecursively(); writeText("x") }
        val outcome = SharePicture(context).share(ShareKind.Week, tiny())
        assertEquals(ShareOutcome.Failed, outcome)
    }

    @Test
    fun `fails when the directory is not under the exposed root`() {
        val outcome = SharePicture(context, createTempDirectory().toFile()).share(ShareKind.Week, tiny())
        assertEquals(ShareOutcome.Failed, outcome)
    }

    @Test
    fun `paths file exposes the share folder of the cache and nothing else`() {
        val xml = File("src/main/res/xml/share_paths.xml").readText()
        assertEquals(1, Regex("<[a-z-]+-path\\b").findAll(xml).count())
        assertTrue(Regex("<cache-path\\s+name=\"share\"\\s+path=\"share/\"\\s*/>").containsMatchIn(xml))
    }
}
