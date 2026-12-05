package com.losprimos.music.ui.screens.access

import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.losprimos.music.BuildConfig
import com.losprimos.music.access.AccessRepository
import com.losprimos.music.access.AccessResult
import com.losprimos.music.access.DeviceInfo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class GateUiState(
    val code: String = "",
    val loading: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class AccessGateViewModel @Inject constructor(
    private val repository: AccessRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(GateUiState())
    val uiState: StateFlow<GateUiState> = _uiState

    var deviceInfo: DeviceInfo = DeviceInfo(
        deviceName = runCatching { "${Build.MANUFACTURER} ${Build.MODEL}".trim() }.getOrDefault("Android"),
        model = runCatching { Build.MODEL ?: "" }.getOrDefault(""),
        androidVersion = runCatching { Build.VERSION.RELEASE ?: "" }.getOrDefault(""),
        appVersion = BuildConfig.VERSION_NAME,
    )

    fun onCodeChange(raw: String) {
        val cleaned = raw.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }.take(CODE_LENGTH)
        _uiState.update { it.copy(code = cleaned, error = null) }
    }

    /** Re-checks the token with the server (used after the offline grace ran out). */
    fun retryValidation() {
        if (_uiState.value.loading) return
        _uiState.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            val state = repository.validateNow(deviceInfo.appVersion)
            _uiState.update {
                it.copy(
                    loading = false,
                    error = if (state is com.losprimos.music.access.AccessState.Denied && state.reason == "offline_grace_expired") MESSAGE_NETWORK else null,
                )
            }
        }
    }

    fun submit() {
        val current = _uiState.value
        if (current.loading) return
        if (current.code.length < CODE_LENGTH) {
            _uiState.update { it.copy(error = MESSAGE_INCOMPLETE) }
            return
        }
        _uiState.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            val result = repository.redeem(current.code, deviceInfo)
            _uiState.update {
                it.copy(
                    loading = false,
                    error = when (result) {
                        is AccessResult.Success -> null
                        is AccessResult.Failure -> messageFor(result.code, result.message)
                        is AccessResult.Network -> MESSAGE_NETWORK
                    },
                )
            }
        }
    }

    companion object {
        const val CODE_LENGTH = 8
        const val MESSAGE_INCOMPLETE = "Código incompleto"
        const val MESSAGE_NETWORK = "Sem conexão. Tente novamente"

        private val MESSAGES = mapOf(
            "invalid_code" to "Código inválido",
            "invite_expired" to "Este convite expirou",
            "invite_exhausted" to "Este convite já foi usado",
            "invite_disabled" to "Este convite foi desativado",
            "device_blocked" to "Este aparelho foi bloqueado",
            "rate_limited" to "Muitas tentativas. Tente em 1 hora",
        )

        fun messageFor(code: String, fallback: String): String =
            MESSAGES[code] ?: fallback.ifBlank { "Não foi possível validar o código" }

        fun deniedMessage(reason: String?): String? = when (reason) {
            "blocked" -> "Seu acesso foi bloqueado"
            "expired" -> "Seu acesso venceu"
            "revoked" -> "Este aparelho foi removido"
            "offline_grace_expired" -> "Conecte-se à internet para confirmar seu acesso"
            else -> null
        }
    }
}
