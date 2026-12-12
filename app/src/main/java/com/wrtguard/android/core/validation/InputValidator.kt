package com.wrtguard.android.core.validation

import com.wrtguard.android.data.remote.dto.ScheduleDto
import java.util.regex.Pattern
import java.util.regex.PatternSyntaxException

object InputValidator {

    private val MAC_REGEX = Regex("^([0-9a-f]{2}:){5}[0-9a-f]{2}$")
    private val IPV4_CIDR_REGEX = Regex("^(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})(/(\\d{1,2}))?$")
    private val PORT_SPEC_REGEX = Regex("^(?:(tcp|udp|both)/)?(\\d{1,5})(?:-(\\d{1,5}))?$")
    private val DOMAIN_LABEL_REGEX = Regex("^[a-z0-9](?:[a-z0-9-]*[a-z0-9])?$")
    private val HHMM_REGEX = Regex("^(\\d{2}):(\\d{2})$")
    private val HOST_REGEX = Regex("^[A-Za-z0-9._:\\[\\]-]+$")

    // ReDoS heuristics matching OpenWrt validate.uc
    private val NESTED_QUANTIFIER_REGEX =
        Regex("\\([^)]*([+*]|\\{[0-9]+,[0-9]*\\})[^)]*\\)\\s*([+*]|\\{[0-9]+,[0-9]*\\})")
    private val OVERLAPPING_ALT_OUTER_REGEX =
        Regex("\\([^)]*\\|[^)]*\\)\\s*([+*]|\\{[0-9]+,[0-9]*\\})")
    private val OVERLAPPING_ALT_INNER_REGEX =
        Regex("\\([^)]*(\\.\\*|\\.\\+|\\[[^\\]]+\\][+*])[^)]*\\|")
    private val ADJACENT_WILDCARD_REGEX =
        Regex("(\\.\\*|\\.\\+)\\s*(\\.\\*|\\.\\+)")
    private val BACKREFERENCE_REGEX = Regex("\\\\[1-9]")

    fun isValidHost(raw: String): Boolean {
        val s = raw.trim()
        if (s.isEmpty() || s.length > 253) return false
        return HOST_REGEX.matches(s)
    }

    fun isValidPort(port: Int): Boolean = port in 1..65535

    fun normalizeMac(raw: String): String? {
        val s = raw.trim().lowercase().replace('-', ':')
        return if (MAC_REGEX.matches(s)) s else null
    }

    fun isValidIpv4Cidr(raw: String): Boolean {
        val m = IPV4_CIDR_REGEX.matchEntire(raw.trim()) ?: return false
        for (i in 1..4) {
            val octet = m.groupValues[i].toIntOrNull() ?: return false
            if (octet !in 0..255) return false
        }
        val maskStr = m.groupValues[6]
        if (maskStr.isNotEmpty()) {
            val mask = maskStr.toIntOrNull() ?: return false
            if (mask !in 0..32) return false
        }
        return true
    }

    fun isValidIpv6Cidr(raw: String): Boolean {
        val parts = raw.trim().split('/')
        if (parts.size > 2) return false
        val addr = parts[0]
        if (parts.size == 2) {
            val prefix = parts[1].toIntOrNull() ?: return false
            if (prefix !in 0..128) return false
        }
        if (!addr.contains(':')) return false
        if (addr.contains(":::")) return false
        if (addr.split("::").size > 2) return false
        return Regex("^[0-9a-fA-F:]+$").matches(addr)
    }

    fun normalizeIpOrCidr(raw: String): String? {
        val s = raw.trim().lowercase()
        return if (isValidIpv4Cidr(s) || isValidIpv6Cidr(s)) s else null
    }

    fun normalizePortSpec(raw: String): String? {
        val s = raw.trim().lowercase()
        val m = PORT_SPEC_REGEX.matchEntire(s) ?: return null
        val proto = m.groupValues[1]
        val p1 = m.groupValues[2].toIntOrNull() ?: return null
        val p2Str = m.groupValues[3]
        val p2 = if (p2Str.isEmpty()) p1 else (p2Str.toIntOrNull() ?: return null)
        if (p1 !in 1..65535 || p2 !in 1..65535 || p1 > p2) return null
        val prefix = if (proto.isEmpty()) "" else "$proto/"
        val range = if (p1 == p2) "$p1" else "$p1-$p2"
        return "$prefix$range"
    }

    fun normalizeDomainOrUrl(raw: String): String? {
        var s = raw.trim().lowercase()
        if (s.isEmpty()) return null
        s = s.replace(Regex("^[a-z][a-z0-9+.-]*://"), "")
        s = s.replace(Regex("^[^/@]+@"), "")
        s = s.replace(Regex("[/?#].*$"), "")
        s = s.replace(Regex(":\\d+$"), "")
        s = s.removePrefix("*.")
        s = s.removeSuffix(".")
        if (s.isEmpty() || s.length > 253 || !s.contains('.')) return null
        val labels = s.split('.')
        for (lbl in labels) {
            if (lbl.isEmpty() || lbl.length > 63 || !DOMAIN_LABEL_REGEX.matches(lbl)) {
                return null
            }
        }
        return s
    }

    sealed interface RegexCheckResult {
        data class Valid(val pattern: String) : RegexCheckResult
        data class InvalidSyntax(val raw: String) : RegexCheckResult
        data class UnsafeRedos(val raw: String) : RegexCheckResult
    }

    fun checkRegexSafe(raw: String): RegexCheckResult {
        val p = raw.trim()
        if (p.isEmpty() || p.length > 200) return RegexCheckResult.InvalidSyntax(raw)
        if (NESTED_QUANTIFIER_REGEX.containsMatchIn(p)) return RegexCheckResult.UnsafeRedos(p)
        if (OVERLAPPING_ALT_OUTER_REGEX.containsMatchIn(p) && OVERLAPPING_ALT_INNER_REGEX.containsMatchIn(p)) {
            return RegexCheckResult.UnsafeRedos(p)
        }
        if (ADJACENT_WILDCARD_REGEX.containsMatchIn(p)) return RegexCheckResult.UnsafeRedos(p)
        if (BACKREFERENCE_REGEX.containsMatchIn(p)) return RegexCheckResult.UnsafeRedos(p)
        return try {
            Pattern.compile(p, Pattern.CASE_INSENSITIVE)
            RegexCheckResult.Valid(p)
        } catch (_: PatternSyntaxException) {
            RegexCheckResult.InvalidSyntax(p)
        }
    }

    fun parseHhmmMinutes(raw: String): Int? {
        val m = HHMM_REGEX.matchEntire(raw.trim()) ?: return null
        val hh = m.groupValues[1].toIntOrNull() ?: return null
        val mm = m.groupValues[2].toIntOrNull() ?: return null
        if (hh !in 0..23 || mm !in 0..59) return null
        return hh * 60 + mm
    }

    enum class ScheduleValidationError {
        EMPTY_DAYS,
        EQUAL_TIMES,
        INVALID_FORMAT,
        OVERLAP,
    }

    private data class Segment(val day: Int, val start: Int, val end: Int)

    fun validateSchedules(schedules: List<ScheduleDto>): ScheduleValidationError? {
        val allSegments = mutableListOf<Segment>()
        for (sched in schedules) {
            val days = sched.days.filter { it in 1..7 }.distinct()
            if (days.isEmpty()) return ScheduleValidationError.EMPTY_DAYS
            val s = parseHhmmMinutes(sched.start) ?: return ScheduleValidationError.INVALID_FORMAT
            val e = parseHhmmMinutes(sched.end) ?: return ScheduleValidationError.INVALID_FORMAT
            if (s == e) return ScheduleValidationError.EQUAL_TIMES

            val newSegments = mutableListOf<Segment>()
            for (d in days) {
                if (s < e) {
                    newSegments.add(Segment(d, s, e))
                } else {
                    newSegments.add(Segment(d, s, 1440))
                    val nextDay = (d % 7) + 1
                    newSegments.add(Segment(nextDay, 0, e))
                }
            }
            for (seg in newSegments) {
                if (allSegments.any { ex -> ex.day == seg.day && seg.start < ex.end && ex.start < seg.end }) {
                    return ScheduleValidationError.OVERLAP
                }
            }
            allSegments.addAll(newSegments)
        }
        return null
    }
}
