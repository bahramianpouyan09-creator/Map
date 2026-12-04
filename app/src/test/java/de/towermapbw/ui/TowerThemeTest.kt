package de.towermapbw.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class TowerThemeTest {
    @Test
    fun heightColorsFollowRequestedThresholds() {
        assertEquals("#8A969D", heightColor(null))
        assertEquals("#32C878", heightColor(19.99))
        assertEquals("#F4D44D", heightColor(20.0))
        assertEquals("#F19A38", heightColor(50.0))
        assertEquals("#E95454", heightColor(100.0))
        assertEquals("#E95454", heightColor(150.0))
        assertEquals("#A477EF", heightColor(150.01))
    }
}