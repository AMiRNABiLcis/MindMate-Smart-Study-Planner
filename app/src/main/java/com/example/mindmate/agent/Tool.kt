package com.example.mindmate.agent

/**
 * Schema for a single parameter of an agent tool.
 */
data class ToolParameter(
    val type: String,
    val description: String,
    val enumValues: List<String>? = null
)

/**
 * Schema describing an executable tool exposed to the LLM via function calling.
 */
data class ToolDefinition(
    val name: String,
    val description: String,
    val parameters: Map<String, ToolParameter> = emptyMap(),
    val required: List<String> = emptyList(),
    val requiresConfirmation: Boolean = false
)

/**
 * A concrete tool invocation requested by the LLM.
 */
data class ToolCall(
    val name: String,
    val arguments: Map<String, Any?> = emptyMap(),
    val thoughtSignature: String? = null
)

/**
 * Registry of all MindMate tools exposed to the LLM agent.
 */
object AgentTools {

    const val LIST_SUBJECTS = "list_subjects"
    const val CREATE_SUBJECT = "create_subject"
    const val ADD_TASK = "add_task"
    const val UPDATE_TASK_STATUS = "update_task_status"
    const val DELETE_TASK = "delete_task"
    const val SCHEDULE_STUDY_SESSION = "schedule_study_session"
    const val GET_PROGRESS = "get_progress"
    const val START_FOCUS = "start_focus"

    val all: List<ToolDefinition> = listOf(
        ToolDefinition(
            name = LIST_SUBJECTS,
            description = "List all subjects for the current user along with their study goals and task counts."
        ),
        ToolDefinition(
            name = CREATE_SUBJECT,
            description = "Create a new study subject with a target study goal percentage (1-100).",
            parameters = mapOf(
                "name" to ToolParameter(
                    type = "string",
                    description = "Name of the subject (e.g., Math, Physics)."
                ),
                "study_goal" to ToolParameter(
                    type = "integer",
                    description = "Target study goal percentage from 1 to 100."
                )
            ),
            required = listOf("name", "study_goal")
        ),
        ToolDefinition(
            name = ADD_TASK,
            description = "Add a new task to an existing subject.",
            parameters = mapOf(
                "subject" to ToolParameter(
                    type = "string",
                    description = "Name of the existing subject to add the task to."
                ),
                "title" to ToolParameter(
                    type = "string",
                    description = "Title or description of the task."
                ),
                "priority" to ToolParameter(
                    type = "string",
                    description = "Task priority level.",
                    enumValues = listOf("High", "Medium", "Low")
                ),
                "due_date" to ToolParameter(
                    type = "string",
                    description = "Optional due date/time in ISO-8601 format with timezone offset (e.g. 2026-12-22T17:00:00+02:00)."
                )
            ),
            required = listOf("subject", "title", "priority")
        ),
        ToolDefinition(
            name = UPDATE_TASK_STATUS,
            description = "Update the status of an existing task by its ID.",
            parameters = mapOf(
                "task_id" to ToolParameter(
                    type = "integer",
                    description = "Numeric ID of the task."
                ),
                "status" to ToolParameter(
                    type = "string",
                    description = "New status for the task.",
                    enumValues = listOf("Pending", "In Progress", "Done")
                )
            ),
            required = listOf("task_id", "status")
        ),
        ToolDefinition(
            name = DELETE_TASK,
            description = "Permanently delete a task by its ID. Requires user confirmation.",
            parameters = mapOf(
                "task_id" to ToolParameter(
                    type = "integer",
                    description = "Numeric ID of the task to delete."
                )
            ),
            required = listOf("task_id"),
            requiresConfirmation = true
        ),
        ToolDefinition(
            name = SCHEDULE_STUDY_SESSION,
            description = "Schedule a study session for an existing subject.",
            parameters = mapOf(
                "subject" to ToolParameter(
                    type = "string",
                    description = "Name of the existing subject."
                ),
                "start" to ToolParameter(
                    type = "string",
                    description = "Session start time in ISO-8601 format with timezone offset."
                ),
                "end" to ToolParameter(
                    type = "string",
                    description = "Session end time in ISO-8601 format with timezone offset. Must be after start."
                )
            ),
            required = listOf("subject", "start", "end")
        ),
        ToolDefinition(
            name = GET_PROGRESS,
            description = "Get the user's overall task completion progress, per-subject breakdown, and today's focus sessions."
        ),
        ToolDefinition(
            name = START_FOCUS,
            description = "Start a Pomodoro/focus timer session for a given number of minutes.",
            parameters = mapOf(
                "minutes" to ToolParameter(
                    type = "integer",
                    description = "Duration of the focus session in minutes (1-180)."
                )
            ),
            required = listOf("minutes")
        )
    )

    private val byName: Map<String, ToolDefinition> = all.associateBy { it.name }

    fun find(name: String): ToolDefinition? = byName[name]

    fun requiresConfirmation(name: String): Boolean = byName[name]?.requiresConfirmation == true
}
