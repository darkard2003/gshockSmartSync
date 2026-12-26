package org.avmedia.gshockGoogleSync.ui.others

import org.avmedia.gshockGoogleSync.R
import org.junit.Assert.assertEquals
import org.junit.Test

class WatchImagesTest {

    @Test
    fun `watchImageResId maps known models`() {
        assertEquals(R.drawable.abl_100we, watchImageResId("CASIO ABL-100WE"))
        assertEquals(R.drawable.ga_b2100, watchImageResId("CASIO GA-B2100"))
        assertEquals(R.drawable.ga_b2100, watchImageResId("CASIO GMA-B800"))
        assertEquals(R.drawable.gw_b5600, watchImageResId("CASIO GW-B5600"))
        assertEquals(R.drawable.gw_b5600, watchImageResId("CASIO GMW-B5000"))
        assertEquals(R.drawable.dw_h5600, watchImageResId("CASIO DW-H5600"))
        assertEquals(R.drawable.dw_b5600, watchImageResId("CASIO DW-B5600"))
        assertEquals(R.drawable.ecb_30d, watchImageResId("CASIO ECB-30"))
        assertEquals(R.drawable.ocw_s400, watchImageResId("CASIO OCW-S400"))
        assertEquals(R.drawable.gw_b5600, watchImageResId("UNKNOWN WATCH"))
    }

    @Test
    fun `formatWatchModelTitle splits CASIO prefix cleanly`() {
        assertEquals("" to "", formatWatchModelTitle(""))
        assertEquals("" to "", formatWatchModelTitle("   "))
        assertEquals("CASIO" to "GA-B2100", formatWatchModelTitle("CASIO GA-B2100"))
        assertEquals("CASIO" to "GA-B2100", formatWatchModelTitle("casio   GA-B2100  "))
        assertEquals("CASIO" to "G-SHOCK", formatWatchModelTitle("CASIO"))
        assertEquals("" to "DW-H5600", formatWatchModelTitle("DW-H5600"))
    }
}
