package com.example.mindmate.agent

/**
 * Conversation message passed to or returned from an [LlmClient].
 */
sealed class LlmMessage {
    data class User(val text: String) : LlmMessage()
    data class ModelText(val text: String) : LlmMessage()
    data class ModelToolCalls(val calls: List<ToolCall>) : LlmMessage()
    data class ToolResult(val name: String, val result: String) : LlmMessage()
}

/**
 * Response from a single [LlmClient.generate] call.
 */
sealed class LlmResponse {
    data class Text(val content: String) : LlmResponse()
    data class ToolCalls(val calls: List<ToolCall>) : LlmResponse()
    data class Error(val message: String) : LlmResponse()
}

/**
 * Minimal abstraction over an LLM provider supporting tool/function calling.
 * Kept intentionally small so tests can provide a FakeLlmClient.
 */
interface LlmClient {
    suspend fun generate(
        systemPrompt: String,
        messages: List<LlmMessage>,
        tools: List<ToolDefinition>
    ): LlmResponse
}
