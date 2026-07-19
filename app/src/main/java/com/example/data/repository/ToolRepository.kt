package com.example.data.repository

import com.example.data.local.ToolDao
import com.example.data.local.ValidationSessionDao
import com.example.data.model.ParameterDefinition
import com.example.data.model.ToolConfig
import com.example.data.model.ValidationRule
import com.example.data.model.ValidationSession
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class ToolRepository(
    private val toolDao: ToolDao,
    private val sessionDao: ValidationSessionDao,
    private val moshi: Moshi
) {
    val allTools: Flow<List<ToolConfig>> = toolDao.getAllTools()
    val allSessions: Flow<List<ValidationSession>> = sessionDao.getAllSessions()

    suspend fun getToolById(id: Long): ToolConfig? = withContext(Dispatchers.IO) {
        toolDao.getToolById(id)
    }

    suspend fun insertTool(tool: ToolConfig): Long = withContext(Dispatchers.IO) {
        toolDao.insertTool(tool)
    }

    suspend fun updateTool(tool: ToolConfig) = withContext(Dispatchers.IO) {
        toolDao.updateTool(tool)
    }

    suspend fun deleteTool(tool: ToolConfig) = withContext(Dispatchers.IO) {
        toolDao.deleteTool(tool)
    }

    suspend fun saveSession(session: ValidationSession): Long = withContext(Dispatchers.IO) {
        sessionDao.insertSession(session)
    }

    suspend fun deleteSessionById(id: Long) = withContext(Dispatchers.IO) {
        sessionDao.deleteSessionById(id)
    }

    suspend fun clearAllSessions() = withContext(Dispatchers.IO) {
        sessionDao.clearAllSessions()
    }

    /**
     * Seeds default tools with strict validation guardrails if database is empty.
     */
    suspend fun ensureDefaultTools() = withContext(Dispatchers.IO) {
        if (toolDao.getToolCount() == 0) {
            val listAdapter = moshi.adapter<List<ParameterDefinition>>(
                Types.newParameterizedType(List::class.java, ParameterDefinition::class.java)
            )

            // 1. Weather Service Template
            val weatherParams = listOf(
                ParameterDefinition(
                    name = "location",
                    type = "STRING",
                    required = true,
                    description = "The target city name, e.g. London or San Francisco",
                    rules = listOf(
                        ValidationRule("NON_EMPTY", "", "Location must not be empty."),
                        ValidationRule("PATTERN", "^[a-zA-Z\\s,]+$", "Location must only contain letters, spaces, or commas.")
                    )
                ),
                ParameterDefinition(
                    name = "days",
                    type = "INTEGER",
                    required = true,
                    description = "Number of days for forecast, allowed range [1..7]",
                    rules = listOf(
                        ValidationRule("MIN", "1", "Forecast days cannot be less than 1 day."),
                        ValidationRule("MAX", "7", "Forecast days cannot exceed 7 days.")
                    )
                )
            )
            toolDao.insertTool(
                ToolConfig(
                    name = "get_weather_forecast",
                    description = "Retrieves weather conditions for a specified location and forecast duration (max 7 days).",
                    systemInstruction = "You are a professional weather assistant. Call the 'get_weather_forecast' tool whenever the user asks for weather conditions, temperatures, or forecasts.",
                    parametersJson = listAdapter.toJson(weatherParams),
                    isDefault = true
                )
            )

            // 2. Secure Payment Processor Template
            val paymentParams = listOf(
                ParameterDefinition(
                    name = "amount",
                    type = "NUMBER",
                    required = true,
                    description = "Transaction amount in USD (must be positive, max $10,000)",
                    rules = listOf(
                        ValidationRule("MIN", "0.01", "Payment amount must be greater than zero."),
                        ValidationRule("MAX", "10000.0", "Payment amount cannot exceed $10,000 per transaction.")
                    )
                ),
                ParameterDefinition(
                    name = "currency",
                    type = "STRING",
                    required = true,
                    description = "Three-letter currency code (allowed: USD, EUR, GBP)",
                    rules = listOf(
                        ValidationRule("ENUM", "USD,EUR,GBP", "Currency must be one of the supported codes: USD, EUR, GBP.")
                    )
                ),
                ParameterDefinition(
                    name = "recipient_email",
                    type = "STRING",
                    required = true,
                    description = "The recipient's email address",
                    rules = listOf(
                        ValidationRule("PATTERN", "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$", "Recipient email must be in a valid standard format.")
                    )
                )
            )
            toolDao.insertTool(
                ToolConfig(
                    name = "process_payment",
                    description = "Securely initiates a financial transaction to another user in USD, EUR, or GBP.",
                    systemInstruction = "You are a secure banking assistant. Execute payment requests using the 'process_payment' tool. Always double-check amount limits.",
                    parametersJson = listAdapter.toJson(paymentParams),
                    isDefault = true
                )
            )

            // 3. Smart Appointment Booker Template
            val appointmentParams = listOf(
                ParameterDefinition(
                    name = "date",
                    type = "STRING",
                    required = true,
                    description = "Target appointment date in YYYY-MM-DD format",
                    rules = listOf(
                        ValidationRule("PATTERN", "^\\d{4}-\\d{2}-\\d{2}$", "Date must strictly match YYYY-MM-DD format.")
                    )
                ),
                ParameterDefinition(
                    name = "time",
                    type = "STRING",
                    required = true,
                    description = "Appointment time, strictly during business hours (09:00 to 17:00)",
                    rules = listOf(
                        ValidationRule("PATTERN", "^(0[9]|1[0-7]):[0-5][0-9]$", "Appointment time must be within standard business hours (09:00 - 17:59).")
                    )
                ),
                ParameterDefinition(
                    name = "duration_minutes",
                    type = "INTEGER",
                    required = true,
                    description = "Meeting duration in minutes (options: 15, 30, 45, 60)",
                    rules = listOf(
                        ValidationRule("ENUM", "15,30,45,60", "Duration must be exactly 15, 30, 45, or 60 minutes.")
                    )
                )
            )
            toolDao.insertTool(
                ToolConfig(
                    name = "book_appointment",
                    description = "Schedules a business meeting with clients during standard business hours.",
                    systemInstruction = "You are a dynamic receptionist. Use the 'book_appointment' tool to schedule events. Ensure that meetings fit into our available hours and durations.",
                    parametersJson = listAdapter.toJson(appointmentParams),
                    isDefault = true
                )
            )
        }
    }
}
