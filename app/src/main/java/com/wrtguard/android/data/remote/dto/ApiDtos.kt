package com.wrtguard.android.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ApiErrorDto(
    val ok: Boolean = false,
    val error: String = "",
    val field: String? = null,
    val code: String? = null,
)

@Serializable
data class PingResponseDto(
    val ok: Boolean = false,
    val service: String = "",
    val version: String = "",
    val timestamp: Long = 0L,
)

@Serializable
data class OpenWrtReleaseDto(
    @SerialName("distrib_release") val distribRelease: String = "unknown",
    @SerialName("distrib_target") val distribTarget: String = "unknown",
    @SerialName("distrib_arch") val distribArch: String = "unknown",
    @SerialName("pkg_mgr") val pkgMgr: String = "opkg",
)

@Serializable
data class VersionResponseDto(
    val ok: Boolean = false,
    val version: String = "",
    val openwrt: OpenWrtReleaseDto = OpenWrtReleaseDto(),
)

@Serializable
data class LoginRequestDto(
    val username: String = "root",
    val password: String = "",
    val token: String? = null,
)

@Serializable
data class LoginResponseDto(
    val ok: Boolean = false,
    val token: String = "",
    @SerialName("auth_type") val authType: String = "ubus",
    val expires: Long = 3600L,
    val error: String? = null,
    val code: String? = null,
)

@Serializable
data class DeviceRuleSummaryDto(
    val id: String = "",
    val name: String = "",
    val enabled: Boolean = true,
    val paused: Boolean = false,
    val status: String = "allowed",
    val blocking: Boolean = false,
    @SerialName("used_sec") val usedSec: Long = 0L,
    @SerialName("limit_sec") val limitSec: Long = 0L,
    @SerialName("remaining_sec") val remainingSec: Long? = null,
    @SerialName("bonus_remaining_sec") val bonusRemainingSec: Long = 0L,
)

@Serializable
data class DeviceDto(
    val mac: String = "",
    val hostname: String = "",
    @SerialName("display_name") val displayName: String = "",
    val ip: String = "",
    val ips: List<String> = emptyList(),
    val ipv6s: List<String> = emptyList(),
    val online: Boolean = false,
    val iface: String = "",
    val sources: List<String> = emptyList(),
    val status: String = "uncontrolled",
    val rules: List<DeviceRuleSummaryDto> = emptyList(),
)

@Serializable
data class GroupDto(
    val id: String = "",
    val name: String = "",
    val members: List<String> = emptyList(),
)

@Serializable
data class DevicesResponseDto(
    val ok: Boolean = false,
    val lang: String = "ru",
    val devices: List<DeviceDto> = emptyList(),
    val groups: List<GroupDto> = emptyList(),
)

@Serializable
data class GroupSaveRequestDto(
    val id: String? = null,
    val name: String,
    val members: List<String>,
)

@Serializable
data class GroupSaveResponseDto(
    val ok: Boolean = false,
    val id: String? = null,
    val group: GroupDto? = null,
    val error: String? = null,
    val code: String? = null,
)

@Serializable
data class DeleteResponseDto(
    val ok: Boolean = false,
    val deleted: String? = null,
    val error: String? = null,
    val code: String? = null,
)

@Serializable
data class ScheduleDto(
    val days: List<Int> = emptyList(),
    val start: String = "",
    val end: String = "",
)

@Serializable
data class RuleStateDto(
    val status: String = "allowed",
    val blocking: Boolean = false,
    @SerialName("used_sec") val usedSec: Long = 0L,
    @SerialName("limit_sec") val limitSec: Long = 0L,
    @SerialName("remaining_sec") val remainingSec: Long? = null,
    @SerialName("bonus_remaining_sec") val bonusRemainingSec: Long = 0L,
)

@Serializable
data class RuleDto(
    val id: String? = null,
    val name: String = "",
    val enabled: Boolean = true,
    val paused: Boolean = false,
    @SerialName("emergency_block") val emergencyBlock: Boolean = false,
    @SerialName("target_type") val targetType: String = "hostname",
    val targets: List<String> = emptyList(),
    @SerialName("rule_type") val ruleType: String = "preset",
    val domains: List<String> = emptyList(),
    val regexes: List<String> = emptyList(),
    val ips: List<String> = emptyList(),
    val ports: List<String> = emptyList(),
    val presets: List<String> = emptyList(),
    val schedules: List<ScheduleDto> = emptyList(),
    @SerialName("daily_limit_min") val dailyLimitMin: Int = 0,
    @SerialName("doh_block") val dohBlock: Boolean = true,
    @SerialName("dot_block") val dotBlock: Boolean = true,
    @SerialName("quic_block") val quicBlock: String = "blocked",
    val state: RuleStateDto? = null,
)

@Serializable
data class RulesResponseDto(
    val ok: Boolean = false,
    val rules: List<RuleDto> = emptyList(),
)

@Serializable
data class RuleSaveResponseDto(
    val ok: Boolean = false,
    val id: String? = null,
    val rule: RuleDto? = null,
    val error: String? = null,
    val field: String? = null,
    val code: String? = null,
)

@Serializable
data class RuleToggleRequestDto(
    val mode: String,
    val value: Boolean? = null,
)

@Serializable
data class RuleToggleResponseDto(
    val ok: Boolean = false,
    val id: String? = null,
    val field: String? = null,
    val value: Boolean? = null,
    val error: String? = null,
    val code: String? = null,
)

@Serializable
data class PresetDto(
    val id: String = "",
    val kind: String = "category",
    val builtin: Boolean = false,
    val customized: Boolean = false,
    val name: String = "",
    @SerialName("name_ru") val nameRu: String = "",
    @SerialName("name_en") val nameEn: String = "",
    val description: String = "",
    @SerialName("desc_ru") val descRu: String = "",
    @SerialName("desc_en") val descEn: String = "",
    @SerialName("rule_type") val ruleType: String = "preset",
    val domains: List<String> = emptyList(),
    val regexes: List<String> = emptyList(),
    val ips: List<String> = emptyList(),
    val ports: List<String> = emptyList(),
    val presets: List<String> = emptyList(),
    @SerialName("daily_limit_min") val dailyLimitMin: Int = 0,
    val schedules: List<ScheduleDto> = emptyList(),
)

@Serializable
data class PresetsResponseDto(
    val ok: Boolean = false,
    val lang: String = "ru",
    val presets: List<PresetDto> = emptyList(),
)

@Serializable
data class PresetSaveRequestDto(
    val id: String? = null,
    @SerialName("name_ru") val nameRu: String? = null,
    @SerialName("name_en") val nameEn: String? = null,
    @SerialName("desc_ru") val descRu: String? = null,
    @SerialName("desc_en") val descEn: String? = null,
    val domains: List<String>? = null,
    val regexes: List<String>? = null,
    val ips: List<String>? = null,
    val ports: List<String>? = null,
)

@Serializable
data class PresetSaveResponseDto(
    val ok: Boolean = false,
    val id: String? = null,
    val error: String? = null,
    val code: String? = null,
)

@Serializable
data class PresetApplyRequestDto(
    @SerialName("preset_id") val presetId: String,
    @SerialName("target_type") val targetType: String,
    val targets: List<String>,
    val name: String? = null,
)

@Serializable
data class QuotaItemDto(
    @SerialName("rule_id") val ruleId: String = "",
    @SerialName("rule_name") val ruleName: String = "",
    val targets: List<String> = emptyList(),
    @SerialName("target_type") val targetType: String = "hostname",
    val status: String = "allowed",
    val blocking: Boolean = false,
    @SerialName("used_sec") val usedSec: Long = 0L,
    @SerialName("limit_sec") val limitSec: Long = 0L,
    @SerialName("remaining_sec") val remainingSec: Long? = null,
    @SerialName("bonus_remaining_sec") val bonusRemainingSec: Long = 0L,
)

@Serializable
data class QuotaResponseDto(
    val ok: Boolean = false,
    val date: String = "",
    val quotas: List<QuotaItemDto> = emptyList(),
)

@Serializable
data class BonusRequestDto(
    @SerialName("rule_id") val ruleId: String,
    val minutes: Int,
)

@Serializable
data class BonusResponseDto(
    val ok: Boolean = false,
    @SerialName("rule_id") val ruleId: String? = null,
    @SerialName("added_minutes") val addedMinutes: Int? = null,
    @SerialName("bonus_until") val bonusUntil: Long? = null,
    val error: String? = null,
    val code: String? = null,
)

@Serializable
data class StatsRowDto(
    val date: String = "",
    val device: String = "",
    val service: String = "",
    val seconds: Long = 0L,
)

@Serializable
data class StatsResponseDto(
    val ok: Boolean = false,
    @SerialName("total_seconds") val totalSeconds: Long = 0L,
    val rows: List<StatsRowDto> = emptyList(),
    @SerialName("by_device") val byDevice: Map<String, Long> = emptyMap(),
    @SerialName("by_service") val byService: Map<String, Long> = emptyMap(),
    @SerialName("by_day") val byDay: Map<String, Long> = emptyMap(),
)

@Serializable
data class StatsClearRequestDto(
    val mode: String,
    @SerialName("reset_quotas") val resetQuotas: Boolean? = null,
    val device: String? = null,
    val days: Int? = null,
)

@Serializable
data class SimpleOkResponseDto(
    val ok: Boolean = false,
    val error: String? = null,
    val code: String? = null,
)

@Serializable
data class StatsFlushResponseDto(
    val ok: Boolean = false,
    val flushed: Boolean = false,
    val error: String? = null,
    val code: String? = null,
)

@Serializable
data class SystemSettingsDto(
    val enabled: Boolean = true,
    val lang: String = "ru",
    @SerialName("poll_interval") val pollInterval: Int = 30,
    @SerialName("flush_interval") val flushInterval: Int = 15,
    @SerialName("stats_retention_days") val statsRetentionDays: Int = 30,
    @SerialName("stats_max_kb") val statsMaxKb: Int = 1024,
    @SerialName("dns_intercept") val dnsIntercept: Boolean = true,
    @SerialName("block_doh") val blockDoh: Boolean = true,
    @SerialName("block_dot") val blockDot: Boolean = true,
    @SerialName("block_quic") val blockQuic: String = "blocked",
    @SerialName("forkop_compat") val forkopCompat: Boolean = true,
    @SerialName("api_enabled") val apiEnabled: Boolean = true,
    @SerialName("api_auth_mode") val apiAuthMode: String = "both",
    @SerialName("api_token_set") val apiTokenSet: Boolean = false,
    @SerialName("update_mirror") val updateMirror: String = "https://gh-proxy.com/https://github.com",
    @SerialName("update_proxy") val updateProxy: String = "",
    @SerialName("lan_iface") val lanIface: String = "br-lan",
    @SerialName("log_level") val logLevel: String = "info",
    @SerialName("log_max_kb") val logMaxKb: Int = 256,
    @SerialName("log_rotate_count") val logRotateCount: Int = 3,
)

@Serializable
data class SystemSettingsUpdateDto(
    val enabled: Boolean? = null,
    val lang: String? = null,
    @SerialName("poll_interval") val pollInterval: Int? = null,
    @SerialName("flush_interval") val flushInterval: Int? = null,
    @SerialName("stats_retention_days") val statsRetentionDays: Int? = null,
    @SerialName("stats_max_kb") val statsMaxKb: Int? = null,
    @SerialName("dns_intercept") val dnsIntercept: Boolean? = null,
    @SerialName("block_doh") val blockDoh: Boolean? = null,
    @SerialName("block_dot") val blockDot: Boolean? = null,
    @SerialName("block_quic") val blockQuic: String? = null,
    @SerialName("forkop_compat") val forkopCompat: Boolean? = null,
    @SerialName("update_mirror") val updateMirror: String? = null,
    @SerialName("update_proxy") val updateProxy: String? = null,
    @SerialName("log_level") val logLevel: String? = null,
    @SerialName("log_max_kb") val logMaxKb: Int? = null,
    @SerialName("log_rotate_count") val logRotateCount: Int? = null,
)

@Serializable
data class EnvironmentDto(
    @SerialName("fw4_active") val fw4Active: Boolean = false,
    @SerialName("wrtguard_table_active") val wrtguardTableActive: Boolean = false,
    @SerialName("dnsmasq_nftset") val dnsmasqNftset: Boolean = false,
    @SerialName("forkop_detected") val forkopDetected: Boolean = false,
    @SerialName("forkop_running") val forkopRunning: Boolean = false,
    @SerialName("priority_prerouting") val priorityPrerouting: Int = -180,
    @SerialName("priority_dns_nat") val priorityDnsNat: Int = -120,
    @SerialName("priority_forward") val priorityForward: Int = -10,
    val compatible: Boolean = true,
)

@Serializable
data class SystemStatusResponseDto(
    val ok: Boolean = false,
    val version: String = "",
    val enabled: Boolean = true,
    val settings: SystemSettingsDto = SystemSettingsDto(),
    val openwrt: OpenWrtReleaseDto = OpenWrtReleaseDto(),
    val environment: EnvironmentDto = EnvironmentDto(),
)

@Serializable
data class UpdateCheckRequestDto(
    val mirror: String = "",
    val proxy: String = "",
)

@Serializable
data class UpdateCheckResponseDto(
    val ok: Boolean = false,
    @SerialName("current_version") val currentVersion: String = "",
    @SerialName("latest_version") val latestVersion: String = "",
    @SerialName("update_available") val updateAvailable: Boolean = false,
    @SerialName("release_url") val releaseUrl: String = "",
    @SerialName("published_at") val publishedAt: String = "",
    val error: String? = null,
)

@Serializable
data class UpdateApplyRequestDto(
    val mirror: String = "",
    val proxy: String = "",
    val version: String = "",
)

@Serializable
data class UpdateApplyResponseDto(
    val ok: Boolean = false,
    val started: Boolean = false,
    @SerialName("log_path") val logPath: String = "/tmp/wrtguard/update.log",
    val error: String? = null,
)

@Serializable
data class LogsResponseDto(
    val ok: Boolean = false,
    @SerialName("log_file") val logFile: String = "",
    @SerialName("log_level") val logLevel: String = "info",
    @SerialName("log_max_kb") val logMaxKb: Int = 256,
    @SerialName("log_rotate_count") val logRotateCount: Int = 3,
    @SerialName("size_bytes") val sizeBytes: Long = 0L,
    @SerialName("total_lines") val totalLines: Int = 0,
    val lines: List<String> = emptyList(),
    @SerialName("rotated_files") val rotatedFiles: List<String> = emptyList(),
)

@Serializable
data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String = "",
    @SerialName("html_url") val htmlUrl: String = "",
    @SerialName("published_at") val publishedAt: String = "",
    val name: String = "",
    val assets: List<GitHubAssetDto> = emptyList(),
)

@Serializable
data class GitHubAssetDto(
    val name: String = "",
    @SerialName("browser_download_url") val browserDownloadUrl: String = "",
    val size: Long = 0L,
)
