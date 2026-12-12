package com.wrtguard.android.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class ProtocolType {
    HTTP,
    HTTPS,
}

@Serializable
enum class AuthMode {
    UBUS_LOGIN,
    STATIC_TOKEN,
}

@Serializable
enum class AppThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

@Serializable
enum class AppLanguage(val tag: String?) {
    SYSTEM(null),
    RU("ru"),
    EN("en"),
}

@Serializable
data class RouterProfile(
    val id: String,
    val name: String,
    val host: String = DEFAULT_ROUTER_HOST,
    val port: Int = 80,
    val protocol: ProtocolType = ProtocolType.HTTP,
    val authMode: AuthMode = AuthMode.UBUS_LOGIN,
    val username: String = "root",
    val password: String = "",
    val apiToken: String = "",
    val trustSelfSigned: Boolean = false,
    val trustedCertSha256: String? = null,
    val cachedSessionToken: String? = null,
    val cachedSessionExpiresAtMs: Long = 0L,
) {
    fun baseUrl(): String {
        val scheme = if (protocol == ProtocolType.HTTPS) "https" else "http"
        val cleanHost = host.trim().trimEnd('/')
        val formattedHost = if (cleanHost.contains(':') && !cleanHost.startsWith("[")) {
            "[$cleanHost]"
        } else {
            cleanHost
        }
        val defaultPort = if (protocol == ProtocolType.HTTPS) 443 else 80
        return if (port == defaultPort) {
            "$scheme://$formattedHost/"
        } else {
            "$scheme://$formattedHost:$port/"
        }
    }

    fun activeToken(nowMs: Long = System.currentTimeMillis()): String? {
        return when (authMode) {
            AuthMode.STATIC_TOKEN -> apiToken.takeIf { it.isNotBlank() }
            AuthMode.UBUS_LOGIN -> cachedSessionToken?.takeIf {
                it.isNotBlank() && (cachedSessionExpiresAtMs == 0L || nowMs < cachedSessionExpiresAtMs)
            }
        }
    }

    companion object {
        const val DEFAULT_ROUTER_HOST = "192.168.1.1"
        const val DEFAULT_MIRROR_URL = "https://gh-proxy.com/https://github.com"
    }
}

@Serializable
data class AppPreferences(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val autoRefreshSeconds: Int = 30,
    val updateMirrorUrl: String = RouterProfile.DEFAULT_MIRROR_URL,
    val updateProxyUrl: String = "",
)

sealed interface NetworkResult<out T> {
    data class Success<T>(val data: T) : NetworkResult<T>
    data class Error(
        val type: ErrorType,
        val message: String = "",
        val field: String? = null,
        val code: String? = null,
        val untrustedCert: UntrustedCertInfo? = null,
    ) : NetworkResult<Nothing>
}

enum class ErrorType {
    UNAUTHORIZED,
    API_DISABLED,
    VALIDATION,
    NOT_FOUND,
    TIMEOUT,
    UNREACHABLE,
    UNTRUSTED_CERT,
    UPSTREAM_ERROR,
    UNKNOWN,
}

data class UntrustedCertInfo(
    val sha256: String,
    val subject: String,
    val issuer: String,
)
