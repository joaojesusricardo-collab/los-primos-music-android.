package com.losprimos.music.access

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

class AccessApi(
    baseUrl: String,
    client: OkHttpClient = OkHttpClient(),
) {
    private val base = baseUrl.trimEnd('/')
    private val client = client.newBuilder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    suspend fun redeem(req: RedeemRequest): AccessResult<RedeemResponse> = post(
        path = "/api/v1/redeem",
        body = buildJsonObject {
            put("code", req.code)
            put("install_id", req.installId)
            put("device_name", req.deviceName)
            put("model", req.model)
            put("android_version", req.androidVersion)
            put("app_version", req.appVersion)
        },
    ) { json ->
        RedeemResponse(
            token = json.str("token")!!,
            deviceId = json.str("device_id") ?: "",
            accessExpiresAt = json.str("access_expires_at"),
        )
    }

    suspend fun validate(token: String, appVersion: String): AccessResult<ValidateResponse> = post(
        path = "/api/v1/validate",
        body = buildJsonObject { put("app_version", appVersion) },
        token = token,
    ) { json ->
        ValidateResponse(
            status = json.str("status")!!,
            accessExpiresAt = json.str("access_expires_at"),
            serverTime = json.str("server_time") ?: "",
        )
    }

    private suspend fun <T> post(
        path: String,
        body: JsonObject,
        token: String? = null,
        parse: (JsonObject) -> T,
    ): AccessResult<T> = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(base + path)
            .post(body.toString().toRequestBody(JSON))
            .apply { if (token != null) header("Authorization", "Bearer $token") }
            .build()
        try {
            client.newCall(request).execute().use { response ->
                val text = response.body?.string().orEmpty()
                val json = runCatching { Json.parseToJsonElement(text).jsonObject }.getOrNull()
                if (response.isSuccessful && json != null) {
                    runCatching { AccessResult.Success(parse(json)) }
                        .getOrElse { AccessResult.Failure("server_error", "Resposta inválida", response.code) }
                } else {
                    AccessResult.Failure(
                        code = json?.str("error") ?: "server_error",
                        message = json?.str("message") ?: "Erro no servidor",
                        httpStatus = response.code,
                    )
                }
            }
        } catch (e: IOException) {
            AccessResult.Network(e)
        }
    }

    private fun JsonObject.str(key: String): String? =
        this[key]?.let { el -> runCatching { el.jsonPrimitive.content.takeIf { it != "null" } }.getOrNull() }

    companion object {
        private val JSON = "application/json; charset=utf-8".toMediaType()
    }
}
