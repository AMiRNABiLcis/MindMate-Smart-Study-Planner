package com.example.mindmate.agent

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiClientTest {

    private val client = GeminiClient(apiKey = "test-key")

    @Test
    fun buildRequestBody_includesSystemInstructionMessagesAndTools() {
        val body = client.buildRequestBody(
            systemPrompt = "Today is 2026-12-21",
            messages = listOf(LlmMessage.User("List my subjects")),
            tools = AgentTools.all
        )

        val systemText = body.getAsJsonObject("system_instruction")
            .getAsJsonArray("parts")[0].asJsonObject
            .get("text").asString
        assertEquals("Today is 2026-12-21", systemText)

        val contents = body.getAsJsonArray("contents")
        assertEquals(1, contents.size())
        assertEquals("user", contents[0].asJsonObject.get("role").asString)

        val declarations = body.getAsJsonArray("tools")[0].asJsonObject
            .getAsJsonArray("function_declarations")
        assertEquals(AgentTools.all.size, declarations.size())
    }

    @Test
    fun parseSuccessResponse_parsesFunctionCall() {
        val json = """
            {
              "candidates": [{
                "content": {
                  "parts": [{
                    "functionCall": {
                      "name": "add_task",
                      "args": {
                        "subject": "Math",
                        "title": "Chapter 3",
                        "priority": "High"
                      }
                    }
                  }]
                }
              }]
            }
        """.trimIndent()

        val response = client.parseSuccessResponse(json)
        assertTrue(response is LlmResponse.ToolCalls)
        val call = (response as LlmResponse.ToolCalls).calls.first()
        assertEquals("add_task", call.name)
        assertEquals("Math", call.arguments["subject"])
        assertEquals("Chapter 3", call.arguments["title"])
    }

    @Test
    fun parseSuccessResponse_parsesText() {
        val json = """
            {
              "candidates": [{
                "content": {
                  "parts": [{ "text": "Done!" }]
                }
              }]
            }
        """.trimIndent()

        val response = client.parseSuccessResponse(json)
        assertEquals(LlmResponse.Text("Done!"), response)
    }

    @Test
    fun thoughtSignature_isPreservedInRequestBody() {
        val json = """
            {
              "candidates": [{
                "content": {
                  "parts": [{
                    "functionCall": { "name": "get_progress", "args": {} },
                    "thoughtSignature": "sig-abc-123"
                  }]
                }
              }]
            }
        """.trimIndent()

        val parsed = client.parseSuccessResponse(json) as LlmResponse.ToolCalls
        assertEquals("sig-abc-123", parsed.calls.first().thoughtSignature)

        val body = client.buildRequestBody(
            systemPrompt = "",
            messages = listOf(
                LlmMessage.User("Show progress"),
                LlmMessage.ModelToolCalls(parsed.calls),
                LlmMessage.ToolResult("get_progress", "0/0 tasks")
            ),
            tools = emptyList()
        )
        val contents = body.getAsJsonArray("contents")
        val modelPart = contents[1].asJsonObject.getAsJsonArray("parts")[0].asJsonObject
        assertEquals("sig-abc-123", modelPart.get("thoughtSignature").asString)
        assertEquals("user", contents[2].asJsonObject.get("role").asString)
    }
}
