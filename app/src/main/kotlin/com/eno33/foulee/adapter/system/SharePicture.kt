package com.eno33.foulee.adapter.system

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException

sealed interface ShareOutcome {
    /** A chooser for the picture, carrying the content URI and the read grant. */
    data class Ready(val intent: Intent) : ShareOutcome

    /** The picture file could not be written or exposed. */
    data object Failed : ShareOutcome
}

/** The pictures the app shares; one file each, so a kind never carries a path. */
enum class ShareKind(val fileName: String) {
    Week("week.png"),
}

/**
 * Writes a picture under [dir] (the `share/` folder of the cache, the only one `share_paths.xml` exposes) and builds
 * the Android share sheet for it. No permission, no network. One file per [ShareKind], replaced by the next share.
 * The PNG comes from `Bitmap.compress`, which encodes the pixels only: no EXIF, no location.
 */
class SharePicture internal constructor(private val context: Context, private val dir: File) {
    constructor(context: Context) : this(context, File(context.cacheDir, "share"))

    fun share(kind: ShareKind, image: ImageBitmap): ShareOutcome {
        val file = File(dir, kind.fileName)
        val uri = try {
            FileProvider.getUriForFile(context, "${context.packageName}.share", file)
        } catch (_: IllegalArgumentException) { // the file is not under a root of share_paths.xml
            return ShareOutcome.Failed
        }
        // The URI is stable and the file is replaced: drop the grants of earlier shares so no app keeps reading new figures.
        context.revokeUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        // Written beside the target then renamed, so a receiver never reads a half-written picture.
        val temp = File(dir, "${kind.fileName}.tmp")
        try {
            if (!dir.isDirectory && !dir.mkdirs()) return ShareOutcome.Failed
            val written = temp.outputStream().use { out -> image.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, out) }
            if (!written || !temp.renameTo(file)) {
                temp.delete()
                return ShareOutcome.Failed
            }
        } catch (_: IOException) {
            temp.delete()
            return ShareOutcome.Failed
        }
        val send = Intent(Intent.ACTION_SEND)
            .setType("image/png")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        send.clipData = ClipData.newRawUri(null, uri)
        return ShareOutcome.Ready(Intent.createChooser(send, null).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
    }
}
