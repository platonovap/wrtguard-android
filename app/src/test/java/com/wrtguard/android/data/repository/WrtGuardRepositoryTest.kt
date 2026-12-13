package com.wrtguard.android.data.repository

import com.wrtguard.android.data.local.ProfileStorage
import com.wrtguard.android.data.remote.RouterClientFactory
import com.wrtguard.android.domain.model.AppPreferences
import com.wrtguard.android.domain.model.AuthMode
import com.wrtguard.android.domain.model.ErrorType
import com.wrtguard.android.domain.model.NetworkResult
import com.wrtguard.android.domain.model.ProtocolType
import com.wrtguard.android.domain.model.RouterProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class FakeProfileStorage(initialProfiles: List<RouterProfile> = emptyList()) : ProfileStorage {
    private val _profiles = MutableStateFlow(initialProfiles)
    override val profiles: StateFlow<List<RouterProfile>> = _profiles

    private val _activeId = MutableStateFlow(initialProfiles.firstOrNull()?.id)
    override val activeProfileId: StateFlow<String?> = _activeId

    private val _preferences = MutableStateFlow(AppPreferences())
    override val preferences: StateFlow<AppPreferences> = _preferences

    override fun activeProfile(): RouterProfile? =
        _profiles.value.find { it.id == _activeId.value } ?: _profiles.value.firstOrNull()

    override fun saveProfile(profile: RouterProfile, setActive: Boolean) {
        val list = _profiles.value.toMutableList()
        val idx = list.indexOfFirst { it.id == profile.id }
        if (idx >= 0) list[idx] = profile else list.add(profile)
        _profiles.value = list
        if (setActive || _activeId.value == null) _activeId.value = profile.id
    }

    override fun setActiveProfile(id: String) {
        _activeId.value = id
    }

    override fun deleteProfile(id: String) {
        _profiles.value = _profiles.value.filterNot { it.id == id }
        if (_activeId.value == id) _activeId.value = _profiles.value.firstOrNull()?.id
    }

    override fun updateActiveToken(profileId: String, token: String?, expiresAtMs: Long) {
        _profiles.value = _profiles.value.map {
            if (it.id == profileId) it.copy(cachedSessionToken = token, cachedSessionExpiresAtMs = expiresAtMs)
            else it
        }
    }

    override fun updateTrustedCert(profileId: String, sha256: String) {
        _profiles.value = _profiles.value.map {
            if (it.id == profileId) it.copy(trustSelfSigned = true, trustedCertSha256 = sha256)
            else it
        }
    }

    override fun savePreferences(prefs: AppPreferences) {
        _preferences.value = prefs
    }
}

class WrtGuardRepositoryTest {

    private lateinit var server: MockWebServer
    private lateinit var storage: FakeProfileStorage
    private lateinit var repository: WrtGuardRepository

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val profile = RouterProfile(
            id = "home",
            name = "Home",
            host = server.hostName,
            port = server.port,
            protocol = ProtocolType.HTTP,
            authMode = AuthMode.UBUS_LOGIN,
            username = "root",
            password = "secret",
            cachedSessionToken = "old_expired_token",
            cachedSessionExpiresAtMs = System.currentTimeMillis() + 60_000L,
        )
        storage = FakeProfileStorage(listOf(profile))
        repository = WrtGuardRepository(storage, RouterClientFactory())
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `transparently refreshes expired ubus session on 401 and retries request`() = runTest {
        server.enqueue(MockResponse().setResponseCode(401).setBody("""{"ok":false,"code":"UNAUTHORIZED"}"""))
        server.enqueue(
            MockResponse().setResponseCode(200)
                .setBody("""{"ok":true,"token":"fresh_token_123","auth_type":"ubus","expires":3600}"""),
        )
        server.enqueue(
            MockResponse().setResponseCode(200)
                .setBody("""{"ok":true,"lang":"ru","devices":[{"mac":"aa:bb:cc:dd:ee:01","hostname":"notebook","display_name":"notebook","ip":"192.168.1.50","online":true,"status":"allowed","rules":[]}],"groups":[]}"""),
        )

        val result = repository.getDevices()
        assertTrue(result is NetworkResult.Success)
        val devices = (result as NetworkResult.Success).data.devices
        assertEquals(1, devices.size)
        assertEquals("notebook", devices.first().displayName)
        assertEquals("fresh_token_123", storage.activeProfile()?.cachedSessionToken)
    }

    @Test
    fun `parses 400 validation error payload with field`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(400)
                .setBody("""{"ok":false,"error":"Unsafe regular expression","field":"regexes","code":"VALIDATION_ERROR"}"""),
        )

        val res = repository.createRule(com.wrtguard.android.data.remote.dto.RuleDto(name = "Bad"))
        assertTrue(res is NetworkResult.Error)
        val err = res as NetworkResult.Error
        assertEquals(ErrorType.VALIDATION, err.type)
        assertEquals("regexes", err.field)
        assertEquals("Unsafe regular expression", err.message)
    }

    @Test
    fun `buildGitHubReleaseUrl handles direct and gh-proxy mirrors`() {
        assertEquals(
            "https://api.github.com/repos/platonovap/wrtguard-android/releases/latest",
            WrtGuardRepository.buildGitHubReleaseUrl(""),
        )
        assertEquals(
            "https://gh-proxy.com/https://api.github.com/repos/platonovap/wrtguard-android/releases/latest",
            WrtGuardRepository.buildGitHubReleaseUrl("https://gh-proxy.com/https://github.com"),
        )
    }

    @Test
    fun `strips html tags and marks uhttpd 502 Bad Gateway cleanly`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(502)
                .setBody("<h1>Bad Gateway</h1>The process did not produce any response"),
        )

        val res = repository.getDevices()
        assertTrue(res is NetworkResult.Error)
        val err = res as NetworkResult.Error
        assertEquals(ErrorType.UPSTREAM_ERROR, err.type)
        assertEquals("BAD_GATEWAY", err.code)
        assertTrue(!err.message.contains("<h1>"))
    }

    @Test
    fun `fetches logs with query parameters and clears logs`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "ok": true,
                  "log_file": "/tmp/wrtguard/wrtguard.log",
                  "log_level": "debug",
                  "log_max_kb": 512,
                  "log_rotate_count": 3,
                  "size_bytes": 1024,
                  "total_lines": 1,
                  "lines": ["2026-12-13 14:00:00 [INFO] [daemon] Starting wrtguard daemon"],
                  "rotated_files": ["/tmp/wrtguard/wrtguard.log.1"]
                }
                """.trimIndent(),
            ),
        )
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"ok":true}"""))

        val logsRes = repository.getLogs(lines = 100, level = "info")
        assertTrue(logsRes is NetworkResult.Success)
        val logs = (logsRes as NetworkResult.Success).data
        assertEquals("/tmp/wrtguard/wrtguard.log", logs.logFile)
        assertEquals("debug", logs.logLevel)
        assertEquals(512, logs.logMaxKb)
        assertEquals(3, logs.logRotateCount)
        assertEquals(1024L, logs.sizeBytes)
        assertEquals(1, logs.totalLines)
        assertEquals(1, logs.lines.size)
        assertEquals(1, logs.rotatedFiles.size)

        val getReq = server.takeRequest()
        assertEquals("GET", getReq.method)
        assertEquals("/cgi-bin/wrtguard-api/v1/logs?lines=100&level=info", getReq.path)

        val clearRes = repository.clearLogs()
        assertTrue(clearRes is NetworkResult.Success)
        assertTrue((clearRes as NetworkResult.Success).data.ok)

        val delReq = server.takeRequest()
        assertEquals("DELETE", delReq.method)
        assertEquals("/cgi-bin/wrtguard-api/v1/logs", delReq.path)
    }

    @Test
    fun `flushes live stats to flash`() = runTest {
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"ok":true,"flushed":true}"""))

        val res = repository.flushStats()
        assertTrue(res is NetworkResult.Success)
        val data = (res as NetworkResult.Success).data
        assertTrue(data.ok)
        assertTrue(data.flushed)

        val req = server.takeRequest()
        assertEquals("POST", req.method)
        assertEquals("/cgi-bin/wrtguard-api/v1/stats/flush", req.path)
    }
}
