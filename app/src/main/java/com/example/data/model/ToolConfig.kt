package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.squareup.moshi.JsonClass

@Entity(tableName = "tool_configs")
data class ToolConfig(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String,
    val systemInstruction: String,
    val parametersJson: String, // JSON representing List<ParameterDefinition>
    val isDefault: Boolean = false
)

@Entity(tableName = "validation_sessions")
data class ValidationSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val toolName: String,
    val userPrompt: String,
    val timestamp: Long = System.currentTimeMillis(),
    val status: String, // "SUCCESS", "FAILED", "HEALING", "PENDING"
    val logsJson: String // JSON representing List<SessionStepLog>
)

@JsonClass(generateAdapter = true)
data class ParameterDefinition(
    val name: String,
    val type: String, // "STRING", "INTEGER", "NUMBER", "BOOLEAN"
    val required: Boolean = false,
    val description: String = "",
    val rules: List<ValidationRule> = emptyList()
)

@JsonClass(generateAdapter = true)
data class ValidationRule(
    val ruleType: String, // "MIN", "MAX", "PATTERN", "ENUM", "NON_EMPTY"
    val ruleValue: String, // Value to check against (e.g., "1", "7", "^[a-zA-Z]+$", "USD,EUR")
    val errorMessage: String
)

@JsonClass(generateAdapter = true)
data class SessionStepLog(
    val stepType: String, // "USER_PROMPT", "TOOL_CALL", "VALIDATION_CHECK", "SELF_HEALING_PROMPT", "FINAL_OUTPUT", "ERROR", "API_RESPONSE"
    val timestamp: Long = System.currentTimeMillis(),
    val title: String,
    val detail: String,
    val isError: Boolean = false,
    val payloadJson: String? = null
)
