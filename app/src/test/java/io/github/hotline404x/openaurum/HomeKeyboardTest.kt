package io.github.hotline404x.openaurum

import org.junit.Assert.*
import org.junit.Test

class HomeKeyboardTest {
    private val semico = Peripheral(13, "SEMICO USB Keyboard", 0x1a2c, 0x6004, setOf(Role.KEYBOARD), "semico")
    private val aurum = Peripheral(20, "Gaming Keyboard", 0x36ae, 0xfe9c, setOf(Role.KEYBOARD), "v60-input")
    private val mouse = Peripheral(12, "USB Mouse", 1, 2, setOf(Role.MOUSE), "mouse")

    @Test fun genericKeyboardUsesItsLayoutAndMouseIsExcluded() {
        val selected = selectedHomeKeyboard(homeKeyboards(listOf(mouse, semico), false), null, null)
        assertEquals(LayoutSize.FULL, selected?.input?.layoutSize())
        assertFalse(selected!!.isV60)
        assertNull(selectedHomeKeyboard(homeKeyboards(listOf(mouse), false), null, null))
    }

    @Test fun preferenceReturnsWhenKeyboardReconnectsWithNewInputId() {
        val preferred = HomeKeyboard(semico).preference
        assertEquals(aurum, selectedHomeKeyboard(homeKeyboards(listOf(aurum), true), preferred, null)?.input)
        val reconnected = semico.copy(id = 99)
        assertEquals(reconnected, selectedHomeKeyboard(homeKeyboards(listOf(aurum, reconnected), true), preferred, null)?.input)
    }

    @Test fun connectUsesUsbRgbOnlyForTheSelectedV60() {
        assertFalse(usesV60Connection(HomeKeyboard(semico), true, false))
        assertFalse(usesV60Connection(null, false, false))
        assertFalse(usesV60Connection(HomeKeyboard(aurum), false, false))
        assertFalse(usesV60Connection(HomeKeyboard(aurum), true, true))
        assertTrue(usesV60Connection(HomeKeyboard(aurum), true, false))
        assertTrue(usesV60Connection(HomeKeyboard(null), true, false))
    }

    @Test fun homeIdentityUsesOnlyTheUniquelyMatchedUsbDescriptor() {
        val usb = DeviceInfo(74, semico.vid, semico.pid, setOf(Role.KEYBOARD), " Contoso ", " K100 ")
        val choice = HomeKeyboard(semico)
        assertEquals(HomeKeyboardIdentity("Contoso", "K100", "1A2C:6004"),
            homeKeyboardIdentity(choice, listOf(usb), listOf(semico)))
        assertEquals(HomeKeyboardIdentity(null, null, "1A2C:6004"),
            homeKeyboardIdentity(choice, listOf(usb, usb.copy(id = 75)), listOf(semico)))
        assertEquals(HomeKeyboardIdentity(null, null, "1A2C:6004"),
            homeKeyboardIdentity(choice, emptyList(), listOf(semico)))
    }

    @Test fun genericUsbDescriptorDoesNotInventAModel() {
        val usb = DeviceInfo(74, semico.vid, semico.pid, setOf(Role.KEYBOARD), "Generic", "USB Keyboard")
        assertEquals(HomeKeyboardIdentity(null, null, "1A2C:6004"),
            homeKeyboardIdentity(HomeKeyboard(semico), listOf(usb), listOf(semico)))
        assertEquals(HomeKeyboardIdentity("Pichau", "Aurum V60", "36AE:FE9C"),
            homeKeyboardIdentity(HomeKeyboard(aurum), emptyList(), listOf(aurum)))
    }

    @Test fun v60CanAppearViaUsbBeforeAndroidInput() {
        val choices = homeKeyboards(listOf(semico), true)
        assertTrue(choices.first().isV60)
        assertNull(choices.first().input)
        assertEquals(2, homeKeyboards(listOf(semico, aurum), true).size)
    }
}
