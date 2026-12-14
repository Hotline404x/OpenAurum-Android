package io.github.hotline404x.openaurum

import org.junit.Assert.*
import org.junit.Test

class InterfaceAccessTest {
    private val device = Attachment("v60", 1003, 4)
    private val boot = InterfaceSpec(0, 0, 3, 1, 1, listOf(EndpointSpec(0x81, 3, 8)))
    private val config = InterfaceSpec(2, 0, 3, 0, 0, listOf(EndpointSpec(0x83, 3, 64)))
    private fun eligible(vararg interfaces: InterfaceSpec) =
        eligibleForTrial(0x36AE, 0xFE9C, 1, interfaces.toList())

    @Test fun expectsSeparateTypingAndVendorInterfaces() {
        assertTrue(eligible(boot, boot.copy(id = 1), config))
        assertTrue(eligible(boot, config.copy(endpoints = config.endpoints + EndpointSpec(3, 3, 64))))
        assertFalse(eligible(config))
        assertFalse(eligible(boot, config.copy(id = 1)))
        assertFalse(eligible(boot, config.copy(alt = 1)))
        assertFalse(eligible(boot, config.copy(protocol = 1)))
        assertFalse(eligible(boot, config.copy(subclass = 1)))
        assertFalse(eligible(boot, config.copy(type = 255)))
        assertFalse(eligible(boot, config, config.copy(alt = 1)))
        assertFalse(eligible(boot, config.copy(endpoints = listOf(EndpointSpec(0x81, 3, 64)))))
        assertFalse(eligible(boot, config.copy(endpoints = listOf(EndpointSpec(0x83, 3, 8)))))
        assertFalse(eligibleForTrial(0x1A2C, 0x6004, 1, listOf(boot, config)))
        assertFalse(eligibleForTrial(0x36AE, 0xFE9C, 2, listOf(boot, config)))
    }

    @Test fun ordinaryClaimAlwaysFirstAndNoImplicitFallback() {
        val flags = mutableListOf<Boolean>()
        fun attempt(plan: ClaimPlan, eligible: Boolean, succeed: Boolean) =
            claimConfiguration(plan, eligible) { flags += it; succeed }
        assertEquals(ClaimResult.BLOCKED, attempt(ClaimPlan.NORMAL, true, false))
        assertEquals(ClaimResult.BLOCKED, attempt(ClaimPlan.VERIFIED, false, false))
        assertEquals(ClaimResult.NORMAL, attempt(ClaimPlan.READ_TRIAL, true, true))
        assertEquals(listOf(false, false, false), flags)
    }

    @Test fun onlyOneFallbackAndNoRetryOnException() {
        for (success in listOf(true, false)) {
            val flags = mutableListOf<Boolean>()
            val result = claimConfiguration(ClaimPlan.READ_TRIAL, true) { flags += it; it && success }
            assertEquals(listOf(false, true), flags)
            assertEquals(if (success) ClaimResult.EXCLUSIVE else ClaimResult.REFUSED, result)
        }
        var count = 0
        assertThrows(SecurityException::class.java) {
            claimConfiguration(ClaimPlan.VERIFIED, true) { count++; throw SecurityException() }
        }
        assertEquals(1, count)
    }

    @Test fun trialRequiresFailureAndMayNeverWrite() {
        val access = InterfaceAccess()
        assertThrows(IllegalArgumentException::class.java) { access.plan(device, true, Probe.INFO, false) }
        access.blocked(device)
        assertThrows(IllegalArgumentException::class.java) { access.plan(device, true, Probe.RED, true) }
        assertThrows(IllegalArgumentException::class.java) { access.plan(device, true, Probe.INFO, true) }
        assertThrows(IllegalArgumentException::class.java) { access.plan(device, true, Probe.CLAIM, false) }
        assertThrows(IllegalArgumentException::class.java) { access.plan(device, false, Probe.RED, true) }
        assertEquals(ClaimPlan.READ_TRIAL, access.plan(device, true, Probe.INFO, false))
        assertFalse(access.canTest(device))
        assertFalse(access.active(device))
        access.readCompleted(device, ClaimPlan.READ_TRIAL, false)
        assertFalse(access.active(device))
    }

    @Test fun verifiedAccessBoundToThisAttachmentOnly() {
        val access = InterfaceAccess()
        access.blocked(device)
        val trial = access.plan(device, true, Probe.INFO, false)
        access.readCompleted(device, trial, true)
        assertEquals(ClaimPlan.VERIFIED, access.plan(device, false, null, true))
        for (other in listOf(device.copy(revision = 5), device.copy(name = "other"), device.copy(id = 1004))) {
            assertThrows(IllegalArgumentException::class.java) { access.plan(other, false, null, true) }
        }
        access.reset()
        assertFalse(access.active(device))
        assertEquals(ClaimPlan.NORMAL, access.plan(device, false, Probe.INFO, false))
    }

    @Test fun onlyCompletedReadUnlocksApply() {
        val access = InterfaceAccess()
        assertFalse(access.canWrite(device))
        assertThrows(IllegalArgumentException::class.java) { access.plan(device, false, null, true) }
        access.readCompleted(device, ClaimPlan.NORMAL, false)
        assertTrue(access.canWrite(device))
        assertEquals(ClaimPlan.NORMAL, access.plan(device, false, null, true))
        access.blocked(device)
        assertFalse(access.canWrite(device))
        val plan = access.plan(device, true, Probe.INFO, false)
        assertFalse(access.canWrite(device))
        access.readCompleted(device, plan, true)
        assertTrue(access.canWrite(device))
        access.reset()
        assertFalse(access.canWrite(device))
    }
}
