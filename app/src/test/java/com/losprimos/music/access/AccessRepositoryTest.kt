package com.losprimos.music.access

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.losprimos.music.constants.AccessLastValidatedKey
import com.losprimos.music.constants.AccessTokenKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class AccessRepositoryTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private lateinit var server: MockWebServer
    private lateinit var store: DataStore<Preferences>
    private val storeScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var now = 1_700_000_000_000L
    private val info = DeviceInfo("Pixel", "Pixel 8", "15", "6.0.0")
    private val day = 24L * 60 * 60 * 1000

    @Before
    fun setUp() {
        server = MockWebServer().also { it.start() }
        store = PreferenceDataStoreFactory.create(scope = storeScope) { tmp.newFile("settings.preferences_pb") }
    }

    @After
    fun tearDown() {
        server.shutdown()
        storeScope.cancel()
    }

    private fun repo() = AccessRepository(store, AccessApi(server.url("/").toString()), { now }, storeScope)

    private suspend fun seedToken(lastValidated: Long) = store.edit {
        it[AccessTokenKey] = "tok"
        it[AccessLastValidatedKey] = lastValidated
    }

    @Test
    fun `no token is Denied none`() = runBlocking {
        assertEquals(AccessState.Denied("none"), repo().refreshFromStore())
    }

    @Test
    fun `redeem success stores token and grants`() = runBlocking {
        server.enqueue(MockResponse().setBody("""{"token":"tok","device_id":"d1","access_expires_at":"2027-01-01T00:00:00.000Z"}"""))
        val r = repo()
        assertEquals(AccessResult.Success(Unit), r.redeem("ABCDEFGH", info))
        assertEquals(AccessState.Granted, r.state.value)
        val prefs = store.data.first()
        assertEquals("tok", prefs[AccessTokenKey])
        assertEquals(now, prefs[AccessLastValidatedKey])
        assertNotNull(r.installId())
    }

    @Test
    fun `redeem failure is passed through and keeps Denied`() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(404).setBody("""{"error":"invalid_code","message":"Código inválido"}"""))
        val r = repo()
        val result = r.redeem("XXXXXXXX", info)
        assertEquals("invalid_code", (result as AccessResult.Failure).code)
        assertNull(store.data.first()[AccessTokenKey])
    }

    @Test
    fun `validate active refreshes lastValidated`() = runBlocking {
        seedToken(now - 2 * day)
        server.enqueue(MockResponse().setBody("""{"status":"active","access_expires_at":null,"server_time":"x"}"""))
        assertEquals(AccessState.Granted, repo().validateNow("6.0.0"))
        assertEquals(now, store.data.first()[AccessLastValidatedKey])
    }

    @Test
    fun `validate blocked keeps the token and denies with reason`() = runBlocking {
        seedToken(now)
        server.enqueue(MockResponse().setBody("""{"status":"blocked","access_expires_at":null,"server_time":"x"}"""))
        val r = repo()
        assertEquals(AccessState.Denied("blocked"), r.validateNow("6.0.0"))
        assertEquals("tok", store.data.first()[AccessTokenKey])
        assertEquals(AccessState.Denied("blocked"), r.refreshFromStore())
        // Unblocked in the panel: next validation lets the user in without retyping the code.
        server.enqueue(MockResponse().setBody("""{"status":"active","access_expires_at":null,"server_time":"x"}"""))
        assertEquals(AccessState.Granted, r.validateNow("6.0.0"))
        assertEquals(AccessState.Granted, r.refreshFromStore())
    }

    @Test
    fun `validate revoked and expired clear the token`() = runBlocking {
        seedToken(now)
        server.enqueue(MockResponse().setBody("""{"status":"revoked","access_expires_at":null,"server_time":"x"}"""))
        assertEquals(AccessState.Denied("revoked"), repo().validateNow("6.0.0"))
        assertNull(store.data.first()[AccessTokenKey])
    }

    @Test
    fun `403 html from a proxy is treated as offline not revoked`() = runBlocking {
        seedToken(now - day)
        server.enqueue(MockResponse().setResponseCode(403).setBody("<html>challenge</html>"))
        assertEquals(AccessState.Granted, repo().validateNow("6.0.0"))
        assertEquals("tok", store.data.first()[AccessTokenKey])
    }

    @Test
    fun `server 503 within grace keeps Granted`() = runBlocking {
        seedToken(now - 2 * day)
        server.enqueue(MockResponse().setResponseCode(503).setBody("down"))
        assertEquals(AccessState.Granted, repo().validateNow("6.0.0"))
        assertEquals("tok", store.data.first()[AccessTokenKey])
    }

    @Test
    fun `network error after 8 days offline denies but keeps token`() = runBlocking {
        seedToken(now - 8 * day)
        server.shutdown()
        val r = repo()
        assertEquals(AccessState.Denied("offline_grace_expired"), r.validateNow("6.0.0"))
        assertEquals("tok", store.data.first()[AccessTokenKey])
        assertEquals(AccessState.Denied("offline_grace_expired"), r.refreshFromStore())
    }

    @Test
    fun `expiry is decided by the server not the local clock`() = runBlocking {
        seedToken(now)
        store.edit { it[com.losprimos.music.constants.AccessExpiresAtKey] = "2000-01-01T00:00:00.000Z" }
        server.enqueue(MockResponse().setBody("""{"status":"active","access_expires_at":"2000-01-01T00:00:00.000Z","server_time":"x"}"""))
        assertEquals(AccessState.Granted, repo().validateNow("6.0.0"))
    }

    @Test
    fun `json unauthorized (401) clears and denies revoked`() = runBlocking {
        seedToken(now)
        server.enqueue(MockResponse().setResponseCode(401).setBody("""{"error":"unauthorized","message":"x"}"""))
        assertEquals(AccessState.Denied("revoked"), repo().validateNow("6.0.0"))
        assertNull(store.data.first()[AccessTokenKey])
    }
}
