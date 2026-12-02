package com.ojhdtapp.parabox.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MapExternalLauncherTest {

    @Test
    fun `buildStaticMapUrl returns null for blank or placeholder api key`() {
        assertNull(MapExternalLauncher.buildStaticMapUrl(31.2304, 121.4737, null))
        assertNull(MapExternalLauncher.buildStaticMapUrl(31.2304, 121.4737, ""))
        assertNull(MapExternalLauncher.buildStaticMapUrl(31.2304, 121.4737, "DEFAULT_API_KEY"))
        assertNull(MapExternalLauncher.buildStaticMapUrl(31.2304, 121.4737, "YOUR_API_KEY"))
    }

    @Test
    fun `buildStaticMapUrl constructs expected Google Static Maps URL`() {
        val url = MapExternalLauncher.buildStaticMapUrl(31.2304, 121.4737, "test_key_123")
        assertNotNull(url)
        assertTrue(url!!.startsWith("https://maps.googleapis.com/maps/api/staticmap?"))
        assertTrue(url.contains("center=31.230400,121.473700"))
        assertTrue(url.contains("zoom=15"))
        assertTrue(url.contains("size=600x300"))
        assertTrue(url.contains("scale=2"))
        assertTrue(url.contains("key=test_key_123"))
    }

    @Test
    fun `buildGeoUriString encodes label when present and omits query when blank`() {
        val withLabel = MapExternalLauncher.buildGeoUriString(31.2304, 121.4737, "上海 人民广场")
        assertTrue(withLabel.startsWith("geo:31.230400,121.473700?q=31.230400,121.473700("))
        assertTrue(withLabel.endsWith(")"))

        val withoutLabel = MapExternalLauncher.buildGeoUriString(31.2304, 121.4737, null)
        assertEquals("geo:31.230400,121.473700?q=31.230400,121.473700", withoutLabel)
    }

    @Test
    fun `buildWebMapUrl returns Google Maps search URL`() {
        val web = MapExternalLauncher.buildWebMapUrl(35.681236, 139.767125)
        assertEquals("https://www.google.com/maps/search/?api=1&query=35.681236,139.767125", web)
    }
}
