package com.wrtguard.android.core.validation

import com.wrtguard.android.data.remote.dto.ScheduleDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InputValidatorTest {

    @Test
    fun `normalizeMac normalizes dashes and uppercase`() {
        assertEquals("aa:bb:cc:dd:ee:01", InputValidator.normalizeMac("AA-BB-CC-DD-EE-01"))
        assertNull(InputValidator.normalizeMac("aa:bb:cc:dd:ee"))
        assertNull(InputValidator.normalizeMac("zz:bb:cc:dd:ee:01"))
    }

    @Test
    fun `normalizeIpOrCidr validates IPv4 and IPv6`() {
        assertEquals("192.168.1.1", InputValidator.normalizeIpOrCidr(" 192.168.1.1 "))
        assertEquals("91.108.4.0/22", InputValidator.normalizeIpOrCidr("91.108.4.0/22"))
        assertEquals("2001:67c:4e8::/48", InputValidator.normalizeIpOrCidr("2001:67C:4E8::/48"))
        assertNull(InputValidator.normalizeIpOrCidr("999.1.1.1"))
        assertNull(InputValidator.normalizeIpOrCidr("10.0.0.1/33"))
    }

    @Test
    fun `normalizePortSpec validates single ports ranges and protocols`() {
        assertEquals("443", InputValidator.normalizePortSpec("443"))
        assertEquals("tcp/8080", InputValidator.normalizePortSpec("TCP/8080"))
        assertEquals("udp/50000-50100", InputValidator.normalizePortSpec("udp/50000-50100"))
        assertNull(InputValidator.normalizePortSpec("70000"))
        assertNull(InputValidator.normalizePortSpec("500-100"))
    }

    @Test
    fun `normalizeDomainOrUrl strips URL schemes paths and wildcards`() {
        assertEquals("youtube.com", InputValidator.normalizeDomainOrUrl("https://YouTube.com/watch?v=123"))
        assertEquals("tiktok.com", InputValidator.normalizeDomainOrUrl("*.tiktok.com"))
        assertEquals("vk.ru", InputValidator.normalizeDomainOrUrl("http://user@vk.ru:8080/feed#top"))
        assertNull(InputValidator.normalizeDomainOrUrl("localhost"))
        assertNull(InputValidator.normalizeDomainOrUrl("bad domain!"))
    }

    @Test
    fun `checkRegexSafe detects ReDoS patterns and invalid syntax`() {
        assertTrue(InputValidator.checkRegexSafe("^(.*\\.)?roblox\\.com$") is InputValidator.RegexCheckResult.Valid)
        assertTrue(InputValidator.checkRegexSafe("(a+)+") is InputValidator.RegexCheckResult.UnsafeRedos)
        assertTrue(InputValidator.checkRegexSafe(".*.*") is InputValidator.RegexCheckResult.UnsafeRedos)
        assertTrue(InputValidator.checkRegexSafe("[unclosed") is InputValidator.RegexCheckResult.InvalidSyntax)
    }

    @Test
    fun `validateSchedules accepts valid overnight windows and rejects overlaps`() {
        val schoolMode = listOf(
            ScheduleDto(days = listOf(1, 2, 3, 4, 5), start = "08:00", end = "17:00"),
            ScheduleDto(days = listOf(1, 2, 3, 4, 5, 6, 7), start = "21:30", end = "07:00"),
        )
        assertNull(InputValidator.validateSchedules(schoolMode))

        val overlappingOvernight = listOf(
            ScheduleDto(days = listOf(1), start = "22:00", end = "07:00"),
            ScheduleDto(days = listOf(2), start = "06:30", end = "08:00"),
        )
        assertEquals(
            InputValidator.ScheduleValidationError.OVERLAP,
            InputValidator.validateSchedules(overlappingOvernight),
        )

        val equalTimes = listOf(ScheduleDto(days = listOf(1), start = "12:00", end = "12:00"))
        assertEquals(
            InputValidator.ScheduleValidationError.EQUAL_TIMES,
            InputValidator.validateSchedules(equalTimes),
        )
    }

    @Test
    fun `isValidHost and isValidPort work for router inputs`() {
        assertTrue(InputValidator.isValidHost("192.168.1.1"))
        assertTrue(InputValidator.isValidHost("openwrt.lan"))
        assertFalse(InputValidator.isValidHost(""))
        assertTrue(InputValidator.isValidPort(80))
        assertTrue(InputValidator.isValidPort(443))
        assertFalse(InputValidator.isValidPort(0))
        assertFalse(InputValidator.isValidPort(65536))
        assertNotNull(InputValidator.parseHhmmMinutes("23:59"))
    }
}
