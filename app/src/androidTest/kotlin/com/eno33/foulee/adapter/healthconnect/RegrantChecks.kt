package com.eno33.foulee.adapter.healthconnect

import android.content.Context
import android.util.Log
import androidx.test.platform.app.InstrumentationRegistry
import com.eno33.foulee.usecase.HistoryAccess
import java.time.Duration
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * Regrant check of ADR 0005 (issue #51), two steps run by hand, see docs/knowledge/EMULATOR_CHECKS.md.
 * Not covered: permissions removed and granted again before the app is opened again (known gap of ADR 0005, narrowed by #120).
 */
class RegrantChecks {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    /** Step 1: run while every Foulee permission is revoked. */
    @Test
    fun step1WhileRevoked() {
        assertEquals(HistoryAccess.NotAllowed, blocking { healthConnectHistoryLimit(context).access() })
        assertNull(PreferencesAnchorStore(context).read())
    }

    /** Step 2: run after granting again, with `-e since <epoch ms taken just before the grant>`. */
    @Test
    fun step2AnchorIsNew() {
        val arg = InstrumentationRegistry.getArguments().getString("since")
        assumeTrue("pass -e since <epoch ms>", arg != null)
        val since = Instant.ofEpochMilli(arg?.toLong() ?: return)
        val access = blocking { healthConnectHistoryLimit(context).access() } as HistoryAccess.Since
        val anchor = access.cutoff.plus(Duration.ofHours(30 * 24))
        Log.i("RegrantChecks", "anchor $anchor, grant not before $since")
        assertTrue(anchor >= since)
    }
}
