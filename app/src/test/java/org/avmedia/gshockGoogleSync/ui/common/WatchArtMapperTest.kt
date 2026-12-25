package org.avmedia.gshockGoogleSync.ui.common

import org.avmedia.gshockGoogleSync.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WatchArtMapperTest {

    @Test
    fun `resolveWatchDrawable maps supported models`() {
        assertEquals(R.drawable.ga_b2100, resolveWatchDrawable("CASIO GA-B2100"))
        assertEquals(R.drawable.gw_b5600, resolveWatchDrawable("CASIO GW-B5600"))
        assertEquals(R.drawable.abl_100we, resolveWatchDrawable("CASIO ABL-100WE"))
        assertEquals(R.drawable.dw_h5600, resolveWatchDrawable("CASIO DW-H5600"))
        assertEquals(R.drawable.dw_b5600, resolveWatchDrawable("CASIO DW-B5600"))
        assertEquals(R.drawable.ecb_30d, resolveWatchDrawable("CASIO ECB-30"))
    }

    @Test
    fun `resolveWatchDrawable falls back to gw_b5600 for unknown models`() {
        assertEquals(R.drawable.gw_b5600, resolveWatchDrawable("UNKNOWN MODEL"))
        assertEquals(R.drawable.gw_b5600, resolveWatchDrawable(""))
    }

    @Test
    fun `isAlwaysConnectedWatch detects continuous models`() {
        assertTrue(isAlwaysConnectedWatch("CASIO DW-H5600"))
        assertTrue(isAlwaysConnectedWatch("CASIO ECB-30"))
        assertFalse(isAlwaysConnectedWatch("CASIO GA-B2100"))
        assertFalse(isAlwaysConnectedWatch("CASIO GW-B5600"))
        assertFalse(isAlwaysConnectedWatch("CASIO ABL-100WE"))
    }

    @Test
    fun `formatWatchModelTitle splits CASIO brand prefix cleanly`() {
        assertEquals("CASIO" to "GA-B2100", formatWatchModelTitle("CASIO GA-B2100"))
        assertEquals("CASIO" to "GW-B5600", formatWatchModelTitle("  casio   GW-B5600  "))
        assertEquals("CASIO" to "G-SHOCK", formatWatchModelTitle("CASIO"))
        assertEquals("" to "CUSTOM-WATCH", formatWatchModelTitle("CUSTOM-WATCH"))
        assertEquals("" to "", formatWatchModelTitle("   "))
    }
}
