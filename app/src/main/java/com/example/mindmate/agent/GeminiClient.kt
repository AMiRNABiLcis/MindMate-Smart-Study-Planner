package com.example.mindmate.agent

import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * [LlmClient] implementation backed by the Gemini generateContent REST API with function calling.
 */
class GeminiClient(
    private val apiKey: String,
    private val model: String = DEFAULT_MODEL,
    private val baseUrl: String = DEFAULT_BASE_URL,
    private val httpClient: OkHttpClient = defaultHttpClient()
) : LlmClient {

    private val gson = Gson()

    override suspend fun generate(
        systemPrompt: String,
        messages: List<LlmMessage>,
        tools: List<ToolDefinition>
    ): LlmResponse = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext LlmResponse.Error(
                "Missing Gemini API key. Add GEMINI_API_KEY to local.properties."
            )
        }

        val requestJson = buildRequestBody(systemPrompt, messages, tools)
        val url = "$baseUrl/v1beta/models/$model:generateContent?key=$apiKey"
        val request = Request.Builder()
            .url(url)
            .post(gson.toJson(requestJson).toRequestBody(JSON_MEDIA_TYPE))
            .build()

        try {
            httpClient.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext LlmResponse.Error(parseErrorMessage(response.code, rawBody))
                }
                parseSuccessResponse(rawBody)
            }
        } catch (e: IOException) {
            LlmResponse.Error("Network error contacting Gemini: ${e.message ?: "unknown error"}")
        } catch (e: Exception) {
            LlmResponse.Error("Failed to parse Gemini response: ${e.message ?: "unknown error"}")
        }
    }

    internal fun buildRequestBody(
        systemPrompt: String,
        messages: List<LlmMessage>,
        tools: List<ToolDefinition>
    ): JsonObject {
        val root = JsonObject()

        if (systemPrompt.isNotBlank()) {
            root.add("system_instruction", JsonObject().apply {
                add("parts", JsonArray().apply {
                    add(JsonObject().apply { addProperty("text", systemPrompt) })
                })
            })
        }

        val contents = JsonArray()
        for (msg in messages) {
            contents.add(messageToJson(msg))
        }
        root.add("contents", contents)

        if (tools.isNotEmpty()) {
            val declarations = JsonArray()
            for (tool in tools) {
                declarations.add(toolToJson(tool))
            }
            root.add("tools", JsonArray().apply {
                add(JsonObject().apply {
                    add("function_declarations", declarations)
                })
            })
        }

        return root
    }

    internal fun parseSuccessResponse(rawBody: String): LlmResponse {
        val json = JsonParser.parseString(rawBody).asJsonObject
        val candidates = json.getAsJsonArray("candidates")
        if (candidates == null || candidates.size() == 0) {
            val blockReason = json.getAsJsonObject("promptFeedback")
                ?.get("blockReason")?.asString
            return LlmResponse.Error(
                if (blockReason != null) "Request blocked by Gemini ($blockReason)."
                else "Gemini returned no candidates."
            )
        }

        val parts = candidates[0].asJsonObject
            .getAsJsonObject("content")
            ?.getAsJsonArray("parts")
            ?: return LlmResponse.Error("Gemini response missing content parts.")

        val toolCalls = mutableListOf<ToolCall>()
        val textParts = mutableListOf<String>()

        for (partElement in parts) {
            val part = partElement.asJsonObject
            if (part.has("functionCall")) {
                val fc = part.getAsJsonObject("functionCall")
                val name = fc.get("name").asString
                val argsObj = fc.getAsJsonObject("args")
                val thoughtSig = part.get("thoughtSignature")?.asString
                    ?: part.get("thought_signature")?.asString
                toolCalls.add(
                    ToolCall(
                        name = name,
                        arguments = jsonObjectToMap(argsObj),
                        thoughtSignature = thoughtSig
                    )
                )
            } else if (part.has("text")) {
                textParts.add(part.get("text").asString)
            }
        }

        return when {
            toolCalls.isNotEmpty() -> LlmResponse.ToolCalls(toolCalls)
            textParts.isNotEmpty() -> LlmResponse.Text(textParts.joinToString("\n").trim())
            else -> LlmResponse.Error("Gemini returned an empty response.")
        }
    }

    private fun messageToJson(msg: LlmMessage): JsonObject = when (msg) {
        is LlmMessage.User -> JsonObject().apply {
            addProperty("role", "user")
            add("parts", JsonArray().apply {
                add(JsonObject().apply { addProperty("text", msg.text) })
            })
        }
        is LlmMessage.ModelText -> JsonObject().apply {
            addProperty("role", "model")
            add("parts", JsonArray().apply {
                add(JsonObject().apply { addProperty("text", msg.text) })
            })
        }
        is LlmMessage.ModelToolCalls -> JsonObject().apply {
            addProperty("role", "model")
            add("parts", JsonArray().apply {
                for (call in msg.calls) {
                    add(JsonObject().apply {
                        add("functionCall", JsonObject().apply {
                            addProperty("name", call.name)
                            add("args", gson.toJsonTree(call.arguments))
                        })
                        if (!call.thoughtSignature.isNullOrBlank()) {
                            addProperty("thoughtSignature", call.thoughtSignature)
                        }
                    })
                }
            })
        }
        is LlmMessage.ToolResult -> JsonObject().apply {
            addProperty("role", "user")
            add("parts", JsonArray().apply {
                add(JsonObject().apply {
                    add("functionResponse", JsonObject().apply {
                        addProperty("name", msg.name)
                        add("response", JsonObject().apply {
                            addProperty("result", msg.result)
                        })
                    })
                })
            })
        }
    }

    private fun toolToJson(tool: ToolDefinition): JsonObject = JsonObject().apply {
        addProperty("name", tool.name)
        addProperty("description", tool.description)
        add("parameters", JsonObject().apply {
            addProperty("type", "object")
            add("properties", JsonObject().apply {
                for ((paramName, param) in tool.parameters) {
                    add(paramName, JsonObject().apply {
                        addProperty("type", param.type)
                        addProperty("description", param.description)
                        if (!param.enumValues.isNullOrEmpty()) {
                            add("enum", JsonArray().apply {
                                param.enumValues.forEach { add(it) }
                            })
                        }
                    })
                }
            })
            if (tool.required.isNotEmpty()) {
                add("required", JsonArray().apply {
                    tool.required.forEach { add(it) }
                })
            }
        })
    }

    private fun jsonObjectToMap(obj: JsonObject?): Map<String, Any?> {
        if (obj == null) return emptyMap()
        val result = linkedMapOf<String, Any?>()
        for ((key, value) in obj.entrySet()) {
            result[key] = jsonElementToAny(value)
        }
        return result
    }

    private fun jsonElementToAny(element: JsonElement): Any? = when {
        element.isJsonNull -> null
        element.isJsonPrimitive -> {
            val prim = element.asJsonPrimitive
            when {
                prim.isBoolean -> prim.asBoolean
                prim.isNumber -> {
                    val num = prim.asBigDecimal
                    if (num.stripTrailingZeros().scale() <= 0) num.longValueExact()
                    else num.toDouble()
                }
                else -> prim.asString
            }
        }
        element.isJsonArray -> element.asJsonArray.map { jsonElementToAny(it) }
        element.isJsonObject -> jsonObjectToMap(element.asJsonObject)
        else -> null
    }

    private fun parseErrorMessage(code: Int, rawBody: String): String {
        val apiMessage = runCatching {
            JsonParser.parseString(rawBody).asJsonObject
                .getAsJsonObject("error")
                ?.get("message")?.asString
        }.getOrNull()
        return if (!apiMessage.isNullOrBlank()) {
            "Gemini API error ($code): $apiMessage"
        } else {
            "Gemini API error ($code)."
        }
    }

    companion object {
        const val DEFAULT_MODEL = "gemini-3.5-flash-lite"
        const val DEFAULT_BASE_URL = "https://generativelanguage.googleapis.com"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        private fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }
}
