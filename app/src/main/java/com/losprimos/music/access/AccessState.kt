package com.losprimos.music.access

sealed class AccessState {
    data object Loading : AccessState()
    data object Granted : AccessState()
    data class Denied(val reason: String?) : AccessState()

    companion object {
        const val REASON_NONE = "none"
        const val REASON_BLOCKED = "blocked"
        const val REASON_EXPIRED = "expired"
        const val REASON_REVOKED = "revoked"
        const val REASON_OFFLINE_GRACE_EXPIRED = "offline_grace_expired"
    }
}

data class DeviceInfo(
    val deviceName: String,
    val model: String,
    val androidVersion: String,
    val appVersion: String,
)
