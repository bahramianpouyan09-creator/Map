package de.towermapbw.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TowerOriginTest {
    @Test
    fun preinstalledObjectsAreNotClassifiedAsUserCreated() {
        val bundled = Tower(
            name = "Shared object",
            latitude = 48.0,
            longitude = 9.0,
            source = PREINSTALLED_MAP_SOURCE
        )
        val userCreated = Tower(
            name = "My object",
            latitude = 48.1,
            longitude = 9.1
        )
        val osm = Tower(
            name = "OSM object",
            latitude = 48.2,
            longitude = 9.2,
            source = "OpenStreetMap",
            isCustom = false
        )

        assertTrue(bundled.isPreinstalled())
        assertFalse(bundled.isUserCreated())
        assertFalse(userCreated.isPreinstalled())
        assertTrue(userCreated.isUserCreated())
        assertFalse(osm.isPreinstalled())
        assertFalse(osm.isUserCreated())
    }
}
