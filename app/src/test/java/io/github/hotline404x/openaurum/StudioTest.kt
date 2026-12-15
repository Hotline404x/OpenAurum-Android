package io.github.hotline404x.openaurum

import org.junit.Assert.*
import org.junit.Test

class StudioTest {
    private val target = Attachment("v60", 17, 3)

    @Test fun barsFollowTheChosenTheme() {
        for (theme in 0..5) assertEquals(theme == 1 || theme == 3,Appearance(theme=theme).lightBars)
    }

    @Test fun onlyConnectCanContinueAfterAnEligibleNormalRefusal() {
        fun retry(request: Attachment?=target, probe:Probe?=Probe.INFO, write:Boolean=false,
                  trial:Boolean=false, blocked:Boolean=true, revision:Int=3, demo:Boolean=false) =
            retryConnection(request,target,probe,write,trial,blocked,revision,demo)
        assertTrue(retry())
        assertFalse(retry(null))
        assertFalse(retry(target.copy(id=18)))
        assertFalse(retry(target.copy(name="other")))
        assertFalse(retry(target.copy(revision=2)))
        assertFalse(retry(revision=4))
        assertFalse(retry(demo=true))
        assertFalse(retry(trial=true))
        assertFalse(retry(blocked=false))
        assertFalse(retry(write=true))
        assertFalse(retry(probe=null))
        Probe.entries.filter { it != Probe.INFO }.forEach { assertFalse(retry(probe=it)) }
    }

    @Test fun onePressMayReadButCannotUnlockBeforeVerification() {
        val access = InterfaceAccess()
        access.blocked(target)
        val trial=access.plan(target,true,Probe.INFO,false)
        assertFalse(access.canWrite(target))
        access.readCompleted(target,trial,true)
        assertTrue(access.canWrite(target))
        assertEquals(ClaimPlan.VERIFIED,access.plan(target,false,null,true))
        access.reset()
        assertFalse(access.canWrite(target))
        assertFalse(access.active(target))
        assertThrows(IllegalArgumentException::class.java) { access.plan(target,false,null,true) }
    }

    @Test fun navigationIncludesAudioSyncAndNestedTools() {
        assertEquals(listOf(0,1,5,3,6,8,4),sections)
        assertEquals(1, section(2))
        assertEquals(4, section(7))
        for(i in 0..8) assertTrue(section(i) in sections)
    }
}
