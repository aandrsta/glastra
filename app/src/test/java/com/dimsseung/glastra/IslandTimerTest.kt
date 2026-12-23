package com.dimsseung.glastra

import org.junit.Assert.assertEquals
import org.junit.Test

class IslandTimerTest {
    @Test fun countdownRoundsUpAndStopsAtDeadline() {
        val timer=IslandCountdown(60,61000)
        assertEquals("01:00",islandTime(timer.seconds(1001)))
        assertEquals("00:59",islandTime(timer.seconds(2000)))
        assertEquals(1,timer.seconds(60999))
        assertEquals(0,timer.seconds(61000))
        assertEquals(0,timer.seconds(85000))
        assertEquals(timer,timer.pause(61000))
    }

    @Test fun pausesPreserveSubsecondRemainderAcrossRestarts() {
        val paused=IslandCountdown(60,61000).pause(22001)
        assertEquals(38999L,paused.left(150000))
        assertEquals(paused,paused.pause(30000))
        assertEquals(paused,paused.restored(1000,false))
        val resumed=paused.resume(150000)
        assertEquals(188999L,resumed.deadline)
        assertEquals(resumed,resumed.resume(160000))
        assertEquals(0,resumed.seconds(188999))
    }

    @Test fun onlyRestoresValidDeadlinesWithinTheSameBoot() {
        val running=IslandCountdown(300,301000)
        assertEquals(running,running.restored(250000,true))
        assertEquals(51,running.restored(250000,true).seconds(250000))
        assertEquals(0,running.restored(350000,true).seconds(350000))
        assertEquals(IslandCountdown(),running.restored(250000,false))
        assertEquals(IslandCountdown(),running.restored(900,true))
        assertEquals(IslandCountdown(),IslandCountdown(5,0,5001).restored(5000,true))
        assertEquals(IslandCountdown(),IslandCountdown(5,5100,1000).restored(5000,true))
    }
}
