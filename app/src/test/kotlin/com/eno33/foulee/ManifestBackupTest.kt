package com.eno33.foulee

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Test
import org.w3c.dom.Element

class ManifestBackupTest {
    private val application =
        DocumentBuilderFactory.newInstance()
            .newDocumentBuilder()
            .parse(File("src/main/AndroidManifest.xml"))
            .getElementsByTagName("application")
            .item(0) as Element

    @Test
    fun `manifest points android dataExtractionRules at the exclusion file`() {
        assertEquals(
            "android:dataExtractionRules must be @xml/data_extraction_rules",
            "@xml/data_extraction_rules",
            application.getAttribute("android:dataExtractionRules"),
        )
    }

    @Test
    fun `manifest disables allowBackup`() {
        assertEquals(
            "android:allowBackup must be false",
            "false",
            application.getAttribute("android:allowBackup"),
        )
    }
}
