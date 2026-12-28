package com.eno33.foulee

import android.content.Intent
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import com.eno33.foulee.ui.PrivacyActivity
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.w3c.dom.Element

class PrivacyManifestTest {
    private val manifest =
        DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File("src/main/AndroidManifest.xml"))

    private fun activity(tag: String, name: String): Element =
        (0 until manifest.getElementsByTagName(tag).length)
            .map { manifest.getElementsByTagName(tag).item(it) as Element }
            .first { it.getAttribute("android:name") == name }

    @Test
    fun `the only health permission is READ_EXERCISE`() {
        val names = (0 until manifest.getElementsByTagName("uses-permission").length)
            .map { (manifest.getElementsByTagName("uses-permission").item(it) as Element).getAttribute("android:name") }
        assertEquals(listOf("android.permission.health.READ_EXERCISE"), names)
    }

    @Test
    fun `the settings intent is visible to the package manager`() {
        val actions = (0 until manifest.getElementsByTagName("queries").length)
            .flatMap { i ->
                val queries = manifest.getElementsByTagName("queries").item(i) as Element
                (0 until queries.getElementsByTagName("action").length)
                    .map { (queries.getElementsByTagName("action").item(it) as Element).getAttribute("android:name") }
            }
        // Value of HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS on API 34+, read in the 1.1.0 aar.
        assertEquals(listOf("android.health.connect.action.HEALTH_HOME_SETTINGS"), actions)
    }

    @Test
    fun `alias is exported and guarded by the view permission usage permission`() {
        val alias = activity("activity-alias", ".ViewPermissionUsageActivity")
        assertEquals("true", alias.getAttribute("android:exported"))
        assertEquals("android.permission.START_VIEW_PERMISSION_USAGE", alias.getAttribute("android:permission"))
        assertEquals(".ui.PrivacyActivity", alias.getAttribute("android:targetActivity"))
    }

    @Test
    fun `privacy activity is not exported and has no intent filter`() {
        val privacy = activity("activity", ".ui.PrivacyActivity")
        assertEquals("false", privacy.getAttribute("android:exported"))
        assertEquals(0, privacy.getElementsByTagName("intent-filter").length)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PrivacyResolutionTest {
    @Test
    fun `view permission usage intent resolves to privacy activity through the alias`() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val intent =
            Intent("android.intent.action.VIEW_PERMISSION_USAGE")
                .addCategory("android.intent.category.HEALTH_PERMISSIONS")
                .setPackage(context.packageName)
        val info = context.packageManager.resolveActivity(intent, 0)
        assertNotNull(info)
        assertEquals("com.eno33.foulee.ViewPermissionUsageActivity", info?.activityInfo?.name)
        assertEquals(
            "com.eno33.foulee.ui.PrivacyActivity",
            context.packageManager.getActivityInfo(
                android.content.ComponentName(context, "com.eno33.foulee.ViewPermissionUsageActivity"),
                0,
            ).targetActivity,
        )
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en")
class PrivacyActivityEnTest {
    @get:Rule
    val rule = createAndroidComposeRule<PrivacyActivity>()

    @Test
    fun `renders the rationale in English`() {
        rule.onNodeWithText("Your data stays on your phone").assertExists()
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "fr")
class PrivacyActivityFrTest {
    @get:Rule
    val rule = createAndroidComposeRule<PrivacyActivity>()

    @Test
    fun `renders the rationale in French`() {
        rule.onNodeWithText("Vos données restent sur votre téléphone").assertExists()
    }
}
