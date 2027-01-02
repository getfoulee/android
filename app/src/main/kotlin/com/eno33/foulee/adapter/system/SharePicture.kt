package com.eno33.foulee.adapter.system

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.unit.IntSize
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException
import kotlin.math.roundToInt

sealed interface ShareOutcome {
    /** A chooser for the picture, carrying the content URI and the read grant. */
    data class Ready(val intent: Intent) : ShareOutcome

    /** The picture file could not be written. */
    data object Failed : ShareOutcome
}

/** Records what a composable draws into [layer] while still drawing it; read the result with `layer.toImageBitmap()`. */
fun Modifier.recordInto(layer: GraphicsLayer): Modifier = drawWithContent {
    layer.record(size = IntSize(size.width.roundToInt(), size.height.roundToInt())) { this@drawWithContent.drawContent() }
    drawLayer(layer)
}

/**
 * Writes a picture under [dir] (the `share/` folder of the cache, the only one `share_paths.xml` exposes) and builds
 * the Android share sheet for it. No permission, no network. One file per [kind], overwritten by the next share.
 * The PNG comes from `Bitmap.compress`, which writes the pixels only: no EXIF, no location.
 */
class SharePicture(private val context: Context, private val dir: File = File(context.cacheDir, "share")) {
    fun share(kind: String, image: ImageBitmap): ShareOutcome {
        val file = File(dir, "$kind.png")
        try {
            check(dir.isDirectory || dir.mkdirs()) { "no share directory" }
            file.outputStream().use { out ->
                check(image.asAndroidBitmap().compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)) { "compress failed" }
            }
        } catch (_: IOException) {
            return ShareOutcome.Failed
        } catch (_: IllegalStateException) {
            return ShareOutcome.Failed
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.share", file)
        val send = Intent(Intent.ACTION_SEND)
            .setType("image/png")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        send.clipData = ClipData.newRawUri(null, uri)
        return ShareOutcome.Ready(Intent.createChooser(send, null).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
    }
}
