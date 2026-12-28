package com.markleaf.notes.feature.settings

import org.junit.Assert.assertEquals
import org.junit.Test

/** The device name on the About page's Device group (#781). */
class DeviceInfoTest {

    @Test
    fun `maker and model are joined with the maker capitalized`() {
        assertEquals("Samsung SM-S921B", DeviceInfo.deviceName("samsung", "SM-S921B"))
        assertEquals("Google Pixel 8", DeviceInfo.deviceName("Google", "Pixel 8"))
    }

    @Test
    fun `a model that already names its maker is not doubled`() {
        assertEquals("Nokia 7.2", DeviceInfo.deviceName("Nokia", "Nokia 7.2"))
        assertEquals("motorola edge 40", DeviceInfo.deviceName("motorola", "motorola edge 40"))
        assertEquals("OnePlus CPH2449", DeviceInfo.deviceName("ONEPLUS", "OnePlus CPH2449"))
    }

    @Test
    fun `a missing maker or model leaves the other`() {
        assertEquals("Pixel 8", DeviceInfo.deviceName(null, "Pixel 8"))
        assertEquals("Pixel 8", DeviceInfo.deviceName("  ", " Pixel 8 "))
        assertEquals("Xiaomi", DeviceInfo.deviceName("xiaomi", ""))
        assertEquals("", DeviceInfo.deviceName(null, null))
    }
}
