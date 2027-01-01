package com.eno33.foulee.adapter.healthconnect

import java.io.File
import java.io.InputStream
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Test
import org.w3c.dom.Element

class ManifestPermissionsTest {
    private fun declared(manifest: InputStream): Set<String> {
        val nodes = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(manifest)
            .getElementsByTagName("uses-permission")
        return (0 until nodes.length).map { (nodes.item(it) as Element).getAttribute("android:name") }.toSet()
    }

    private fun missing(declared: Set<String>): Set<String> = dayPermissions() - declared

    @Test
    fun `the manifest declares every day permission`() {
        val declared = declared(File("src/main/AndroidManifest.xml").inputStream())
        assertEquals(emptySet<String>(), missing(declared))
    }

    @Test
    fun `a manifest without one of them is reported`() {
        val xml = """<manifest><uses-permission android:name="android.permission.health.READ_STEPS"/></manifest>"""
        val missing = missing(declared(xml.byteInputStream()))
        assertEquals(dayPermissions() - "android.permission.health.READ_STEPS", missing)
    }
}
