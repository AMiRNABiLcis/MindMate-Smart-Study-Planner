package com.example.mindmate.agent

import java.time.Clock
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/**
 * Pending destructive or overwrite tool call awaiting explicit user confirmation.
 */
data class PendingAction(
    val toolCall: ToolCall,
    val description: String,
    internal val remainingCalls: List<ToolCall> = emptyList(),
    internal val messages: List<LlmMessage> = emptyList(),
    internal val step: Int = 0
)

/**
 * Final outcome of an [AgentOrchestrator] turn.
 */
sealed class AgentResult {
    data class Text(val message: String) : AgentResult()
    data class NeedsConfirmation(val action: PendingAction) : AgentResult()
    data class Error(val message: String) : AgentResult()
}

/**
 * Runs the tool-calling loop between [LlmClient] and [ToolExecutor]:
 * send user message + tools -> execute tool calls (or pause for confirmation) -> repeat (max 5 steps).
 */
class AgentOrchestrator(
    private val llmClient: LlmClient,
    private val toolExecutor: ToolExecutor,
    private val tools: List<ToolDefinition> = AgentTools.all,
    private val clock: Clock = Clock.systemDefaultZone(),
    private val maxSteps: Int = DEFAULT_MAX_STEPS
) {

    suspend fun run(userMessage: String, history: List<LlmMessage> = emptyList()): AgentResult {
        if (userMessage.isBlank()) {
            return AgentResult.Error("Please enter a message.")
        }
        val messages = history.toMutableList().apply {
            add(LlmMessage.User(userMessage))
        }
        return runLoop(messages, startStep = 0)
    }

    /**
     * Resumes the agent loop after the user approves or declines a [PendingAction].
     */
    suspend fun confirm(action: PendingAction, approved: Boolean): AgentResult {
        val messages = action.messages.toMutableList()
        val resultText = if (approved) {
            toolExecutor.execute(action.toolCall)
        } else {
            "User cancelled the action '${action.toolCall.name}'."
        }
        messages.add(LlmMessage.ToolResult(action.toolCall.name, resultText))

        // Execute any remaining non-confirmable tool calls from the same model turn.
        for ((index, nextCall) in action.remainingCalls.withIndex()) {
            if (AgentTools.requiresConfirmation(nextCall.name)) {
                return AgentResult.NeedsConfirmation(
                    PendingAction(
                        toolCall = nextCall,
                        description = describeAction(nextCall),
                        remainingCalls = action.remainingCalls.drop(index + 1),
                        messages = messages.toList(),
                        step = action.step
                    )
                )
            }
            val nextResult = toolExecutor.execute(nextCall)
            messages.add(LlmMessage.ToolResult(nextCall.name, nextResult))
        }

        return runLoop(messages, startStep = action.step + 1)
    }

    private suspend fun runLoop(messages: MutableList<LlmMessage>, startStep: Int): AgentResult {
        val systemPrompt = buildSystemPrompt()

        for (step in startStep until maxSteps) {
            when (val response = llmClient.generate(systemPrompt, messages, tools)) {
                is LlmResponse.Text -> return AgentResult.Text(response.content)
                is LlmResponse.Error -> return AgentResult.Error(response.message)
                is LlmResponse.ToolCalls -> {
                    messages.add(LlmMessage.ModelToolCalls(response.calls))
                    for ((index, call) in response.calls.withIndex()) {
                        if (AgentTools.requiresConfirmation(call.name)) {
                            return AgentResult.NeedsConfirmation(
                                PendingAction(
                                    toolCall = call,
                                    description = describeAction(call),
                                    remainingCalls = response.calls.drop(index + 1),
                                    messages = messages.toList(),
                                    step = step
                                )
                            )
                        }
                        val result = toolExecutor.execute(call)
                        messages.add(LlmMessage.ToolResult(call.name, result))
                    }
                }
            }
        }

        return AgentResult.Error("Reached maximum steps ($maxSteps) without a final response.")
    }

    internal fun buildSystemPrompt(): String {
        val now = ZonedDateTime.now(clock)
        val formattedNow = now.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
        val dayOfWeek = now.dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() }
        val zoneName = now.zone.id

        return """
            You are MindMate Assistant, an AI study planner embedded in the MindMate Android app.
            Current date/time: $formattedNow ($dayOfWeek)
            Timezone: $zoneName

            Use the provided tools to inspect and manage the user's subjects, tasks, study sessions, and focus timer.
            Always resolve relative dates and times (such as "today", "tomorrow 5pm", "next Monday") against the current date/time and timezone above, and pass ISO-8601 timestamps with timezone offset (e.g., 2026-12-22T17:00:00+02:00).
            If a task operation needs a task_id that you do not have yet, call list_subjects first to find the task ID.
            Be concise, accurate, and confirm what you did based only on the tool results.
        """.trimIndent()
    }

    private fun describeAction(call: ToolCall): String = when (call.name) {
        AgentTools.DELETE_TASK -> {
            val taskId = call.arguments["task_id"]
            "Delete task #$taskId permanently?"
        }
        else -> "Confirm executing '${call.name}' with ${call.arguments}?"
    }

    companion object {
        const val DEFAULT_MAX_STEPS = 5
    }
}
