package com.pranshulgg.recordmaster

import com.pranshulgg.recordmaster.core.record.PlaybackSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class PlaybackSourceTest {
    @Test
    fun onlyAllApplicationsOmitsTheUidFilter() {
        assertNull(PlaybackSource.All.targetUid { error("Unexpected lookup") })
        val single = PlaybackSource.Single("org.example.player")
        assertThrows(IllegalArgumentException::class.java) { single.targetUid { null } }
        assertThrows(IllegalArgumentException::class.java) { single.targetUid { -1 } }
    }

    @Test
    fun eachNewTakeUsesThePackagesCurrentUid() {
        val single = PlaybackSource.Single("org.example.player")
        assertEquals(12000, single.targetUid { packageName ->
            assertEquals("org.example.player", packageName)
            12000
        })
        assertEquals(13000, single.targetUid { 13000 })
    }
}
