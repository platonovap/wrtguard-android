package com.wrtguard.android.data.repository

import com.wrtguard.android.data.local.ProfileStorage
import com.wrtguard.android.data.remote.GitHubApiService
import com.wrtguard.android.data.remote.RouterClientFactory
import com.wrtguard.android.data.remote.UntrustedRouterCertificateException
import com.wrtguard.android.data.remote.WrtGuardApiService
import com.wrtguard.android.data.remote.dto.*
import com.wrtguard.android.domain.model.AuthMode
import com.wrtguard.android.domain.model.ErrorType
import com.wrtguard.android.domain.model.NetworkResult
import com.wrtguard.android.domain.model.RouterProfile
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import retrofit2.Response
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLHandshakeException

data class ConnectionCheckResult(
    val ping: PingResponseDto,
    val version: VersionResponseDto,
    val token: String?,
    val expiresAtMs: Long,
)

class WrtGuardRepository(
    private val storage: ProfileStorage,
    private val clientFactory: RouterClientFactory,
    private val json: Json = Json { ignoreUnknownKeys = true },
) {
    private val authMutex = Mutex()
    private val gitHubApi: GitHubApiService by lazy { clientFactory.createGitHubService() }

    private fun apiFor(profile: RouterProfile, overrideToken: String? = null): WrtGuardApiService {
        return clientFactory.createApiService(profile) {
            overrideToken ?: storage.activeProfile()?.takeIf { it.id == profile.id }?.activeToken()
                ?: profile.activeToken()
        }
    }

    suspend fun testAndAuthenticate(profile: RouterProfile): NetworkResult<ConnectionCheckResult> {
        val tempTokenHolder = arrayOf(profile.activeToken())
        val api = clientFactory.createApiService(profile) { tempTokenHolder[0] }

        val pingRes = executeRaw { api.ping() }
        if (pingRes is NetworkResult.Error) return pingRes
        val ping = (pingRes as NetworkResult.Success).data

        val verRes = executeRaw { api.version() }
        if (verRes is NetworkResult.Error) return verRes
        val version = (verRes as NetworkResult.Success).data

        var resolvedToken = profile.activeToken()
        var expiresAtMs = profile.cachedSessionExpiresAtMs

        if (profile.authMode == AuthMode.UBUS_LOGIN) {
            val loginRes = executeRaw {
                api.login(LoginRequestDto(username = profile.username, password = profile.password))
            }
            if (loginRes is NetworkResult.Error) return loginRes
            val login = (loginRes as NetworkResult.Success).data
            if (!login.ok || login.token.isBlank()) {
                return NetworkResult.Error(ErrorType.UNAUTHORIZED, login.error ?: "")
            }
            resolvedToken = login.token
            val ttlSec = if (login.expires > 60L) login.expires - 30L else login.expires
            expiresAtMs = System.currentTimeMillis() + ttlSec * 1000L
            tempTokenHolder[0] = resolvedToken
        } else {
            val tok = profile.apiToken.trim()
            if (tok.isBlank()) {
                return NetworkResult.Error(ErrorType.UNAUTHORIZED)
            }
            resolvedToken = tok
            tempTokenHolder[0] = tok
            // Verify token works against a protected endpoint
            val statusRes = executeRaw { api.getSystemStatus() }
            if (statusRes is NetworkResult.Error) return statusRes
        }

        return NetworkResult.Success(
            ConnectionCheckResult(
                ping = ping,
                version = version,
                token = resolvedToken,
                expiresAtMs = expiresAtMs,
            ),
        )
    }

    suspend fun getDevices(): NetworkResult<DevicesResponseDto> =
        callAuthenticated { api -> api.getDevices() }

    suspend fun saveGroup(request: GroupSaveRequestDto): NetworkResult<GroupSaveResponseDto> =
        callAuthenticated { api -> api.saveGroup(request) }

    suspend fun deleteGroup(id: String): NetworkResult<DeleteResponseDto> =
        callAuthenticated { api -> api.deleteGroup(id) }

    suspend fun getRules(): NetworkResult<RulesResponseDto> =
        callAuthenticated { api -> api.getRules() }

    suspend fun validateRule(rule: RuleDto): NetworkResult<RuleSaveResponseDto> =
        callAuthenticated { api -> api.validateRule(rule) }

    suspend fun createRule(rule: RuleDto): NetworkResult<RuleSaveResponseDto> =
        callAuthenticated { api -> api.createRule(rule) }

    suspend fun updateRule(id: String, rule: RuleDto): NetworkResult<RuleSaveResponseDto> =
        callAuthenticated { api -> api.updateRule(id, rule) }

    suspend fun deleteRule(id: String): NetworkResult<DeleteResponseDto> =
        callAuthenticated { api -> api.deleteRule(id) }

    suspend fun toggleRule(
        id: String,
        mode: String,
        value: Boolean? = null,
    ): NetworkResult<RuleToggleResponseDto> =
        callAuthenticated { api -> api.toggleRule(id, RuleToggleRequestDto(mode = mode, value = value)) }

    suspend fun getPresets(): NetworkResult<PresetsResponseDto> =
        callAuthenticated { api -> api.getPresets() }

    suspend fun savePreset(request: PresetSaveRequestDto): NetworkResult<PresetSaveResponseDto> =
        callAuthenticated { api -> api.savePreset(request) }

    suspend fun applyPreset(request: PresetApplyRequestDto): NetworkResult<RuleSaveResponseDto> =
        callAuthenticated { api -> api.applyPreset(request) }

    suspend fun getQuota(ruleId: String? = null): NetworkResult<QuotaResponseDto> =
        callAuthenticated { api -> api.getQuota(ruleId) }

    suspend fun grantBonus(ruleId: String, minutes: Int): NetworkResult<BonusResponseDto> =
        callAuthenticated { api -> api.grantBonus(BonusRequestDto(ruleId = ruleId, minutes = minutes)) }

    suspend fun getStats(
        dateFrom: String? = null,
        dateTo: String? = null,
        device: String? = null,
        service: String? = null,
    ): NetworkResult<StatsResponseDto> =
        callAuthenticated { api -> api.getStats(dateFrom, dateTo, device, service) }

    suspend fun clearStats(request: StatsClearRequestDto): NetworkResult<SimpleOkResponseDto> =
        callAuthenticated { api -> api.clearStats(request) }

    suspend fun flushStats(): NetworkResult<StatsFlushResponseDto> =
        callAuthenticated { api -> api.flushStats() }

    suspend fun getSystemStatus(): NetworkResult<SystemStatusResponseDto> =
        callAuthenticated { api -> api.getSystemStatus() }

    suspend fun updateSystemSettings(update: SystemSettingsUpdateDto): NetworkResult<SystemStatusResponseDto> =
        callAuthenticated { api -> api.updateSystemSettings(update) }

    suspend fun checkRouterUpdate(mirror: String, proxy: String): NetworkResult<UpdateCheckResponseDto> =
        callAuthenticated { api -> api.checkRouterUpdate(UpdateCheckRequestDto(mirror = mirror, proxy = proxy)) }

    suspend fun applyRouterUpdate(
        mirror: String,
        proxy: String,
        version: String = "",
    ): NetworkResult<UpdateApplyResponseDto> =
        callAuthenticated { api -> api.applyRouterUpdate(UpdateApplyRequestDto(mirror, proxy, version)) }

    suspend fun getLogs(
        lines: Int? = null,
        level: String? = null,
    ): NetworkResult<LogsResponseDto> =
        callAuthenticated { api -> api.getLogs(lines, level) }

    suspend fun clearLogs(): NetworkResult<SimpleOkResponseDto> =
        callAuthenticated { api -> api.clearLogs() }

    suspend fun checkAndroidAppUpdate(mirrorUrl: String): NetworkResult<GitHubReleaseDto> {
        val url = buildGitHubReleaseUrl(mirrorUrl)
        return executeRaw { gitHubApi.getLatestRelease(url) }
    }

    private suspend fun <T> callAuthenticated(
        block: suspend (WrtGuardApiService) -> Response<T>,
    ): NetworkResult<T> {
        val profile = storage.activeProfile()
            ?: return NetworkResult.Error(ErrorType.UNAUTHORIZED)

        // Ensure ubus session token exists before first protected call
        if (profile.authMode == AuthMode.UBUS_LOGIN && profile.activeToken().isNullOrBlank()) {
            val refreshed = refreshSession(profile)
            if (refreshed is NetworkResult.Error) return refreshed
        }

        val currentProfile = storage.activeProfile() ?: profile
        val firstResult = executeRaw { block(apiFor(currentProfile)) }

        if (firstResult is NetworkResult.Error &&
            firstResult.type == ErrorType.UNAUTHORIZED &&
            currentProfile.authMode == AuthMode.UBUS_LOGIN &&
            currentProfile.password.isNotBlank()
        ) {
            val refreshed = refreshSession(currentProfile)
            if (refreshed is NetworkResult.Error) return refreshed
            val updated = storage.activeProfile() ?: currentProfile
            return executeRaw { block(apiFor(updated)) }
        }
        return firstResult
    }

    private suspend fun refreshSession(profile: RouterProfile): NetworkResult<String> =
        authMutex.withLock {
            val latest = storage.activeProfile()?.takeIf { it.id == profile.id } ?: profile
            val api = apiFor(latest, overrideToken = "")
            val loginRes = executeRaw {
                api.login(LoginRequestDto(username = latest.username, password = latest.password))
            }
            when (loginRes) {
                is NetworkResult.Success -> {
                    val data = loginRes.data
                    if (data.ok && data.token.isNotBlank()) {
                        val ttl = if (data.expires > 60L) data.expires - 30L else data.expires
                        storage.updateActiveToken(
                            profileId = latest.id,
                            token = data.token,
                            expiresAtMs = System.currentTimeMillis() + ttl * 1000L,
                        )
                        NetworkResult.Success(data.token)
                    } else {
                        NetworkResult.Error(ErrorType.UNAUTHORIZED, data.error ?: "")
                    }
                }
                is NetworkResult.Error -> loginRes
            }
        }

    private suspend fun <T> executeRaw(call: suspend () -> Response<T>): NetworkResult<T> {
        return try {
            val resp = call()
            if (resp.isSuccessful) {
                val body = resp.body()
                if (body != null) {
                    NetworkResult.Success(body)
                } else {
                    NetworkResult.Error(ErrorType.UNKNOWN, "Empty response body")
                }
            } else {
                parseHttpError(resp)
            }
        } catch (ex: UntrustedRouterCertificateException) {
            NetworkResult.Error(
                type = ErrorType.UNTRUSTED_CERT,
                message = ex.message ?: "",
                untrustedCert = ex.certInfo,
            )
        } catch (ex: SSLHandshakeException) {
            val cause = ex.cause
            if (cause is UntrustedRouterCertificateException) {
                NetworkResult.Error(
                    type = ErrorType.UNTRUSTED_CERT,
                    message = cause.message ?: "",
                    untrustedCert = cause.certInfo,
                )
            } else {
                NetworkResult.Error(ErrorType.UNREACHABLE, ex.localizedMessage ?: "SSL error")
            }
        } catch (_: SocketTimeoutException) {
            NetworkResult.Error(ErrorType.TIMEOUT)
        } catch (_: ConnectException) {
            NetworkResult.Error(ErrorType.UNREACHABLE)
        } catch (_: UnknownHostException) {
            NetworkResult.Error(ErrorType.UNREACHABLE)
        } catch (ex: IOException) {
            NetworkResult.Error(ErrorType.UNREACHABLE, ex.localizedMessage ?: "")
        } catch (ex: Exception) {
            NetworkResult.Error(ErrorType.UNKNOWN, ex.localizedMessage ?: "")
        }
    }

    private fun <T> parseHttpError(resp: Response<T>): NetworkResult.Error {
        val raw = runCatching { resp.errorBody()?.string() }.getOrNull().orEmpty()
        val parsed = runCatching { json.decodeFromString<ApiErrorDto>(raw) }.getOrNull()
        val type = when {
            resp.code() == 401 || parsed?.code == "UNAUTHORIZED" -> ErrorType.UNAUTHORIZED
            resp.code() == 403 || parsed?.code == "API_DISABLED" -> ErrorType.API_DISABLED
            resp.code() == 404 || parsed?.code == "NOT_FOUND" -> ErrorType.NOT_FOUND
            resp.code() == 400 -> ErrorType.VALIDATION
            resp.code() == 502 -> ErrorType.UPSTREAM_ERROR
            else -> ErrorType.UNKNOWN
        }
        val cleanMessage = parsed?.error?.takeIf { it.isNotBlank() }
            ?: sanitizeRawErrorBody(raw).ifBlank { "HTTP ${resp.code()}" }
        val resolvedCode = parsed?.code ?: if (resp.code() == 502 && looksLikeHtml(raw)) "BAD_GATEWAY" else null
        return NetworkResult.Error(
            type = type,
            message = cleanMessage,
            field = parsed?.field,
            code = resolvedCode,
        )
    }

    private fun looksLikeHtml(raw: String): Boolean {
        val t = raw.trimStart()
        return t.startsWith("<") ||
            t.contains("<html", ignoreCase = true) ||
            t.contains("<h1>", ignoreCase = true)
    }

    private fun sanitizeRawErrorBody(raw: String): String {
        if (raw.isBlank()) return ""
        val stripped = if (looksLikeHtml(raw)) {
            raw.replace(Regex("<[^>]*>"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
        } else {
            raw.trim()
        }
        return if (stripped.length > 240) stripped.take(240) + "…" else stripped
    }

    companion object {
        fun buildGitHubReleaseUrl(mirror: String): String {
            val trimmed = mirror.trim().trimEnd('/')
            val apiPath = "https://api.github.com/repos/platonovap/wrtguard-android/releases/latest"
            if (trimmed.isEmpty()) return apiPath
            val base = trimmed.replace(Regex("/https://github\\.com.*$"), "")
            return "$base/$apiPath"
        }
    }
}
