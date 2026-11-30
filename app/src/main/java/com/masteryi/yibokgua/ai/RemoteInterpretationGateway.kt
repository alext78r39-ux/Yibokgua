package com.masteryi.yibokgua.ai

import com.masteryi.engine.iching.InterpretationGateway
import com.masteryi.engine.iching.InterpretationRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class RemoteInterpretationGateway(
    private val endpoint: String,
    private val model: String,
    private val apiKey: String
) : InterpretationGateway {

    override suspend fun interpret(request: InterpretationRequest): String = withContext(Dispatchers.IO) {
        require(endpoint.isNotBlank()) { "尚未設定 AI 解讀端點" }
        require(model.isNotBlank()) { "尚未設定 AI 模型" }

        val messages = JSONArray()
            .put(JSONObject().put("role", "system").put("content", request.systemPrompt))
            .put(JSONObject().put("role", "user").put("content", request.userPrompt))
        val body = JSONObject()
            .put("model", model)
            .put("messages", messages)
            .put("temperature", 0.2)
            .toString()

        val connection = URL(endpoint).openConnection() as HttpURLConnection
        connection.requestMethod = "POST"
        connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
        connection.setRequestProperty("Accept", "application/json")
        if (apiKey.isNotBlank()) {
            connection.setRequestProperty("Authorization", "Bearer $apiKey")
        }
        connection.doOutput = true
        connection.connectTimeout = 15_000
        connection.readTimeout = 30_000

        try {
            connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val response = (if (connection.responseCode in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (connection.responseCode !in 200..299) {
                throw IOException("AI 解讀端點回傳 ${connection.responseCode}：${response.take(300)}")
            }
            extractContent(response)?.takeIf { it.isNotBlank() }
                ?: throw IOException("AI 解讀端點回傳格式無法解析，請檢查端點是否為 OpenAI 相容格式")
        } finally {
            connection.disconnect()
        }
    }

    private fun extractContent(json: String): String? {
        val match = Regex("\"content\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"").find(json) ?: return null
        return match.groupValues[1]
            .replace("\\n", "\n")
            .replace("\\r", "\r")
            .replace("\\t", "\t")
            .replace("\\\"", "\"")
            .replace("\\\\", "\\")
    }
}
