package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.ParameterDefinition
import com.example.data.model.ToolConfig
import com.example.data.model.ValidationRule
import com.example.ui.viewmodel.GuardrailViewModel
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types

@Composable
fun ToolConfigScreen(
    viewModel: GuardrailViewModel,
    moshi: Moshi,
    modifier: Modifier = Modifier
) {
    val tools by viewModel.tools.collectAsState()
    var showCreateDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF7F9FF))
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "TOOL STUDIO",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
                    Text(
                        text = "Define and inspect tool schema constraints & rules",
                        fontSize = 12.sp,
                        color = Color(0xFF64748B)
                    )
                }

                Button(
                    onClick = { showCreateDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF004A77)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("add_tool_button")
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("NEW TOOL", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (tools.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No tools configured.", color = Color(0xFF64748B))
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(tools) { tool ->
                        ToolInspectCard(tool = tool, moshi = moshi, onDelete = {
                            viewModel.deleteCustomTool(tool)
                        })
                    }
                }
            }
        }

        if (showCreateDialog) {
            CreateToolDialog(
                moshi = moshi,
                onDismiss = { showCreateDialog = false },
                onSave = { name, desc, instruct, params ->
                    viewModel.addCustomTool(name, desc, instruct, params)
                    showCreateDialog = false
                }
            )
        }
    }
}

@Composable
fun ToolInspectCard(
    tool: ToolConfig,
    moshi: Moshi,
    onDelete: () -> Unit
) {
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

    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = getToolIcon(tool.name),
                        contentDescription = null,
                        tint = if (tool.isDefault) Color(0xFF15803D) else Color(0xFF004A77),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = tool.name,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A),
                        fontFamily = FontFamily.Monospace
                    )
                }

                if (tool.isDefault) {
                    Text(
                        text = "SYSTEM",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF15803D),
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFFDCFCE7))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                } else {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete Tool",
                            tint = Color(0xFFEF4444)
                        )
                    }
                }
            }

            Text(
                text = tool.description,
                color = Color(0xFF64748B),
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 6.dp)
            )

            if (tool.systemInstruction.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .padding(top = 10.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFF8FAFC))
                        .padding(8.dp)
                ) {
                    Column {
                        Text(
                            text = "SYSTEM INSTRUCTIONS:",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF64748B)
                        )
                        Text(
                            text = tool.systemInstruction,
                            fontSize = 12.sp,
                            color = Color(0xFF0F172A),
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Divider(color = Color(0xFFE2E8F0))

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "PARAMETER SCHEMA & ENFORCED RULES",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF64748B),
                letterSpacing = 1.sp,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                params.forEach { param ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(8.dp))
                            .background(Color(0xFFF8FAFC))
                            .padding(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = param.name,
                                    fontSize = 13.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF004A77)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "[${param.type.uppercase()}]",
                                    fontSize = 11.sp,
                                    color = Color(0xFF64748B),
                                    fontFamily = FontFamily.Monospace
                                )
                            }

                            if (param.required) {
                                Text(
                                    text = "REQUIRED",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFB91C1C)
                                )
                            }
                        }

                        Text(
                            text = param.description,
                            color = Color(0xFF64748B),
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 2.dp)
                        )

                        if (param.rules.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            param.rules.forEach { rule ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(top = 2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Shield,
                                        contentDescription = null,
                                        tint = Color(0xFF15803D),
                                        modifier = Modifier.size(10.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Guardrail: ${rule.ruleType.uppercase()} matches \"${rule.ruleValue}\" | Error: \"${rule.errorMessage}\"",
                                        color = Color(0xFF15803D),
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateToolDialog(
    moshi: Moshi,
    onDismiss: () -> Unit,
    onSave: (name: String, desc: String, instruct: String, params: List<ParameterDefinition>) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var systemInstruction by remember { mutableStateOf("") }

    // Parameter Creation States
    val parameters = remember { mutableStateListOf<ParameterDefinition>() }

    // Temp Parameter State
    var paramName by remember { mutableStateOf("") }
    var paramType by remember { mutableStateOf("STRING") }
    var paramDesc by remember { mutableStateOf("") }
    var paramRequired by remember { mutableStateOf(true) }

    // Temp Rule State
    var ruleType by remember { mutableStateOf("NON_EMPTY") }
    var ruleValue by remember { mutableStateOf("") }
    var ruleErrorMsg by remember { mutableStateOf("") }
    val tempRules = remember { mutableStateListOf<ValidationRule>() }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
                .testTag("create_tool_dialog")
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "DEFINE CUSTOM TOOL",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A)
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Tool Name (lowercase, no spaces)", color = Color(0xFF64748B)) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color(0xFF0F172A),
                        unfocusedTextColor = Color(0xFF0F172A),
                        focusedBorderColor = Color(0xFF004A77),
                        unfocusedBorderColor = Color(0xFFCBD5E1),
                        focusedContainerColor = Color(0xFFF8FAFC),
                        unfocusedContainerColor = Color(0xFFF8FAFC)
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("new_tool_name_field")
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Tool Description", color = Color(0xFF64748B)) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color(0xFF0F172A),
                        unfocusedTextColor = Color(0xFF0F172A),
                        focusedBorderColor = Color(0xFF004A77),
                        unfocusedBorderColor = Color(0xFFCBD5E1),
                        focusedContainerColor = Color(0xFFF8FAFC),
                        unfocusedContainerColor = Color(0xFFF8FAFC)
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("new_tool_desc_field")
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = systemInstruction,
                    onValueChange = { systemInstruction = it },
                    label = { Text("AI Instructions", color = Color(0xFF64748B)) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color(0xFF0F172A),
                        unfocusedTextColor = Color(0xFF0F172A),
                        focusedBorderColor = Color(0xFF004A77),
                        unfocusedBorderColor = Color(0xFFCBD5E1),
                        focusedContainerColor = Color(0xFFF8FAFC),
                        unfocusedContainerColor = Color(0xFFF8FAFC)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                Divider(color = Color(0xFFE2E8F0))

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "PARAMETERS DESIGNER",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF004A77)
                )

                // Current parameters preview
                if (parameters.isNotEmpty()) {
                    Text(
                        text = "ADDED PARAMETERS:",
                        fontSize = 10.sp,
                        color = Color(0xFF64748B),
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    parameters.forEach { param ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFFF8FAFC))
                                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(6.dp))
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "${param.name} (${param.type})",
                                    color = Color(0xFF0F172A),
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = param.description,
                                    color = Color(0xFF64748B),
                                    fontSize = 11.sp
                                )
                            }
                            IconButton(onClick = { parameters.remove(param) }) {
                                Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFB91C1C))
                            }
                        }
                    }
                }

                // Add parameter builder box
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(8.dp))
                        .background(Color(0xFFF1F5F9))
                        .padding(12.dp)
                ) {
                    Column {
                        Text(
                            text = "ADD PARAMETER FORM",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF15803D)
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = paramName,
                            onValueChange = { paramName = it },
                            label = { Text("Param Name (e.g. email)", color = Color(0xFF64748B)) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color(0xFF0F172A),
                                unfocusedTextColor = Color(0xFF0F172A),
                                focusedBorderColor = Color(0xFF004A77),
                                unfocusedBorderColor = Color(0xFFCBD5E1),
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("param_name_field")
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = paramDesc,
                            onValueChange = { paramDesc = it },
                            label = { Text("Param Description", color = Color(0xFF64748B)) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color(0xFF0F172A),
                                unfocusedTextColor = Color(0xFF0F172A),
                                focusedBorderColor = Color(0xFF004A77),
                                unfocusedBorderColor = Color(0xFFCBD5E1),
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("param_desc_field")
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Selection Type
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Type:", color = Color(0xFF0F172A), fontSize = 13.sp)
                            Row {
                                listOf("STRING", "INTEGER", "NUMBER", "BOOLEAN").forEach { t ->
                                    val isSelected = paramType == t
                                    Box(
                                        modifier = Modifier
                                            .padding(horizontal = 2.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(if (isSelected) Color(0xFF004A77) else Color(0xFFE2E8F0))
                                            .clickable { paramType = t }
                                            .padding(horizontal = 6.dp, vertical = 4.dp)
                                    ) {
                                        Text(t, color = if (isSelected) Color.White else Color(0xFF64748B), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Is Required Parameter:", color = Color(0xFF0F172A), fontSize = 13.sp)
                            Switch(
                                checked = paramRequired,
                                onCheckedChange = { paramRequired = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color(0xFF004A77),
                                    checkedTrackColor = Color(0xFFD3E3FD)
                                )
                            )
                        }

                        Divider(color = Color(0xFFE2E8F0), modifier = Modifier.padding(vertical = 8.dp))

                        // Param Rules Builder
                        Text(
                            text = "PARAMETER GUARDRAIL RULES",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF004A77)
                        )

                        if (tempRules.isNotEmpty()) {
                            tempRules.forEach { r ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${r.ruleType}: \"${r.ruleValue}\"",
                                        color = Color(0xFF15803D),
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    IconButton(
                                        onClick = { tempRules.remove(r) },
                                        modifier = Modifier.size(16.dp)
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = null, tint = Color(0xFFB91C1C), modifier = Modifier.size(12.dp))
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // Inputs for a new rule
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            // Rule Type Selector
                            listOf("MIN", "MAX", "PATTERN", "ENUM").forEach { type ->
                                val selected = ruleType == type
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (selected) Color(0xFF004A77) else Color(0xFFE2E8F0))
                                        .clickable { ruleType = type }
                                        .padding(vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(type, color = if (selected) Color.White else Color(0xFF64748B), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        OutlinedTextField(
                            value = ruleValue,
                            onValueChange = { ruleValue = it },
                            label = { Text("Rule Value (e.g., 5 or ^[a-z]$)", color = Color(0xFF64748B)) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color(0xFF0F172A),
                                unfocusedTextColor = Color(0xFF0F172A),
                                focusedBorderColor = Color(0xFF004A77),
                                unfocusedBorderColor = Color(0xFFCBD5E1),
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("rule_value_field")
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        OutlinedTextField(
                            value = ruleErrorMsg,
                            onValueChange = { ruleErrorMsg = it },
                            label = { Text("Validation Error Message", color = Color(0xFF64748B)) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color(0xFF0F172A),
                                unfocusedTextColor = Color(0xFF0F172A),
                                focusedBorderColor = Color(0xFF004A77),
                                unfocusedBorderColor = Color(0xFFCBD5E1),
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("rule_error_field")
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Button(
                            onClick = {
                                if (ruleErrorMsg.isNotBlank()) {
                                    tempRules.add(ValidationRule(ruleType, ruleValue, ruleErrorMsg))
                                    ruleValue = ""
                                    ruleErrorMsg = ""
                                }
                            },
                            enabled = ruleErrorMsg.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF64748B),
                                disabledContainerColor = Color(0xFFE2E8F0)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("ADD RULE CONSTRAINT", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = {
                                if (paramName.isNotBlank() && paramDesc.isNotBlank()) {
                                    parameters.add(
                                        ParameterDefinition(
                                            name = paramName.lowercase().replace(" ", ""),
                                            type = paramType,
                                            required = paramRequired,
                                            description = paramDesc,
                                            rules = tempRules.toList()
                                        )
                                    )
                                    // Reset fields
                                    paramName = ""
                                    paramDesc = ""
                                    paramRequired = true
                                    tempRules.clear()
                                }
                            },
                            enabled = paramName.isNotBlank() && paramDesc.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF004A77),
                                disabledContainerColor = Color(0xFFE2E8F0)
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("add_param_to_tool_button")
                        ) {
                            Text("SAVE PARAMETER TO TOOL", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, Color(0xFFB91C1C)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFB91C1C)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("CANCEL")
                    }

                    Button(
                        onClick = {
                            if (name.isNotBlank() && description.isNotBlank()) {
                                onSave(name, description, systemInstruction, parameters.toList())
                            }
                        },
                        enabled = name.isNotBlank() && description.isNotBlank() && parameters.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF15803D),
                            disabledContainerColor = Color(0xFFE2E8F0)
                        ),
                        modifier = Modifier.weight(1f).testTag("save_custom_tool_button")
                    ) {
                        Text("COMPILE TOOL")
                    }
                }
            }
        }
    }
}
