package com.losprimos.music.access

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.losprimos.music.constants.AccessDeniedReasonKey
import com.losprimos.music.constants.AccessExpiresAtKey
import com.losprimos.music.constants.AccessLastValidatedKey
import com.losprimos.music.constants.AccessStatusKey
import com.losprimos.music.constants.AccessTokenKey
import com.losprimos.music.constants.InstallIdKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

/**
 * Single source of truth for "may this install use the app".
 * State lives in DataStore; the server decides expiry, the app only decides
 * how long it tolerates being offline (7 days since the last successful validation).
 */
class AccessRepository(
    private val dataStore: DataStore<Preferences>,
    private val api: AccessApi,
    private val clock: () -> Long = System::currentTimeMillis,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) {
    private val _state = MutableStateFlow<AccessState>(AccessState.Loading)
    val state: StateFlow<AccessState> = _state
    private val mutex = Mutex()

    init {
        scope.launch { refreshFromStore() }
    }

    suspend fun refreshFromStore(): AccessState {
        val prefs = dataStore.data.first()
        val next = when {
            prefs[AccessTokenKey] == null -> AccessState.Denied(prefs[AccessDeniedReasonKey] ?: AccessState.REASON_NONE)
            prefs[AccessStatusKey] == AccessState.REASON_OFFLINE_GRACE_EXPIRED -> AccessState.Denied(AccessState.REASON_OFFLINE_GRACE_EXPIRED)
            prefs[AccessStatusKey] == AccessState.REASON_BLOCKED -> AccessState.Denied(AccessState.REASON_BLOCKED)
            else -> AccessState.Granted
        }
        _state.value = next
        return next
    }

    suspend fun hasToken(): Boolean = dataStore.data.first()[AccessTokenKey] != null

    suspend fun installId(): String = mutex.withLock {
        dataStore.data.first()[InstallIdKey] ?: UUID.randomUUID().toString().also { id ->
            dataStore.edit { it[InstallIdKey] = id }
        }
    }

    suspend fun redeem(code: String, info: DeviceInfo): AccessResult<Unit> {
        val result = api.redeem(
            RedeemRequest(
                code = code,
                installId = installId(),
                deviceName = info.deviceName,
                model = info.model,
                androidVersion = info.androidVersion,
                appVersion = info.appVersion,
            )
        )
        return when (result) {
            is AccessResult.Success -> {
                dataStore.edit {
                    it[AccessTokenKey] = result.value.token
                    it[AccessStatusKey] = "active"
                    it[AccessLastValidatedKey] = clock()
                    it.remove(AccessDeniedReasonKey)
                    result.value.accessExpiresAt?.let { exp -> it[AccessExpiresAtKey] = exp } ?: it.remove(AccessExpiresAtKey)
                }
                _state.value = AccessState.Granted
                AccessResult.Success(Unit)
            }
            is AccessResult.Failure -> result
            is AccessResult.Network -> result
        }
    }

    suspend fun validateNow(appVersion: String): AccessState {
        val prefs = dataStore.data.first()
        val token = prefs[AccessTokenKey] ?: return refreshFromStore()
        val next = when (val result = api.validate(token, appVersion)) {
            is AccessResult.Success -> when (result.value.status) {
                "active" -> {
                    dataStore.edit {
                        it[AccessStatusKey] = "active"
                        it[AccessLastValidatedKey] = clock()
                        result.value.accessExpiresAt?.let { exp -> it[AccessExpiresAtKey] = exp } ?: it.remove(AccessExpiresAtKey)
                    }
                    AccessState.Granted
                }
                // Blocked keeps the token: unblocking in the panel lets the user back in without retyping the code.
                "blocked" -> {
                    dataStore.edit { it[AccessStatusKey] = AccessState.REASON_BLOCKED }
                    AccessState.Denied(AccessState.REASON_BLOCKED)
                }
                "expired", "revoked" -> {
                    clear(result.value.status)
                    AccessState.Denied(result.value.status)
                }
                else -> offlineDecision(prefs)
            }
            // Only the API's own JSON "unauthorized" means the token is dead. A 401/403 HTML page
            // from Vercel protection or a proxy is a transient failure, not a revocation.
            is AccessResult.Failure -> if (result.code == "unauthorized") {
                clear(AccessState.REASON_REVOKED)
                AccessState.Denied(AccessState.REASON_REVOKED)
            } else {
                offlineDecision(prefs)
            }
            is AccessResult.Network -> offlineDecision(prefs)
        }
        _state.value = next
        return next
    }

    private suspend fun offlineDecision(prefs: Preferences): AccessState {
        val last = prefs[AccessLastValidatedKey] ?: 0L
        return if (clock() - last <= OFFLINE_GRACE_MS) {
            AccessState.Granted
        } else {
            dataStore.edit { it[AccessStatusKey] = AccessState.REASON_OFFLINE_GRACE_EXPIRED }
            AccessState.Denied(AccessState.REASON_OFFLINE_GRACE_EXPIRED)
        }
    }

    suspend fun clear(reason: String) {
        dataStore.edit {
            it.remove(AccessTokenKey)
            it.remove(AccessStatusKey)
            it.remove(AccessExpiresAtKey)
            it.remove(AccessLastValidatedKey)
            it[AccessDeniedReasonKey] = reason
        }
        _state.value = AccessState.Denied(reason)
    }

    companion object {
        const val OFFLINE_GRACE_MS = 7L * 24 * 60 * 60 * 1000
        const val REVALIDATE_INTERVAL_MS = 24L * 60 * 60 * 1000
    }
}
