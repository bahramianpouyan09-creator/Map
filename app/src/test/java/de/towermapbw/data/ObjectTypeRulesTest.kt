package de.towermapbw.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ObjectTypeRulesTest {
    @Test
    fun customObjectTypesDoNotUseHeightUnlessConfigured() {
        assertFalse(isHeightEnabledForType("Lost Place", emptyList()))
        assertTrue(isHeightEnabledForType("Aussichtspunkt", emptyList()))
        assertFalse(isHeightEnabledForType("Berggipfel", emptyList()))
        assertTrue(isHeightEnabledForType("Lost Place", listOf(ObjectTypeDefinition("Lost Place", heightEnabled = true))))
        assertFalse(isHeightEnabledForType("Aussichtspunkt", listOf(ObjectTypeDefinition("Aussichtspunkt", heightEnabled = false))))
    }

    @Test
    fun standardInfoFieldsCanBeConfiguredPerObjectType() {
        assertEquals(
            OBJECT_TYPE_INFO_FIELDS.joinToString(",") { it.id },
            DEFAULT_VISIBLE_OBJECT_TYPE_INFO_FIELDS
        )
        assertEquals(
            OBJECT_TYPE_INFO_FIELDS.map { it.id }.toSet(),
            visibleInfoFieldsForType("Turm", emptyList())
        )
        assertEquals(
            setOf("municipality", "structure"),
            visibleInfoFieldsForType(
                "Lost Place",
                listOf(ObjectTypeDefinition("Lost Place", visibleInfoFields = "municipality,structure"))
            )
        )
    }
}
