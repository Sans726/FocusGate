package com.cherry.focusgate

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.w3c.dom.Element

class DeviceOwnerManifestTest {
    private fun source(path: String): File =
        listOf(File("src/main/$path"), File("app/src/main/$path")).first { it.exists() }

    @Test fun `exported administration and recovery cannot be called by ordinary apps`() {
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(source("AndroidManifest.xml"))
        val receivers = document.getElementsByTagName("receiver")
        val permissions = (0 until receivers.length).associate { index ->
            val receiver = receivers.item(index) as Element
            receiver.getAttribute("android:name") to receiver.getAttribute("android:permission")
        }
        assertEquals("android.permission.BIND_DEVICE_ADMIN", permissions[".FocusGateDeviceAdminReceiver"])
        assertEquals("android.permission.DUMP", permissions[".DeviceOwnerRecoveryReceiver"])
    }

    @Test fun `bootstrap does not request destructive legacy admin policies or testOnly bypass`() {
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(source("res/xml/focusgate_device_admin.xml"))
        assertEquals(0, document.getElementsByTagName("wipe-data").length)
        assertEquals(0, document.getElementsByTagName("force-lock").length)
        assertEquals(0, document.getElementsByTagName("reset-password").length)
        val manifest = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(source("AndroidManifest.xml"))
        val application = manifest.getElementsByTagName("application").item(0) as Element
        assertFalse(application.getAttribute("android:testOnly") == "true")
    }
}
