package com.example.mindmate

object Validators {

    private const val MIN_PASSWORD_LENGTH = 6
    private const val MIN_NAME_LENGTH = 3
    private const val MIN_STUDY_GOAL = 0
    private const val MAX_STUDY_GOAL = 100
    private const val MAX_SESSION_DURATION_MS = 12L * 60L * 60L * 1000L

    private val EMAIL_REGEX = Regex(
        "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
    )

    fun validateEmail(email: String, emptyMessage: String = "Email is required"): String? {
        val trimmed = email.trim()
        return when {
            trimmed.isEmpty() -> emptyMessage
            !EMAIL_REGEX.matches(trimmed) -> "Please enter a valid email address"
            else -> null
        }
    }

    fun validatePassword(password: String): String? = when {
        password.isEmpty() -> "Password is required"
        password.length < MIN_PASSWORD_LENGTH -> "Password must be at least $MIN_PASSWORD_LENGTH characters"
        else -> null
    }

    fun validateConfirmPassword(password: String, confirmPassword: String): String? = when {
        confirmPassword.isEmpty() -> "Please confirm your password"
        password != confirmPassword -> "Passwords do not match"
        else -> null
    }

    fun validateFullName(
        name: String,
        required: Boolean = true,
        tooShortMessage: String = "Full Name must be at least $MIN_NAME_LENGTH characters"
    ): String? {
        val trimmed = name.trim()
        return when {
            required && trimmed.isEmpty() -> "Full Name is required"
            trimmed.length < MIN_NAME_LENGTH -> tooShortMessage
            else -> null
        }
    }

    fun validateSubjectName(name: String): String? =
        if (name.trim().isEmpty()) "Enter the subject name" else null

    fun validateStudyGoal(goalText: String): String? {
        val goal = goalText.trim().toIntOrNull()
        return if (goal == null || goal !in MIN_STUDY_GOAL..MAX_STUDY_GOAL) {
            "Enter a number from $MIN_STUDY_GOAL to $MAX_STUDY_GOAL"
        } else {
            null
        }
    }

    fun validateTaskTitle(title: String, emptyMessage: String = "Enter task title"): String? =
        if (title.trim().isEmpty()) emptyMessage else null

    fun validateTimeRange(startTime: Long, endTime: Long): String? = when {
        startTime <= 0L || endTime <= 0L -> "Select valid start and end times"
        endTime <= startTime -> "End time must be after start time"
        endTime - startTime > MAX_SESSION_DURATION_MS -> "Study session cannot exceed 12 hours"
        else -> null
    }
}
