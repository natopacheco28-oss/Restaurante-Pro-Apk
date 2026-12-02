package com.restaurantpro.domain

import org.junit.Assert.*
import org.junit.Test

class SecurityTest {
    @Test fun saltedHashesAreDifferentAndVerify() {
        val first=Passwords.hash("secreto-seguro")
        val second=Passwords.hash("secreto-seguro")
        assertNotEquals(first,second)
        assertTrue(Passwords.verify("secreto-seguro",first))
        assertFalse(Passwords.verify("incorrecta",first))
    }
    @Test fun malformedHashesFailClosed() {
        listOf("", "1:x:y", "999999999:x:y", "200000:x:y", "200000::", "a:b:c:d").forEach {
            assertFalse(Passwords.verify("clave",it))
        }
    }
    @Test fun shortPasswordRejected() {
        assertTrue(runCatching { Passwords.hash("123") }.isFailure)
    }
    @Test fun nameNormalizationIsStable() {
        assertEquals("maria lopez",Passwords.normalize("  MARÍA   López  "))
        assertEquals(Passwords.normalize("José"),Passwords.normalize("JOSE"))
    }
    @Test fun onlyAdminCanAdminister() {
        Actor(0,"Dueña","admin").requireAdmin()
        listOf("mesero","cocina","","ADMIN").forEach { role ->
            assertTrue(runCatching { Actor(1,"Usuario",role).requireAdmin() }.isFailure)
        }
    }
    @Test fun fifthFailureBlocksForSixtySeconds() {
        var now=1000L
        val limiter=LoginLimiter { now }
        repeat(4) { limiter.failed("A");limiter.check("A") }
        limiter.failed("A")
        assertTrue(runCatching { limiter.check("A") }.isFailure)
        limiter.check("B")
        now=60999L
        assertTrue(runCatching { limiter.check("A") }.isFailure)
        now=61000L
        limiter.check("A")
    }
    @Test fun successfulLoginResetsCounter() {
        val limiter=LoginLimiter { 1000L }
        repeat(4) { limiter.failed("A") }
        limiter.success("A")
        limiter.failed("A")
        limiter.check("A")
    }
}
