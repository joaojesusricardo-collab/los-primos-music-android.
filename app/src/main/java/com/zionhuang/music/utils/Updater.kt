package com.zionhuang.music.utils

import com.zionhuang.music.constants.SOURCE_CODE_REPO
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import org.json.JSONObject

object Updater {
    private val client = HttpClient()
    var lastCheckTime = -1L
        private set

    suspend fun getLatestVersionName(): Result<String> = runCatching {
        val response = client.get("https://api.github.com/repos/$SOURCE_CODE_REPO/releases/latest").bodyAsText()
        val json = JSONObject(response)
        val versionName = json.getString("name")
        lastCheckTime = System.currentTimeMillis()
        versionName
    }
}
