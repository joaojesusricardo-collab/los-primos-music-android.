package com.losprimos.music.ui.screens.access

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.losprimos.music.access.AccessApi
import com.losprimos.music.access.AccessRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class AccessGateViewModelTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private lateinit var server: MockWebServer
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var vm: AccessGateViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        server = MockWebServer().also { it.start() }
        val store = PreferenceDataStoreFactory.create(scope = scope) { tmp.newFile("s.preferences_pb") }
        vm = AccessGateViewModel(AccessRepository(store, AccessApi(server.url("/").toString()), scope = scope))
    }

    @After
    fun tearDown() {
        server.shutdown()
        scope.cancel()
        Dispatchers.resetMain()
    }

    @Test
    fun `onCodeChange keeps only A-Z0-9 uppercased and capped at 8`() {
        vm.onCodeChange("ab-cd1 2x")
        assertEquals("ABCD12X", vm.uiState.value.code)
        vm.onCodeChange("abcdefghijk")
        assertEquals("ABCDEFGH", vm.uiState.value.code)
    }

    @Test
    fun `submit with 7 chars errors without calling the server`() {
        vm.onCodeChange("ABCDEFG")
        vm.submit()
        assertEquals("Código incompleto", vm.uiState.value.error)
        assertEquals(0, server.requestCount)
    }

    @Test
    fun `invalid_code failure maps to message`() {
        server.enqueue(MockResponse().setResponseCode(404).setBody("""{"error":"invalid_code","message":"x"}"""))
        vm.onCodeChange("ABCDEFGH")
        vm.submit()
        waitForIdle()
        assertEquals("Código inválido", vm.uiState.value.error)
        assertFalse(vm.uiState.value.loading)
    }

    @Test
    fun `success clears loading and error`() {
        server.enqueue(MockResponse().setBody("""{"token":"tok","device_id":"d","access_expires_at":null}"""))
        vm.onCodeChange("ABCDEFGH")
        vm.submit()
        waitForIdle()
        assertFalse(vm.uiState.value.loading)
        assertNull(vm.uiState.value.error)
    }

    private fun waitForIdle() {
        val deadline = System.currentTimeMillis() + 5000
        while (vm.uiState.value.loading && System.currentTimeMillis() < deadline) Thread.sleep(20)
    }
}
