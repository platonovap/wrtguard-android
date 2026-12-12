package com.wrtguard.android.ui.connect

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wrtguard.android.R
import com.wrtguard.android.core.validation.InputValidator
import com.wrtguard.android.data.local.ProfileStorage
import com.wrtguard.android.data.repository.WrtGuardRepository
import com.wrtguard.android.domain.model.AuthMode
import com.wrtguard.android.domain.model.NetworkResult
import com.wrtguard.android.domain.model.ProtocolType
import com.wrtguard.android.domain.model.RouterProfile
import com.wrtguard.android.domain.model.UntrustedCertInfo
import com.wrtguard.android.ui.common.UiMessage
import com.wrtguard.android.ui.common.toUiMessage
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class ConnectUiState(
    val editingProfileId: String? = null,
    val profileName: String = "",
    val host: String = RouterProfile.DEFAULT_ROUTER_HOST,
    val port: String = "80",
    val protocol: ProtocolType = ProtocolType.HTTP,
    val authMode: AuthMode = AuthMode.UBUS_LOGIN,
    val username: String = "root",
    val password: String = "",
    val apiToken: String = "",
    val trustSelfSigned: Boolean = false,
    val trustedCertSha256: String? = null,
    val isTesting: Boolean = false,
    val isSaving: Boolean = false,
    val hostError: UiMessage? = null,
    val portError: UiMessage? = null,
    val credentialsError: UiMessage? = null,
    val statusMessage: UiMessage? = null,
    val isStatusError: Boolean = false,
    val pendingUntrustedCert: UntrustedCertInfo? = null,
    val pendingConnectAfterTrust: Boolean = false,
)

class ConnectViewModel(
    private val storage: ProfileStorage,
    private val repository: WrtGuardRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ConnectUiState())
    val uiState: StateFlow<ConnectUiState> = _uiState.asStateFlow()

    private val _connectedEvent = MutableSharedFlow<Unit>()
    val connectedEvent: SharedFlow<Unit> = _connectedEvent.asSharedFlow()

    fun loadProfile(profileId: String?) {
        if (profileId == null) {
            _uiState.value = ConnectUiState()
            return
        }
        val p = storage.profiles.value.find { it.id == profileId } ?: return
        _uiState.value = ConnectUiState(
            editingProfileId = p.id,
            profileName = p.name,
            host = p.host,
            port = p.port.toString(),
            protocol = p.protocol,
            authMode = p.authMode,
            username = p.username,
            password = p.password,
            apiToken = p.apiToken,
            trustSelfSigned = p.trustSelfSigned,
            trustedCertSha256 = p.trustedCertSha256,
        )
    }

    fun onProfileNameChange(value: String) = _uiState.update { it.copy(profileName = value) }

    fun onHostChange(value: String) = _uiState.update {
        it.copy(host = value, hostError = null, statusMessage = null)
    }

    fun onPortChange(value: String) = _uiState.update {
        it.copy(port = value.filter(Char::isDigit).take(5), portError = null, statusMessage = null)
    }

    fun onProtocolChange(protocol: ProtocolType) = _uiState.update { state ->
        val currentPort = state.port.toIntOrNull()
        val nextPort = when {
            protocol == ProtocolType.HTTPS && (currentPort == null || currentPort == 80) -> "443"
            protocol == ProtocolType.HTTP && (currentPort == null || currentPort == 443) -> "80"
            else -> state.port
        }
        state.copy(protocol = protocol, port = nextPort, statusMessage = null)
    }

    fun onAuthModeChange(mode: AuthMode) = _uiState.update {
        it.copy(authMode = mode, credentialsError = null, statusMessage = null)
    }

    fun onUsernameChange(value: String) = _uiState.update { it.copy(username = value) }

    fun onPasswordChange(value: String) = _uiState.update {
        it.copy(password = value, credentialsError = null, statusMessage = null)
    }

    fun onApiTokenChange(value: String) = _uiState.update {
        it.copy(apiToken = value, credentialsError = null, statusMessage = null)
    }

    fun onTrustSelfSignedChange(trust: Boolean) = _uiState.update {
        it.copy(
            trustSelfSigned = trust,
            trustedCertSha256 = if (!trust) null else it.trustedCertSha256,
            statusMessage = null,
        )
    }

    fun dismissUntrustedCertDialog() = _uiState.update {
        it.copy(pendingUntrustedCert = null, pendingConnectAfterTrust = false)
    }

    fun confirmUntrustedCert() {
        val cert = _uiState.value.pendingUntrustedCert ?: return
        val shouldConnect = _uiState.value.pendingConnectAfterTrust
        _uiState.update {
            it.copy(
                trustSelfSigned = true,
                trustedCertSha256 = cert.sha256,
                pendingUntrustedCert = null,
                pendingConnectAfterTrust = false,
            )
        }
        if (shouldConnect) {
            saveAndConnect()
        } else {
            testConnection()
        }
    }

    fun testConnection() {
        val draft = validateAndBuildProfile() ?: return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isTesting = true,
                    statusMessage = UiMessage.Resource(R.string.connection_testing),
                    isStatusError = false,
                )
            }
            when (val res = repository.testAndAuthenticate(draft)) {
                is NetworkResult.Success -> {
                    val info = res.data
                    _uiState.update {
                        it.copy(
                            isTesting = false,
                            isStatusError = false,
                            statusMessage = UiMessage.Resource(
                                R.string.connection_ok,
                                listOf(
                                    info.version.version.ifBlank { info.ping.version },
                                    info.version.openwrt.distribRelease,
                                    info.version.openwrt.pkgMgr,
                                ),
                            ),
                        )
                    }
                }
                is NetworkResult.Error -> {
                    if (res.untrustedCert != null) {
                        _uiState.update {
                            it.copy(
                                isTesting = false,
                                statusMessage = null,
                                pendingUntrustedCert = res.untrustedCert,
                                pendingConnectAfterTrust = false,
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isTesting = false,
                                isStatusError = true,
                                statusMessage = res.toUiMessage(),
                            )
                        }
                    }
                }
            }
        }
    }

    fun saveAndConnect() {
        val draft = validateAndBuildProfile() ?: return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSaving = true,
                    statusMessage = UiMessage.Resource(R.string.connection_testing),
                    isStatusError = false,
                )
            }
            when (val res = repository.testAndAuthenticate(draft)) {
                is NetworkResult.Success -> {
                    val finalProfile = draft.copy(
                        cachedSessionToken = res.data.token,
                        cachedSessionExpiresAtMs = res.data.expiresAtMs,
                    )
                    storage.saveProfile(finalProfile, setActive = true)
                    _uiState.update { it.copy(isSaving = false, statusMessage = null) }
                    _connectedEvent.emit(Unit)
                }
                is NetworkResult.Error -> {
                    if (res.untrustedCert != null) {
                        _uiState.update {
                            it.copy(
                                isSaving = false,
                                statusMessage = null,
                                pendingUntrustedCert = res.untrustedCert,
                                pendingConnectAfterTrust = true,
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isSaving = false,
                                isStatusError = true,
                                statusMessage = res.toUiMessage(),
                            )
                        }
                    }
                }
            }
        }
    }

    private fun validateAndBuildProfile(): RouterProfile? {
        val state = _uiState.value
        val host = state.host.trim()
        val portNum = state.port.toIntOrNull()

        val hostErr = if (!InputValidator.isValidHost(host)) {
            UiMessage.Resource(R.string.error_invalid_host)
        } else null

        val portErr = if (portNum == null || !InputValidator.isValidPort(portNum)) {
            UiMessage.Resource(R.string.error_invalid_port)
        } else null

        val credErr = when (state.authMode) {
            AuthMode.UBUS_LOGIN -> if (state.password.isEmpty() && state.username.isBlank()) {
                UiMessage.Resource(R.string.error_empty_credentials)
            } else null
            AuthMode.STATIC_TOKEN -> if (state.apiToken.isBlank()) {
                UiMessage.Resource(R.string.error_empty_credentials)
            } else null
        }

        if (hostErr != null || portErr != null || credErr != null) {
            _uiState.update {
                it.copy(hostError = hostErr, portError = portErr, credentialsError = credErr)
            }
            return null
        }

        val resolvedName = state.profileName.trim().ifBlank { host }
        return RouterProfile(
            id = state.editingProfileId ?: UUID.randomUUID().toString(),
            name = resolvedName,
            host = host,
            port = portNum!!,
            protocol = state.protocol,
            authMode = state.authMode,
            username = state.username.trim().ifBlank { "root" },
            password = state.password,
            apiToken = state.apiToken.trim(),
            trustSelfSigned = state.trustSelfSigned,
            trustedCertSha256 = state.trustedCertSha256,
        )
    }
}
