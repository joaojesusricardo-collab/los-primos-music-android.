package com.losprimos.music.access

data class RedeemRequest(
    val code: String,
    val installId: String,
    val deviceName: String,
    val model: String,
    val androidVersion: String,
    val appVersion: String,
)

data class RedeemResponse(val token: String, val deviceId: String, val accessExpiresAt: String?)

data class ValidateResponse(val status: String, val accessExpiresAt: String?, val serverTime: String)

sealed class AccessResult<out T> {
    data class Success<T>(val value: T) : AccessResult<T>()
    data class Failure(val code: String, val message: String, val httpStatus: Int) : AccessResult<Nothing>()
    data class Network(val cause: Throwable) : AccessResult<Nothing>()
}
