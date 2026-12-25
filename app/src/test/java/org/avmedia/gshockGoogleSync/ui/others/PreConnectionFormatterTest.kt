package org.avmedia.gshockGoogleSync.ui.others

import org.junit.Assert.assertEquals
import org.junit.Test

class PreConnectionFormatterTest {

    @Test
    fun formatDeviceNames_stripsCasioPrefix() {
        val items = listOf(
            PreConnectionViewModel.DeviceItem("CASIO GA-B2100", "AA:BB:CC:DD:EE:01", true),
            PreConnectionViewModel.DeviceItem("CASIO GW-B5600", "AA:BB:CC:DD:EE:02", false),
        )

        val formatted = PreConnectionViewModel.formatDeviceNames(items)

        assertEquals("GA-B2100", formatted[0].name)
        assertEquals("GW-B5600", formatted[1].name)
        assertEquals(true, formatted[0].isLastUsed)
        assertEquals(false, formatted[1].isLastUsed)
    }

    @Test
    fun formatDeviceNames_suffixesDuplicates() {
        val items = listOf(
            PreConnectionViewModel.DeviceItem("CASIO GA-B2100", "AA:BB:CC:DD:EE:01", true),
            PreConnectionViewModel.DeviceItem("CASIO GA-B2100", "AA:BB:CC:DD:EE:02", false),
            PreConnectionViewModel.DeviceItem("CASIO GW-B5600", "AA:BB:CC:DD:EE:03", false),
        )

        val formatted = PreConnectionViewModel.formatDeviceNames(items)

        assertEquals("GA-B2100-1", formatted[0].name)
        assertEquals("GA-B2100-2", formatted[1].name)
        assertEquals("GW-B5600", formatted[2].name)
    }
}
