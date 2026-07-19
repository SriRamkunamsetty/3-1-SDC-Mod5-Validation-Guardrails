package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ParameterDefinition
import com.example.data.model.SessionStepLog
import com.example.data.model.ToolConfig
import com.example.ui.viewmodel.GuardrailViewModel
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types

@Composable
fun PlaygroundScreen(
    viewModel: GuardrailViewModel,
    moshi: Moshi,
    modifier: Modifier = Modifier
) {
    val tools by viewModel.tools.collectAsState()
    val selectedTool by viewModel.selectedTool.collectAsState()
    val userPrompt by viewModel.userPrompt.collectAsState()
    val isExecuting by viewModel.isExecuting.collectAsState()
    val executionLogs by viewModel.executionLogs.collectAsState()
    val sessionStatus by viewModel.sessionStatus.collectAsState()

    val keyboardController = LocalSoftwareKeyboardController.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF7F9FF)) // Premium Polish light theme background
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        // Section 1: Tool Selector Header
        Text(
            text = "ACTIVE LLM TOOLS",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF64748B),
            letterSpacing = 1.5.sp,
            modifier = Modifier.padding(bottom = 6.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tools.forEach { tool ->
                val isSelected = selectedTool?.id == tool.id
                val borderCol = if (isSelected) Color(0xFF004A77) else Color(0xFFE2E8F0)
                val bgCol = if (isSelected) Color(0xFFD3E3FD) else Color.White
                val textCol = if (isSelected) Color(0xFF041E49) else Color(0xFF64748B)

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(bgCol)
                        .border(1.dp, borderCol, RoundedCornerShape(8.dp))
                        .clickable { viewModel.selectTool(tool) }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("tool_chip_${tool.name}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = getToolIcon(tool.name),
                        contentDescription = null,
                        tint = textCol,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = tool.name,
                        color = textCol,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        // Section 2: Rule Inspector Card
        selectedTool?.let { tool ->
            SchemaInspectorCard(tool = tool, moshi = moshi)
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Section 3: Prompt Inputs and Control Panel
        selectedTool?.let { tool ->
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "TEST SCRIPTS (PRESET TO TRIGGER GUARDRAILS)",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF64748B),
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )

                    // Presets
                    val presets = getPresetPromptsForTool(tool.name)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presets.forEach { preset ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFFF1F5F9))
                                    .clickable { viewModel.setPrompt(preset) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = preset,
                                    color = Color(0xFF0F172A),
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }

                    // Text Input
                    OutlinedTextField(
                        value = userPrompt,
                        onValueChange = { viewModel.setPrompt(it) },
                        placeholder = { Text("Describe a tool task...", color = Color(0xFF94A3B8)) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color(0xFF0F172A),
                            unfocusedTextColor = Color(0xFF0F172A),
                            focusedBorderColor = Color(0xFF004A77),
                            unfocusedBorderColor = Color(0xFFCBD5E1),
                            focusedContainerColor = Color(0xFFF8FAFC),
                            unfocusedContainerColor = Color(0xFFF8FAFC)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("prompt_input"),
                        singleLine = false,
                        maxLines = 3,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(onGo = {
                            keyboardController?.hide()
                            viewModel.runSession()
                        })
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Execution state status indicator
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isExecuting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = Color(0xFF004A77),
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (sessionStatus == "HEALING") "Self-Correcting..." else "Running Engine...",
                                    color = if (sessionStatus == "HEALING") Color(0xFFC2410C) else Color(0xFF004A77),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            } else {
                                sessionStatus?.let { status ->
                                    val (badgeText, badgeCol, icon) = when (status) {
                                        "SUCCESS" -> Triple("PASSED", Color(0xFF15803D), Icons.Default.CheckCircle)
                                        "FAILED" -> Triple("BLOCKED", Color(0xFFB91C1C), Icons.Default.Cancel)
                                        else -> Triple("IDLE", Color(0xFF64748B), Icons.Default.Info)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = badgeCol,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = badgeText,
                                            color = badgeCol,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                keyboardController?.hide()
                                viewModel.runSession()
                            },
                            enabled = !isExecuting && userPrompt.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF004A77),
                                disabledContainerColor = Color(0xFFE2E8F0)
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .testTag("run_session_button")
                                .height(40.dp)
                        ) {
                            Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("RUN", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Section 4: Live Timeline Log Console
        Text(
            text = "GUARDRAIL REALTIME SESSION TIMELINE",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF64748B),
            letterSpacing = 1.5.sp,
            modifier = Modifier.padding(bottom = 6.dp)
        )

        if (executionLogs.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White)
                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = Color(0xFFCBD5E1),
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Ready to Validate",
                        color = Color(0xFF0F172A),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Choose a tool, click a script preset or write a custom test query, and press RUN to see the guardrails inspect the live function-calling context.",
                        color = Color(0xFF64748B),
                        fontSize = 12.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White)
                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                    .padding(8.dp)
                    .testTag("timeline_logs_list"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(executionLogs) { index, log ->
                    TimelineLogItem(index = index, stepLog = log)
                }
                item {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
fun SchemaInspectorCard(tool: ToolConfig, moshi: Moshi) {
    val listAdapter = remember(moshi) {
        moshi.adapter<List<ParameterDefinition>>(
            Types.newParameterizedType(List::class.java, ParameterDefinition::class.java)
        )
    }
    val params = remember(tool) {
        try {
            listAdapter.fromJson(tool.parametersJson) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    var isExpanded by remember { mutableStateOf(false) }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isExpanded = !isExpanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = Color(0xFF004A77),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "SCHEMA VALIDATION INSPECTOR",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF004A77),
                        letterSpacing = 1.2.sp
                    )
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = Color(0xFF64748B),
                    modifier = Modifier.size(18.dp)
                )
            }

            Text(
                text = tool.description,
                color = Color(0xFF64748B),
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
            )

            AnimatedVisibility(
                visible = isExpanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(8.dp))
                        .background(Color(0xFFF8FAFC))
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    params.forEach { param ->
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = param.name,
                                    fontSize = 13.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF004A77)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "(${param.type})",
                                    fontSize = 11.sp,
                                    color = Color(0xFF64748B),
                                    fontFamily = FontFamily.Monospace
                                )
                                if (param.required) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "REQUIRED",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFB91C1C),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Color(0xFFFEE2E2))
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = param.description,
                                fontSize = 11.sp,
                                color = Color(0xFF64748B),
                                modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
                            )
                            // Validation constraints defined
                            param.rules.forEach { rule ->
                                Row(
                                    modifier = Modifier
                                        .padding(start = 12.dp, top = 2.dp)
                                        .fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.VerifiedUser,
                                        contentDescription = null,
                                        tint = Color(0xFF15803D),
                                        modifier = Modifier.size(10.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Rule [${rule.ruleType}]: value matches \"${rule.ruleValue}\"",
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = Color(0xFF15803D)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TimelineLogItem(index: Int, stepLog: SessionStepLog) {
    var payloadExpanded by remember { mutableStateOf(false) }

    val (icon, tint, bgCol) = when (stepLog.stepType) {
        "USER_PROMPT" -> Triple(Icons.Default.Terminal, Color(0xFF1D4ED8), Color(0xFFDBEAFE))
        "TOOL_CALL" -> Triple(Icons.Default.Settings, Color(0xFFB45309), Color(0xFFFEF3C7))
        "VALIDATION_CHECK" -> {
            if (stepLog.isError) {
                Triple(Icons.Default.Dangerous, Color(0xFFB91C1C), Color(0xFFFEE2E2))
            } else {
                Triple(Icons.Default.CheckCircle, Color(0xFF15803D), Color(0xFFDCFCE7))
            }
        }
        "SELF_HEALING_PROMPT" -> Triple(Icons.Default.AutoAwesome, Color(0xFFC2410C), Color(0xFFFFEDD5))
        "API_RESPONSE" -> Triple(Icons.Default.Cloud, Color(0xFF4338CA), Color(0xFFE0E7FF))
        "FINAL_OUTPUT" -> Triple(Icons.Default.EmojiObjects, Color(0xFF15803D), Color(0xFFDCFCE7))
        "ERROR" -> Triple(Icons.Default.Report, Color(0xFFB91C1C), Color(0xFFFEE2E2))
        else -> Triple(Icons.Default.Info, Color(0xFF64748B), Color(0xFFF1F5F9))
    }

    Row(modifier = Modifier.fillMaxWidth()) {
        // Vertical Timeline line and bullet
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(end = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bgCol),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(14.dp)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFFF8FAFC))
                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(8.dp))
                .padding(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${index + 1}. ${stepLog.title.uppercase()}",
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = tint
                )

                if (stepLog.payloadJson != null) {
                    Text(
                        text = if (payloadExpanded) "HIDE JSON" else "VIEW JSON",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = tint,
                        modifier = Modifier
                            .clickable { payloadExpanded = !payloadExpanded }
                            .border(1.dp, tint, RoundedCornerShape(4.dp))
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }
            }

            Text(
                text = stepLog.detail,
                fontSize = 12.sp,
                color = Color(0xFF0F172A),
                modifier = Modifier.padding(top = 4.dp)
            )

            AnimatedVisibility(
                visible = payloadExpanded && stepLog.payloadJson != null,
                enter = fadeIn() + expandVertically(animationSpec = tween(150)),
                exit = fadeOut() + shrinkVertically(animationSpec = tween(150))
            ) {
                stepLog.payloadJson?.let { payload ->
                    Box(
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF090D16))
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(6.dp))
                            .padding(8.dp)
                    ) {
                        Text(
                            text = payload,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = Color(0xFF34D399)
                        )
                    }
                }
            }
        }
    }
}

fun getToolIcon(name: String) = when (name) {
    "get_weather_forecast" -> Icons.Default.Cloud
    "process_payment" -> Icons.Default.Payment
    "book_appointment" -> Icons.Default.CalendarMonth
    else -> Icons.Default.Construction
}

fun getPresetPromptsForTool(name: String) = when (name) {
    "get_weather_forecast" -> listOf(
        "Paris weather for 12 days (Will fail Max days check)",
        "Weather in S@n Francisco for 3 days (Will fail Pattern check)",
        "What's the weather in Seattle for 5 days (Will Pass validation)"
    )
    "process_payment" -> listOf(
        "Send -50 Yen to user@mail.com (Will fail Min amount & Enum)",
        "Transfer $5000 to recipient (Will fail Email Regex pattern)",
        "Pay $100 GBP to boss@domain.com (Will Pass validation)"
    )
    "book_appointment" -> listOf(
        "Book a slot for tomorrow at 11:30 PM (Will fail Business hours)",
        "Schedule a meeting for 90 minutes (Will fail Duration Enum)",
        "Meeting on 2026-07-20 at 14:30 for 30m (Will Pass validation)"
    )
    else -> emptyList()
}
