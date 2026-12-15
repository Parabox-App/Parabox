package com.ojhdtapp.parabox.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AvatarShapeTest {

    @Test
    fun allEntriesHaveUniqueKeys() {
        val keys = AvatarShape.entries.map { it.key }
        assertEquals(AvatarShape.entries.size, keys.toSet().size)
    }

    @Test
    fun fromKeyResolvesEveryEntry() {
        AvatarShape.entries.forEach { entry ->
            assertEquals(entry, AvatarShape.fromKey(entry.key))
        }
    }

    @Test
    fun fromKeyFallsBackToCircleForNullEmptyOrUnknown() {
        assertEquals(AvatarShape.CIRCLE, AvatarShape.fromKey(null))
        assertEquals(AvatarShape.CIRCLE, AvatarShape.fromKey(""))
        assertEquals(AvatarShape.CIRCLE, AvatarShape.fromKey("non_existent_shape"))
    }

    @Test
    fun circleHasNullPolygonAndExpressiveShapesHaveNonNullPolygons() {
        assertNull(AvatarShape.CIRCLE.polygon)
        AvatarShape.entries
            .filter { it != AvatarShape.CIRCLE }
            .forEach { entry ->
                assertNotNull("Expected RoundedPolygon for ${entry.name}", entry.polygon)
            }
    }
}
