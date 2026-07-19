package com.example.data.repository

import android.util.Log
import com.example.BuildConfig
import com.example.data.model.ParameterDefinition
import com.example.data.model.SessionStepLog
import com.example.data.model.ToolConfig
import com.example.data.model.ValidationSession
import com.example.data.remote.Candidate
import com.example.data.remote.Content
import com.example.data.remote.FunctionCall
import com.example.data.remote.FunctionDeclaration
import com.example.data.remote.FunctionResponse
import com.example.data.remote.GenerateContentRequest
import com.example.data.remote.GenerateContentResponse
import com.example.data.remote.GenerationConfig
import com.example.data.remote.Part
import com.example.data.remote.RetrofitClient
import com.example.data.remote.SchemaObject
import com.example.data.remote.SchemaProperty
import com.example.data.remote.ToolDeclaration
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class GeminiRepository(private val moshi: Moshi) {

    private val tag = "GeminiRepository"

    /**
     * Executes an interactive function-calling session with Gemini.
     * Enforces inputs and outputs guardrails with automatic self-healing.
     */
    suspend fun runGuardrailSession(
        userPrompt: String,
        toolConfig: ToolConfig,
        maxHealingRounds: Int = 3,
        onStep: (SessionStepLog) -> Unit
    ): ValidationSession = withContext(Dispatchers.IO) {
        val listAdapter = moshi.adapter<List<ParameterDefinition>>(
            Types.newParameterizedType(List::class.java, ParameterDefinition::class.java)
        )
        val logListAdapter = moshi.adapter<List<SessionStepLog>>(
            Types.newParameterizedType(List::class.java, SessionStepLog::class.java)
        )

        val parameterDefinitions = try {
            listAdapter.fromJson(toolConfig.parametersJson) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }

        val stepLogs = mutableListOf<SessionStepLog>()
        fun logAndEmit(type: String, title: String, detail: String, isError: Boolean = false, payload: String? = null) {
            val step = SessionStepLog(
                stepType = type,
                title = title,
                detail = detail,
                isError = isError,
                payloadJson = payload
            )
            stepLogs.add(step)
            onStep(step)
        }

        // Validate API Key Availability
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isBlank() || apiKey == "MY_GEMINI_API_KEY") {
            logAndEmit(
                type = "ERROR",
                title = "Configuration Error",
                detail = "Gemini API key is missing. Please set your key in the AI Studio Secrets panel or check your .env file.",
                isError = true
            )
            return@withContext ValidationSession(
                toolName = toolConfig.name,
                userPrompt = userPrompt,
                status = "FAILED",
                logsJson = logListAdapter.toJson(stepLogs)
            )
        }

        logAndEmit(
            type = "USER_PROMPT",
            title = "Session Started",
            detail = "User Prompt: \"$userPrompt\"\nTarget Tool: ${toolConfig.name}"
        )

        // Build the tool declaration for Gemini API
        val toolDecl = buildToolDeclaration(toolConfig, parameterDefinitions)
        val systemInstructionContent = if (toolConfig.systemInstruction.isNotBlank()) {
            Content(parts = listOf(Part(text = toolConfig.systemInstruction)))
        } else null

        // We maintain the conversational history across healing loops
        val conversationHistory = mutableListOf<Content>()
        conversationHistory.add(Content(role = "user", parts = listOf(Part(text = userPrompt))))

        var healingRound = 0
        var sessionStatus = "PENDING"
        var finalAnswer: String? = null

        while (healingRound <= maxHealingRounds && sessionStatus == "PENDING") {
            healingRound++
            
            val request = GenerateContentRequest(
                contents = conversationHistory.toList(),
                tools = listOf(toolDecl),
                systemInstruction = systemInstructionContent,
                generationConfig = GenerationConfig(temperature = 0.4f)
            )

            val requestJson = try {
                moshi.adapter(GenerateContentRequest::class.java).indent("  ").toJson(request)
            } catch (e: Exception) {
                "{}"
            }

            logAndEmit(
                type = "API_RESPONSE",
                title = "Gemini Request (Round $healingRound)",
                detail = "Sending payload with history size: ${conversationHistory.size} turns...",
                payload = requestJson
            )

            val response = try {
                RetrofitClient.service.generateContent(apiKey, request)
            } catch (e: Exception) {
                Log.e(tag, "API call exception", e)
                logAndEmit(
                    type = "ERROR",
                    title = "Network / API Error",
                    detail = "Failed to communicate with Gemini: ${e.localizedMessage ?: "Unknown connection error"}",
                    isError = true
                )
                sessionStatus = "FAILED"
                break
            }

            val responseJson = try {
                moshi.adapter(GenerateContentResponse::class.java).indent("  ").toJson(response)
            } catch (e: Exception) {
                "{}"
            }

            val candidate = response.candidates?.firstOrNull()
            val responseContent = candidate?.content
            val firstPart = responseContent?.parts?.firstOrNull()

            if (firstPart == null) {
                logAndEmit(
                    type = "ERROR",
                    title = "Empty Model Response",
                    detail = "Model did not return any candidates or text contents.",
                    isError = true,
                    payload = responseJson
                )
                sessionStatus = "FAILED"
                break
            }

            // Append response to conversation history to maintain context
            conversationHistory.add(responseContent)

            // Evaluate what Gemini returned
            if (firstPart.functionCall != null) {
                val call = firstPart.functionCall
                val args = call.args

                val argsJson = try {
                    moshi.adapter(Map::class.java).indent("  ").toJson(args ?: emptyMap<String, Any>())
                } catch (e: Exception) {
                    "{}"
                }

                logAndEmit(
                    type = "TOOL_CALL",
                    title = "Intercepted Tool Call",
                    detail = "Model requested tool execution: ${call.name}",
                    payload = argsJson
                )

                // Enforce Input Guardrails
                val validationErrors = GuardrailEngine.validate(parameterDefinitions, args)

                if (validationErrors.isEmpty()) {
                    // SUCCESS - Proceed to run the tool and feed results back to model
                    logAndEmit(
                        type = "VALIDATION_CHECK",
                        title = "Validation Guardrails Passed",
                        detail = "All arguments conform strictly to parameter schemas and numeric/format constraints!"
                    )

                    // Mock the physical execution of the tool with runtime exception safety
                    val toolResult = try {
                        executeMockTool(call.name, args ?: emptyMap())
                    } catch (e: Exception) {
                        Log.e(tag, "Mock tool runtime execution error", e)
                        mapOf(
                            "status" to "error",
                            "error_type" to "RUNTIME_EXCEPTION",
                            "message" to "A runtime error occurred during tool execution: ${e.message}"
                        )
                    }

                    val resultJson = try {
                        moshi.adapter(Map::class.java).indent("  ").toJson(toolResult)
                    } catch (e: Exception) {
                        "{}"
                    }

                    // Perform Output validation checks
                    val outputValidationErrors = GuardrailEngine.validateOutputs(call.name, toolResult)

                    if (outputValidationErrors.isEmpty()) {
                        logAndEmit(
                            type = "VALIDATION_CHECK",
                            title = "Tool Executed Successfully",
                            detail = "Successfully processed results from custom action: ${call.name}",
                            payload = resultJson
                        )

                        // Send the tool response turn to Gemini
                        val followUpParts = listOf(
                            Part(
                                functionResponse = FunctionResponse(
                                    name = call.name,
                                    response = toolResult
                                )
                            )
                        )
                        conversationHistory.add(Content(role = "user", parts = followUpParts))

                        // Final API Call to let model summarize findings
                        val finalReq = GenerateContentRequest(
                            contents = conversationHistory.toList(),
                            tools = listOf(toolDecl),
                            systemInstruction = systemInstructionContent,
                            generationConfig = GenerationConfig(temperature = 0.2f)
                        )

                        try {
                            val finalResp = RetrofitClient.service.generateContent(apiKey, finalReq)
                            val finalCand = finalResp.candidates?.firstOrNull()
                            finalAnswer = finalCand?.content?.parts?.firstOrNull()?.text ?: "Completed."
                            logAndEmit(
                                type = "FINAL_OUTPUT",
                                title = "Final User Response",
                                detail = finalAnswer ?: "Operation completed successfully."
                            )
                            sessionStatus = "SUCCESS"
                        } catch (e: Exception) {
                            logAndEmit(
                                type = "ERROR",
                                title = "Tool Summary Failed",
                                detail = "Failed to retrieve final text summary from model: ${e.message}",
                                isError = true
                            )
                            sessionStatus = "FAILED"
                        }
                    } else {
                        // FAIL - Launch self-healing routine for output validation issues if rounds allow
                        val errorPrompt = GuardrailEngine.buildOutputHealingPrompt(outputValidationErrors)
                        
                        if (healingRound <= maxHealingRounds) {
                            logAndEmit(
                                type = "SELF_HEALING_PROMPT",
                                title = "Output Guardrails Blocked Response",
                                detail = "Tool output failed validation constraints! Spawning automatic self-correcting feedback (Round $healingRound/$maxHealingRounds):\n" +
                                        outputValidationErrors.joinToString("\n") { "• ${it.fieldName}: ${it.errorMessage}" },
                                isError = true,
                                payload = resultJson
                            )

                            // Insert output validation feedback turn into conversation history
                            conversationHistory.add(
                                Content(
                                    role = "user",
                                    parts = listOf(Part(text = errorPrompt))
                                )
                            )
                        } else {
                            logAndEmit(
                                type = "ERROR",
                                title = "Max Healing Rounds Exceeded",
                                detail = "Failed to self-correct output constraints after $maxHealingRounds attempts. Session halted.",
                                isError = true
                            )
                            sessionStatus = "FAILED"
                        }
                    }
                } else {
                    // FAIL - Launch self-healing routine if rounds allow
                    val errorPrompt = GuardrailEngine.buildSelfHealingPrompt(validationErrors)
                    
                    if (healingRound <= maxHealingRounds) {
                        logAndEmit(
                            type = "SELF_HEALING_PROMPT",
                            title = "Guardrails Intercepted Malformed Call",
                            detail = "Validation failed! Spawning automatic self-correcting feedback (Round $healingRound/$maxHealingRounds):\n" +
                                    validationErrors.joinToString("\n") { "• ${it.parameterName}: ${it.errorMessage}" },
                            isError = true
                        )

                        // Insert validation feedback turn into conversation history
                        conversationHistory.add(
                            Content(
                                role = "user",
                                parts = listOf(Part(text = errorPrompt))
                            )
                        )
                    } else {
                        logAndEmit(
                            type = "ERROR",
                            title = "Max Healing Rounds Exceeded",
                            detail = "Failed to self-correct after $maxHealingRounds attempts. Session halted.",
                            isError = true
                        )
                        sessionStatus = "FAILED"
                    }
                }
            } else if (firstPart.text != null) {
                // The model decided not to call the tool and returned plain text instead
                val textResponse = firstPart.text
                logAndEmit(
                    type = "FINAL_OUTPUT",
                    title = "Plain Text Output",
                    detail = "The model bypassed tool execution and responded directly:\n\n$textResponse"
                )
                sessionStatus = "SUCCESS"
            } else {
                logAndEmit(
                    type = "ERROR",
                    title = "Invalid Payload Structure",
                    detail = "Gemini returned a message with neither text nor functionCall.",
                    isError = true,
                    payload = responseJson
                )
                sessionStatus = "FAILED"
            }
        }

        if (sessionStatus == "PENDING") {
            sessionStatus = "FAILED"
            logAndEmit(
                type = "ERROR",
                title = "Execution Interrupted",
                detail = "The execution timed out or failed to complete standard guardrail checks.",
                isError = true
            )
        }

        return@withContext ValidationSession(
            toolName = toolConfig.name,
            userPrompt = userPrompt,
            status = sessionStatus,
            logsJson = logListAdapter.toJson(stepLogs)
        )
    }

    /**
     * Maps user-defined properties to Gemini Function calling schema
     */
    private fun buildToolDeclaration(tool: ToolConfig, paramsList: List<ParameterDefinition>): ToolDeclaration {
        val properties = mutableMapOf<String, SchemaProperty>()
        val requiredList = mutableListOf<String>()

        for (p in paramsList) {
            val typeStr = when (p.type.uppercase()) {
                "INTEGER" -> "INTEGER"
                "NUMBER" -> "NUMBER"
                "BOOLEAN" -> "BOOLEAN"
                else -> "STRING"
            }

            // Populate enum if defined
            val enumValues = p.rules.firstOrNull { it.ruleType.uppercase() == "ENUM" }
                ?.ruleValue?.split(",")?.map { it.trim() }

            properties[p.name] = SchemaProperty(
                type = typeStr,
                description = p.description,
                enum = enumValues
            )
            if (p.required) {
                requiredList.add(p.name)
            }
        }

        val schemaObject = SchemaObject(
            type = "OBJECT",
            properties = properties,
            required = if (requiredList.isNotEmpty()) requiredList else null
        )

        return ToolDeclaration(
            functionDeclarations = listOf(
                FunctionDeclaration(
                    name = tool.name,
                    description = tool.description,
                    parameters = schemaObject
                )
            )
        )
    }

    /**
     * Simulates the execution of the actual tool after guardrails have approved inputs.
     */
    private fun executeMockTool(toolName: String, args: Map<String, Any?>): Map<String, Any?> {
        val responseMap = mutableMapOf<String, Any?>()
        responseMap["status"] = "success"
        responseMap["executed_tool"] = toolName

        when (toolName) {
            "get_weather_forecast" -> {
                val location = args["location"]?.toString() ?: "Unknown"
                val days = args["days"]?.toString()?.toDoubleOrNull()?.toInt() ?: 1
                responseMap["location"] = location
                responseMap["days_requested"] = days
                responseMap["unit"] = "celsius"
                responseMap["forecast"] = List(days) { index ->
                    mapOf(
                        "day" to (index + 1),
                        "temp_low" to (12 + index * 2),
                        "temp_high" to (22 + index * 3),
                        "condition" to listOf("Sunny", "Partly Cloudy", "Showers", "Clear").random()
                    )
                }
            }
            "process_payment" -> {
                val amount = args["amount"]?.toString()?.toDoubleOrNull() ?: 0.0
                val currency = args["currency"]?.toString() ?: "USD"
                val recipient = args["recipient_email"]?.toString() ?: "Unknown"
                responseMap["transaction_id"] = "TXN_" + System.currentTimeMillis().toString().takeLast(6)
                responseMap["cleared_amount"] = amount
                responseMap["currency"] = currency
                responseMap["recipient"] = recipient
                responseMap["message"] = "Funds successfully cleared and transferred securely."
            }
            "book_appointment" -> {
                val date = args["date"]?.toString() ?: "2026-07-20"
                val time = args["time"]?.toString() ?: "10:00"
                val duration = args["duration_minutes"]?.toString()?.toDoubleOrNull()?.toInt() ?: 30
                responseMap["booking_reference"] = "REF_" + System.currentTimeMillis().toString().takeLast(5)
                responseMap["confirmed_date"] = date
                responseMap["confirmed_time"] = time
                responseMap["duration"] = duration
                responseMap["status"] = "CONFIRMED"
                responseMap["details"] = "Appointment successfully slotted. Calendar invites sent."
            }
            else -> {
                responseMap["details"] = "Generic execution successful for arguments: $args"
            }
        }
        return responseMap
    }
}
