package com.synapse.sensiff

import com.synapse.sensiff.engine.SystemTweakEngine
import com.synapse.sensiff.model.SETTING_UNSET_SENTINEL
import com.synapse.sensiff.shizuku.ShellUserService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SystemTweakEngineTest {

    @Test
    fun smallestWidthDpToDensityDpi_calculatesInverseCorrectly() {
        assertEquals(288, SystemTweakEngine.smallestWidthDpToDensityDpi(1080, 600))
        assertEquals(309, SystemTweakEngine.smallestWidthDpToDensityDpi(1080, 560))
        assertEquals(600, SystemTweakEngine.densityDpiToSmallestWidthDp(1080, 288))
    }

    @Test
    fun smallestWidthDpToDensityDpi_enforcesSafeBounds() {
        assertEquals(
            SystemTweakEngine.MIN_SAFE_DENSITY_DPI,
            SystemTweakEngine.smallestWidthDpToDensityDpi(720, 960)
        )
        assertEquals(
            SystemTweakEngine.MAX_SAFE_DENSITY_DPI,
            SystemTweakEngine.smallestWidthDpToDensityDpi(1440, 320)
        )
    }

    @Test
    fun parseWmSizeSmallestPx_extractsSmallerDimension() {
        val output = "Physical size: 1080x2400\n"
        assertEquals(1080, SystemTweakEngine.parseWmSizeSmallestPx(output, 720))

        val overrideOutput = "Physical size: 2400x1080\nOverride size: 720x1600"
        assertEquals(720, SystemTweakEngine.parseWmSizeSmallestPx(overrideOutput, 1080))
    }

    @Test
    fun parseWmDensity_handlesPhysicalOnlyAndCustomOverride() {
        val physicalOnly = "Physical density: 420"
        assertEquals(
            Pair(420, SETTING_UNSET_SENTINEL),
            SystemTweakEngine.parseWmDensity(physicalOnly, 400)
        )

        val withOverride = "Physical density: 420\nOverride density: 320"
        assertEquals(
            Pair(420, "320"),
            SystemTweakEngine.parseWmDensity(withOverride, 400)
        )
    }

    @Test
    fun shellUserService_blocksCommandInjectionAndAllowsValidCommands() {
        assertTrue(ShellUserService.isCommandAllowed("wm size"))
        assertTrue(ShellUserService.isCommandAllowed("wm density"))
        assertTrue(ShellUserService.isCommandAllowed("wm density 288"))
        assertTrue(ShellUserService.isCommandAllowed("wm density reset"))
        assertTrue(ShellUserService.isCommandAllowed("settings put system pointer_speed 7"))
        assertTrue(ShellUserService.isCommandAllowed("settings put system pointer_speed -2"))
        assertTrue(ShellUserService.isCommandAllowed("settings delete global window_animation_scale"))
        assertTrue(ShellUserService.isCommandAllowed("cmd game mode performance com.dts.freefireth"))

        assertFalse(ShellUserService.isCommandAllowed("wm density 288; rm -rf /"))
        assertFalse(ShellUserService.isCommandAllowed("wm density \$(id)"))
        assertFalse(ShellUserService.isCommandAllowed("wm density 288\nid"))
        assertFalse(ShellUserService.isCommandAllowed("settings put system pointer_speed 7 && id"))
        assertFalse(ShellUserService.isCommandAllowed("cmd game mode performance com.other.app"))
    }
}
