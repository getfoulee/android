package com.eno33.foulee

import android.content.ComponentName
import android.content.Intent
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import com.eno33.foulee.ui.PrivacyActivity
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.w3c.dom.Element

class PrivacyManifestTest {
    private val manifest =
        DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File("src/main/AndroidManifest.xml"))

    private fun elements(tag: String, within: Element? = null): List<Element> {
        val nodes = within?.getElementsByTagName(tag) ?: manifest.getElementsByTagName(tag)
        return (0 until nodes.length).map { nodes.item(it) as Element }
    }

    @Test
    fun `the only health permissions are the ones the screens read`() {
        val names = elements("uses-permission").map { it.getAttribute("android:name") }
        val expected = listOf(
            "android.permission.health.READ_EXERCISE",
            "android.permission.health.READ_STEPS",
            "android.permission.health.READ_DISTANCE",
            "android.permission.health.READ_ACTIVE_CALORIES_BURNED",
            "android.permission.health.READ_HEALTH_DATA_HISTORY",
        )
        assertEquals(expected, names)
    }

    @Test
    fun `the settings intent and https links are visible to the package manager`() {
        val actions = elements("queries").flatMap { q -> elements("action", q).map { it.getAttribute("android:name") } }
        // Value of HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS on API 34+, read in the 1.1.0 aar.
        // The VIEW query lets the About page ask whether a browser exists before it starts one; it grants no permission.
        assertEquals(listOf("android.intent.action.VIEW", "android.health.connect.action.HEALTH_HOME_SETTINGS"), actions)
    }

    @Test
    fun `privacy activity has no intent filter`() {
        val privacy = elements("activity").first { it.getAttribute("android:name") == ".ui.PrivacyActivity" }
        assertEquals(emptyList<Element>(), elements("intent-filter", privacy))
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PrivacyResolutionTest {
    private val context = ApplicationProvider.getApplicationContext<android.app.Application>()

    @Test
    fun `view permission usage intent resolves to privacy activity through the alias`() {
        val intent =
            Intent("android.intent.action.VIEW_PERMISSION_USAGE")
                .addCategory("android.intent.category.HEALTH_PERMISSIONS")
                .setPackage(context.packageName)
        val info = context.packageManager.resolveActivity(intent, 0)
        assertNotNull(info)
        assertEquals("com.eno33.foulee.ViewPermissionUsageActivity", info?.activityInfo?.name)
    }

    @Test
    fun `merged alias is exported, guarded and targets the privacy activity`() {
        val info =
            context.packageManager.getActivityInfo(
                ComponentName(context, "com.eno33.foulee.ViewPermissionUsageActivity"),
                0,
            )
        assertTrue(info.exported)
        assertEquals("android.permission.START_VIEW_PERMISSION_USAGE", info.permission)
        assertEquals("com.eno33.foulee.ui.PrivacyActivity", info.targetActivity)
    }

    @Test
    fun `merged privacy activity is not exported`() {
        val info = context.packageManager.getActivityInfo(ComponentName(context, PrivacyActivity::class.java), 0)
        assertFalse(info.exported)
    }
}

private val privacyStrings =
    listOf(
        R.string.privacy_title,
        R.string.privacy_read,
        R.string.privacy_why,
        R.string.privacy_local,
        R.string.privacy_write,
        R.string.privacy_remove,
    )

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en")
class PrivacyActivityEnTest {
    @get:Rule
    val rule = createAndroidComposeRule<PrivacyActivity>()

    @Test
    fun `renders every privacy string in English`() {
        assertEquals("Your data stays on your phone", rule.activity.getString(R.string.privacy_title))
        privacyStrings.forEach { rule.onNodeWithText(rule.activity.getString(it)).assertExists() }
        assertEquals(
            "What Foulée reads: your exercise sessions from Health Connect, with their start, end and pauses. " +
                "If you allow the full history, Foulée may also read sessions older than the last 30 days before you gave access. It also reads your steps, distance and active calories for the whole day, to show your day.",
            rule.activity.getString(R.string.privacy_read),
        )
        assertEquals(
            "Why: to show the minutes you moved today and your streak of days. " +
                "The full history lets your streak and your record go back further.",
            rule.activity.getString(R.string.privacy_why),
        )
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "fr")
class PrivacyActivityFrTest {
    @get:Rule
    val rule = createAndroidComposeRule<PrivacyActivity>()

    @Test
    fun `renders every privacy string in French`() {
        assertEquals("Tes données restent sur ton téléphone", rule.activity.getString(R.string.privacy_title))
        privacyStrings.forEach { rule.onNodeWithText(rule.activity.getString(it)).assertExists() }
        assertEquals(
            "Ce que Foulée lit : tes séances d’exercice dans Santé Connect, avec leur début, leur fin et leurs pauses. " +
                "Si tu autorises tout l’historique, Foulée peut aussi lire les séances plus anciennes que les 30 derniers jours avant ton autorisation. Elle lit aussi tes pas, ta distance et tes calories actives sur toute la journée, pour afficher ta journée.",
            rule.activity.getString(R.string.privacy_read),
        )
        assertEquals(
            "Pourquoi : afficher tes minutes d’activité d’aujourd’hui et tes jours d’affilée. " +
                "Tout l’historique permet de remonter plus loin pour tes jours d’affilée et ton record.",
            rule.activity.getString(R.string.privacy_why),
        )
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "notnight")
class PrivacyActivityStatusBarTest {
    @get:Rule
    val rule = createAndroidComposeRule<PrivacyActivity>()

    @Test
    fun `status bar icons are dark in light mode`() {
        assertTrue(lightStatusBarIcons(rule.activity))
    }

    @Test
    @Config(qualifiers = "night")
    fun `status bar icons are light in night mode`() {
        assertFalse(lightStatusBarIcons(rule.activity))
    }
}
