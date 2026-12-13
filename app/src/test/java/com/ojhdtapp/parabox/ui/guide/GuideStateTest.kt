package com.ojhdtapp.parabox.ui.guide

import org.junit.Assert.*
import org.junit.Test

class GuideStateTest {
    @Test fun newInstallOnly() {
        assertTrue(needsGuide(null, null, false, false))
        assertFalse(needsGuide(false, null, false, false))
        assertFalse(needsGuide(null, null, true, false))
        assertFalse(needsGuide(null, null, false, true))
    }

    @Test fun resumeDespiteNewConnectionsOrUpgrade() {
        assertTrue(needsGuide(null, "Appearance", true, true))
        assertFalse(needsGuide(false, "Appearance", false, false))
    }

    @Test fun permissionStepsAlwaysStayInOrder() {
        assertEquals(listOf(GuideRoute.Welcome, GuideRoute.Extensions, GuideRoute.Notifications,
            GuideRoute.Battery, GuideRoute.Appearance, GuideRoute.Finish), guideSteps)
        assertEquals(guideSteps.take(4), restoreSteps("Battery"))
        assertEquals(guideSteps, restoreSteps("Finish"))
    }

    @Test fun progressIsContinuousWhenPagerSwitchesItsNearestPage() {
        assertEquals(1.5f, guidePosition(1, .5f), .0001f)
        assertEquals(1.5f, guidePosition(2, -.5f), .0001f)
        assertEquals(1.51f, guidePosition(2, -.49f), .0001f)
        assertEquals(1.49f, guidePosition(1, .49f), .0001f)
        assertEquals(GuideRoute.Extensions.stepIndex, GuideRoute.Login.stepIndex)
    }

    @Test fun restoreNeverReplaysLogin() {
        assertEquals(GuideRoute.Extensions, restoreSteps("Login").last())
        assertEquals(GuideRoute.Welcome, restoreSteps("unknown").single())
    }
}
