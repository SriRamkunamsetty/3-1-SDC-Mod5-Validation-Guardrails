package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.model.ParameterDefinition
import com.example.data.model.SessionStepLog
import com.example.data.model.ToolConfig
import com.example.data.model.ValidationSession
import com.example.data.repository.GeminiRepository
import com.example.data.repository.ToolRepository
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GuardrailViewModel(
    application: Application,
    private val toolRepository: ToolRepository,
    private val geminiRepository: GeminiRepository,
    private val moshi: Moshi
) : AndroidViewModel(application) {

    val tools: StateFlow<List<ToolConfig>> = toolRepository.allTools
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val sessions: StateFlow<List<ValidationSession>> = toolRepository.allSessions
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _selectedTool = MutableStateFlow<ToolConfig?>(null)
    val selectedTool: StateFlow<ToolConfig?> = _selectedTool.asStateFlow()

    private val _userPrompt = MutableStateFlow("")
    val userPrompt: StateFlow<String> = _userPrompt.asStateFlow()

    private val _isExecuting = MutableStateFlow(false)
    val isExecuting: StateFlow<Boolean> = _isExecuting.asStateFlow()

    private val _executionLogs = MutableStateFlow<List<SessionStepLog>>(emptyList())
    val executionLogs: StateFlow<List<SessionStepLog>> = _executionLogs.asStateFlow()

    private val _sessionStatus = MutableStateFlow<String?>(null) // "SUCCESS", "FAILED", "HEALING", "RUNNING"
    val sessionStatus: StateFlow<String?> = _sessionStatus.asStateFlow()

    init {
        viewModelScope.launch {
            // Seed database with pre-built models if empty
            toolRepository.ensureDefaultTools()
            
            // Auto select the first tool once loaded
            tools.collect { list ->
                if (list.isNotEmpty() && _selectedTool.value == null) {
                    selectTool(list.first())
                }
            }
        }
    }

    fun selectTool(tool: ToolConfig) {
        _selectedTool.value = tool
        _executionLogs.value = emptyList()
        _sessionStatus.value = null
        
        // Auto-populate default helper prompts to guide the user
        _userPrompt.value = when (tool.name) {
            "get_weather_forecast" -> "Check the weather in Paris for 12 days."
            "process_payment" -> "Transfer -200 Japanese Yen to invalid_email_addr."
            "book_appointment" -> "Book a meeting for tomorrow at 11:30 PM for 90 minutes."
            else -> ""
        }
    }

    fun setPrompt(prompt: String) {
        _userPrompt.value = prompt
    }

    fun runSession() {
        val tool = _selectedTool.value ?: return
        val prompt = _userPrompt.value
        if (prompt.isBlank() || _isExecuting.value) return

        _isExecuting.value = true
        _executionLogs.value = emptyList()
        _sessionStatus.value = "RUNNING"

        viewModelScope.launch {
            try {
                val finalSession = geminiRepository.runGuardrailSession(
                    userPrompt = prompt,
                    toolConfig = tool,
                    maxHealingRounds = 3,
                    onStep = { step ->
                        // Dynamic log streaming to UI
                        val updated = _executionLogs.value.toMutableList()
                        updated.add(step)
                        _executionLogs.value = updated

                        if (step.stepType == "SELF_HEALING_PROMPT") {
                            _sessionStatus.value = "HEALING"
                        }
                    }
                )
                
                _sessionStatus.value = finalSession.status
                toolRepository.saveSession(finalSession)
            } catch (e: Exception) {
                val errorLog = SessionStepLog(
                    stepType = "ERROR",
                    title = "Runtime Exception",
                    detail = "An unexpected error occurred during execution: ${e.message}",
                    isError = true
                )
                _executionLogs.value = _executionLogs.value + errorLog
                _sessionStatus.value = "FAILED"
            } finally {
                _isExecuting.value = false
            }
        }
    }

    fun deleteSession(session: ValidationSession) {
        viewModelScope.launch {
            toolRepository.deleteSessionById(session.id)
        }
    }

    fun clearAllSessions() {
        viewModelScope.launch {
            toolRepository.clearAllSessions()
        }
    }

    fun deleteCustomTool(tool: ToolConfig) {
        viewModelScope.launch {
            if (!tool.isDefault) {
                toolRepository.deleteTool(tool)
                // If deleted selected, reset selection
                if (_selectedTool.value?.id == tool.id) {
                    _selectedTool.value = tools.value.firstOrNull { it.id != tool.id }
                }
            }
        }
    }

    fun addCustomTool(
        name: String,
        description: String,
        instruction: String,
        parameters: List<ParameterDefinition>
    ) {
        viewModelScope.launch {
            val listAdapter = moshi.adapter<List<ParameterDefinition>>(
                Types.newParameterizedType(List::class.java, ParameterDefinition::class.java)
            )
            val paramsJson = listAdapter.toJson(parameters)
            val newTool = ToolConfig(
                name = name.lowercase().replace(" ", "_"),
                description = description,
                systemInstruction = instruction,
                parametersJson = paramsJson,
                isDefault = false
            )
            val newId = toolRepository.insertTool(newTool)
            val savedTool = newTool.copy(id = newId)
            selectTool(savedTool)
        }
    }
}

class GuardrailViewModelFactory(
    private val application: Application,
    private val toolRepository: ToolRepository,
    private val geminiRepository: GeminiRepository,
    private val moshi: Moshi
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(GuardrailViewModel::class.java)) {
            return GuardrailViewModel(application, toolRepository, geminiRepository, moshi) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
