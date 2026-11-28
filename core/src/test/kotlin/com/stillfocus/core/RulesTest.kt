package com.stillfocus.core
import kotlin.test.*
import java.time.*
class RulesTest {
 @Test fun timer() { val c=FocusClock(1000,500,60000,1); assertEquals(30000L,c.remaining(1,30500,1)); assertEquals(0L,c.remaining(62000,1,2)) }
 @Test fun overnight() { val s=Schedule(22*60,6*60,setOf(DayOfWeek.MONDAY)); assertTrue(s.active(LocalDateTime.parse("2026-11-24T01:00"))); assertFalse(s.active(LocalDateTime.parse("2026-11-24T07:00"))) }
 @Test fun domain() { assertTrue(hostMatches("m.example.com","example.com")); assertFalse(hostMatches("badexample.com","example.com")) }
 @Test fun safety() { assertNull(blockReason("phone","app",setOf("phone"),setOf("phone"),true,true)); assertNotNull(blockReason("game","app",emptySet(),setOf("game"),true,false)) }
}
