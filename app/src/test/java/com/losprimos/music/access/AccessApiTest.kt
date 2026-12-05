package com.losprimos.music.access

import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AccessApiTest {
    private lateinit var server: MockWebServer
    private lateinit var api: AccessApi
    private val req = RedeemRequest("ABCDEFGH", "inst-1", "Pixel", "Pixel 8", "15", "6.0.0")

    @Before
    fun setUp() {
        server = MockWebServer().also { it.start() }
        api = AccessApi(server.url("/").toString())
    }

    @After
    fun tearDown() = server.shutdown()

    @Test
    fun `redeem 200 returns Success with token`() = runBlocking {
        server.enqueue(MockResponse().setBody("""{"token":"tok","device_id":"d1","access_expires_at":null}"""))
        val result = api.redeem(req)
        assertTrue(result is AccessResult.Success)
        assertEquals("tok", (result as AccessResult.Success).value.token)
        assertEquals(null, result.value.accessExpiresAt)
        val recorded = server.takeRequest()
        assertEquals("/api/v1/redeem", recorded.path)
        assertTrue(recorded.body.readUtf8().contains("\"install_id\":\"inst-1\""))
    }

    @Test
    fun `redeem 404 maps error code`() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(404).setBody("""{"error":"invalid_code","message":"Código inválido"}"""))
        val result = api.redeem(req)
        assertEquals(AccessResult.Failure("invalid_code", "Código inválido", 404), result)
    }

    @Test
    fun `503 without json is server_error`() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(503).setBody("<html>down</html>"))
        val result = api.validate("tok", "6.0.0")
        assertTrue(result is AccessResult.Failure)
        assertEquals("server_error", (result as AccessResult.Failure).code)
        assertEquals(503, result.httpStatus)
    }

    @Test
    fun `validate sends bearer token and parses status`() = runBlocking {
        server.enqueue(MockResponse().setBody("""{"status":"active","access_expires_at":"2027-01-01T00:00:00.000Z","server_time":"2026-12-05T12:00:00.000Z"}"""))
        val result = api.validate("tok", "6.0.0")
        assertEquals("active", (result as AccessResult.Success).value.status)
        assertEquals("Bearer tok", server.takeRequest().getHeader("Authorization"))
    }

    @Test
    fun `closed socket is Network`() = runBlocking {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))
        val result = api.redeem(req)
        assertTrue(result is AccessResult.Network)
    }
}
