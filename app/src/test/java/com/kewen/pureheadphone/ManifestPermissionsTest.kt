package com.kewen.pureheadphone

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element
import org.w3c.dom.NodeList

/**
 * 任务 2.2：解析合并后的 manifest，断言权限集合与允许集合完全一致且不含禁止项。
 * 合并清单由 `:app:processDebugManifest` 生成（testDebugUnitTest 已声明依赖）。
 */
class ManifestPermissionsTest {
    private val androidNs = "http://schemas.android.com/apk/res/android"

    private fun mergedManifest(): File {
        val candidates = listOf(
            "build/intermediates/merged_manifests/debug/processDebugManifest/AndroidManifest.xml",
            "build/intermediates/merged_manifest/debug/processDebugMainManifest/AndroidManifest.xml",
        )
        return candidates.map { File(it) }.firstOrNull { it.exists() }
            ?: error("merged manifest not found; candidates=${candidates.map { File(it).absolutePath }}")
    }

    private fun permissionNodes(): List<Element> {
        val doc = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }.newDocumentBuilder().parse(mergedManifest())
        val list = doc.getElementsByTagName("uses-permission")
        val out = ArrayList<Element>()
        for (i in 0 until list.length) out.add(list.item(i) as Element)
        val sdk23 = doc.getElementsByTagName("uses-permission-sdk-23")
        assertTrue("MUST NOT declare uses-permission-sdk-23", sdk23.length == 0)
        return out
    }

    @Test
    fun manifestHasExactlyAllowedPermissions() {
        val nodes = permissionNodes()
        val names = nodes.map { it.getAttributeNS(androidNs, "name") }.sorted()
        assertEquals(
            listOf(
                "android.permission.BLUETOOTH",
                "android.permission.BLUETOOTH_CONNECT",
                "com.kewen.pureheadphone.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION",
            ),
            names,
        )
    }

    @Test
    fun legacyBluetoothIsLimitedToSdk30() {
        val nodes = permissionNodes()
        val legacy = nodes.single { it.getAttributeNS(androidNs, "name") == "android.permission.BLUETOOTH" }
        assertEquals("30", legacy.getAttributeNS(androidNs, "maxSdkVersion"))
        val connect = nodes.single { it.getAttributeNS(androidNs, "name") == "android.permission.BLUETOOTH_CONNECT" }
        assertFalse(connect.hasAttributeNS(androidNs, "maxSdkVersion"))
        val selfPerm = nodes.single { it.getAttributeNS(androidNs, "name") == "com.kewen.pureheadphone.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION" }
        assertFalse(selfPerm.hasAttributeNS(androidNs, "maxSdkVersion"))
    }

    @Test
    fun customPermissionIsAppSignatureLevel() {
        val doc = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }.newDocumentBuilder().parse(mergedManifest())
        val perms = doc.getElementsByTagName("permission")
        var found = false
        for (i in 0 until perms.length) {
            val e = perms.item(i) as Element
            if (e.getAttributeNS(androidNs, "name") == "com.kewen.pureheadphone.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION") {
                assertEquals("signature", e.getAttributeNS(androidNs, "protectionLevel"))
                found = true
            }
        }
        assertTrue("self signature permission should be declared", found)
    }

    @Test
    fun manifestHasNoForbiddenPermissionsOrFeatures() {
        val xml = mergedManifest().readText()
        val forbidden = listOf(
            "android.permission.BLUETOOTH_SCAN",
            "android.permission.BLUETOOTH_ADVERTISE",
            "android.permission.BLUETOOTH_ADMIN",
            "android.permission.INTERNET",
            "android.permission.ACCESS_NETWORK_STATE",
            "android.permission.ACCESS_FINE_LOCATION",
            "android.permission.ACCESS_COARSE_LOCATION",
            "android.permission.ACCESS_BACKGROUND_LOCATION",
            "android.permission.CAMERA",
            "android.permission.RECORD_AUDIO",
            "android.permission.POST_NOTIFICATIONS",
            "android.permission.FOREGROUND_SERVICE",
            "android.permission.READ_EXTERNAL_STORAGE",
            "android.permission.WRITE_EXTERNAL_STORAGE",
            "android.permission.READ_PHONE_STATE",
            "android.permission.READ_MEDIA_IMAGES",
            "android.permission.REQUEST_INSTALL_PACKAGES",
            "com.google.android.gms.permission.AD_ID",
            "android.permission.SYSTEM_ALERT_WINDOW",
            "android.permission.NFC",
        )
        forbidden.forEach { perm ->
            assertFalse("manifest MUST NOT contain $perm", xml.contains(perm))
        }
    }
}
