package com.realworldmagic.parkpin.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LateSaveTest {
    private val left = 1_700_000_000_000L

    @Test fun promptTapIsNotLate() {
        assertNull(LateSave.leftCarAt(left, left))
        assertNull(LateSave.leftCarAt(left, left + LateSave.WARN_AFTER_MS - 1))
    }

    @Test fun lateTapReturnsDisconnectTime() {
        assertEquals(left, LateSave.leftCarAt(left, left + LateSave.WARN_AFTER_MS))
        assertEquals(left, LateSave.leftCarAt(left, left + LateSave.MAX_AGE_MS))
    }

    @Test fun ignoresMissingOrImplausibleTimes() {
        assertNull(LateSave.leftCarAt(null, left))
        assertNull(LateSave.leftCarAt(0L, left))
        assertNull(LateSave.leftCarAt(left, left - 60_000L))
        assertNull(LateSave.leftCarAt(left, left + LateSave.MAX_AGE_MS + 1))
    }
}
