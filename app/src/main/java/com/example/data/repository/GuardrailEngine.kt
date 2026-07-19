package com.example.data.repository

import com.example.data.model.ParameterDefinition
import java.util.regex.Pattern

object GuardrailEngine {

    data class ParameterValidationError(
        val parameterName: String,
        val errorMessage: String
    )

    data class OutputValidationError(
        val fieldName: String,
        val errorMessage: String
    )

    /**
     * Validates the tool arguments returned by the LLM against our rules.
     */
    fun validate(
        definitions: List<ParameterDefinition>,
        arguments: Map<String, Any?>?
    ): List<ParameterValidationError> {
        val errors = mutableListOf<ParameterValidationError>()
        val args = arguments ?: emptyMap()

        // 1. Check for unexpected parameters that are not defined in the schema
        val definedNames = definitions.map { it.name }.toSet()
        for (key in args.keys) {
            if (!definedNames.contains(key)) {
                errors.add(
                    ParameterValidationError(
                        key,
                        "Parameter '$key' is unexpected and not defined in the tool schema."
                    )
                )
            }
        }

        for (def in definitions) {
            val value = args[def.name]

            // 2. Check if required and missing
            if (def.required && (value == null || (value is String && value.isBlank()))) {
                errors.add(
                    ParameterValidationError(
                        def.name,
                        "Required parameter '${def.name}' is missing or empty."
                    )
                )
                continue
            }

            // If value is null and not required, skip checks
            if (value == null) {
                continue
            }

            val stringValue = value.toString().trim()
            val numericValue: Double? = stringValue.toDoubleOrNull()

            // 3. Validate Type Matches (Basic enforcement)
            when (def.type.uppercase()) {
                "INTEGER" -> {
                    if (numericValue == null) {
                        errors.add(
                            ParameterValidationError(
                                def.name,
                                "Parameter '${def.name}' must be a valid integer, but got '$stringValue'."
                            )
                        )
                        continue
                    }
                    // Validate it doesn't have fractional part (e.g. 1.5)
                    if (numericValue % 1.0 != 0.0) {
                        errors.add(
                            ParameterValidationError(
                                def.name,
                                "Parameter '${def.name}' must be an INTEGER, but got fractional value '$stringValue'."
                            )
                        )
                        continue
                    }
                }
                "NUMBER" -> {
                    if (numericValue == null) {
                        errors.add(
                            ParameterValidationError(
                                def.name,
                                "Parameter '${def.name}' must be a valid number, but got '$stringValue'."
                            )
                        )
                        continue
                    }
                }
                "BOOLEAN" -> {
                    if (stringValue.lowercase() != "true" && stringValue.lowercase() != "false") {
                        errors.add(
                            ParameterValidationError(
                                def.name,
                                "Parameter '${def.name}' must be a boolean (true/false), but got '$stringValue'."
                            )
                        )
                        continue
                    }
                }
            }

            // 4. Apply custom validation rules
            for (rule in def.rules) {
                when (rule.ruleType.uppercase()) {
                    "NON_EMPTY" -> {
                        if (stringValue.isEmpty()) {
                            errors.add(ParameterValidationError(def.name, rule.errorMessage))
                        }
                    }
                    "MIN" -> {
                        val limit = rule.ruleValue.toDoubleOrNull()
                        if (limit != null && (numericValue == null || numericValue < limit)) {
                            errors.add(ParameterValidationError(def.name, rule.errorMessage))
                        }
                    }
                    "MAX" -> {
                        val limit = rule.ruleValue.toDoubleOrNull()
                        if (limit != null && (numericValue == null || numericValue > limit)) {
                            errors.add(ParameterValidationError(def.name, rule.errorMessage))
                        }
                    }
                    "PATTERN" -> {
                        try {
                            val pattern = Pattern.compile(rule.ruleValue)
                            if (!pattern.matcher(stringValue).matches()) {
                                errors.add(ParameterValidationError(def.name, rule.errorMessage))
                            }
                        } catch (e: Exception) {
                            // Gracefully catch invalid pattern syntax in validation rules
                        }
                    }
                    "ENUM" -> {
                        val enumValues = rule.ruleValue.split(",").map { it.trim().uppercase() }
                        if (!enumValues.contains(stringValue.uppercase())) {
                            errors.add(ParameterValidationError(def.name, rule.errorMessage))
                        }
                    }
                }
            }
        }
        return errors
    }

    /**
     * Validates the tool execution outputs to ensure correctness and safety before summarizing.
     */
    fun validateOutputs(
        toolName: String,
        output: Map<String, Any?>?
    ): List<OutputValidationError> {
        val errors = mutableListOf<OutputValidationError>()
        val out = output ?: emptyMap()

        if (out.isEmpty()) {
            errors.add(OutputValidationError("output", "Tool execution returned an empty or null result."))
            return errors
        }

        if (!out.containsKey("status")) {
            errors.add(OutputValidationError("status", "Tool output is missing expected field 'status'."))
        }

        when (toolName) {
            "get_weather_forecast" -> {
                val forecast = out["forecast"]
                if (forecast == null || (forecast is List<*> && forecast.isEmpty())) {
                    errors.add(OutputValidationError("forecast", "Weather forecast output must contain at least one day of forecast data."))
                }
            }
            "process_payment" -> {
                val clearedAmount = out["cleared_amount"]?.toString()?.toDoubleOrNull()
                if (clearedAmount == null) {
                    errors.add(OutputValidationError("cleared_amount", "Payment output must contain a valid 'cleared_amount' numeric value."))
                } else if (clearedAmount < 0) {
                    errors.add(OutputValidationError("cleared_amount", "Payment output contains an invalid negative cleared amount: $clearedAmount."))
                }
                if (!out.containsKey("transaction_id") || out["transaction_id"]?.toString()?.isBlank() == true) {
                    errors.add(OutputValidationError("transaction_id", "Payment output is missing a valid transaction identifier."))
                }
            }
            "book_appointment" -> {
                if (!out.containsKey("booking_reference") || out["booking_reference"]?.toString()?.isBlank() == true) {
                    errors.add(OutputValidationError("booking_reference", "Appointment booking output is missing a reference ID."))
                }
                val date = out["confirmed_date"]?.toString()
                if (date == null || date.isBlank()) {
                    errors.add(OutputValidationError("confirmed_date", "Appointment booking output is missing a valid 'confirmed_date'."))
                }
            }
        }

        return errors
    }

    /**
     * Builds a detailed feedback message to send back to the LLM for self-correction of parameter issues.
     */
    fun buildSelfHealingPrompt(errors: List<ParameterValidationError>): String {
        val sb = StringBuilder()
        sb.append("CRITICAL: The previous tool call was intercepted and blocked due to the following validation errors:\n")
        for (error in errors) {
            sb.append("- Parameter '${error.parameterName}': ${error.errorMessage}\n")
        }
        sb.append("\nPlease correct these parameters to align exactly with the validation rules and invoke the tool again.")
        return sb.toString()
    }

    /**
     * Builds a detailed feedback message for self-correction of output issues.
     */
    fun buildOutputHealingPrompt(errors: List<OutputValidationError>): String {
        val sb = StringBuilder()
        sb.append("CRITICAL: The executed tool returned invalid output formats or violated safety parameters:\n")
        for (error in errors) {
            sb.append("- Output field '${error.fieldName}': ${error.errorMessage}\n")
        }
        sb.append("\nPlease correct your execution strategy, avoid requesting invalid actions, or safely explain the constraint error to the user.")
        return sb.toString()
    }
}
