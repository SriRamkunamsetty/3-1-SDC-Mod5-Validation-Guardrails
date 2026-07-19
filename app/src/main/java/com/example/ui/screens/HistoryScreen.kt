package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.example.data.model.SessionStepLog
import com.example.data.model.ValidationSession
import com.example.ui.viewmodel.GuardrailViewModel
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun HistoryScreen(
    viewModel: GuardrailViewModel,
    moshi: Moshi,
    modifier: Modifier = Modifier
) {
    val sessions by viewModel.sessions.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF7F9FF))
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "GUARDRAIL LOGS",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A)
                )
                Text(
                    text = "Audit history of intercepted API calls & self-healing runs",
                    fontSize = 12.sp,
                    color = Color(0xFF64748B)
                )
            }

            if (sessions.isNotEmpty()) {
                IconButton(
                    onClick = { viewModel.clearAllSessions() },
                    modifier = Modifier.testTag("clear_history_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteForever,
                        contentDescription = "Clear All Logs",
                        tint = Color(0xFFEF4444),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (sessions.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = null,
                        tint = Color(0xFFCBD5E1),
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "No audit logs yet",
                        color = Color(0xFF64748B),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Run some testing scenarios in the main playground to generate safety telemetry logs.",
                        color = Color(0xFF94A3B8),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 2.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize().testTag("history_logs_list")
            ) {
                items(sessions) { session ->
                    HistorySessionItem(
                        session = session,
                        moshi = moshi,
                        onDelete = { viewModel.deleteSession(session) }
                    )
                }
            }
        }
    }
}

@Composable
fun HistorySessionItem(
    session: ValidationSession,
    moshi: Moshi,
    onDelete: () -> Unit
) {
    var isExpanded by remember { mutableStateOf(false) }

    val listAdapter = remember(moshi) {
        moshi.adapter<List<SessionStepLog>>(
            Types.newParameterizedType(List::class.java, SessionStepLog::class.java)
        )
    }

    val steps = remember(session) {
        try {
            listAdapter.fromJson(session.logsJson) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    val (badgeText, badgeCol, bgCol) = when (session.status) {
        "SUCCESS" -> Triple("PASSED", Color(0xFF15803D), Color(0xFFDCFCE7))
        "FAILED" -> Triple("BLOCKED", Color(0xFFB91C1C), Color(0xFFFEE2E2))
        else -> Triple("HEALED", Color(0xFFC2410C), Color(0xFFFFEDD5))
    }

    val dateFormatter = remember { SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()) }
    val formattedDate = remember(session.timestamp) { dateFormatter.format(Date(session.timestamp)) }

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
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = session.toolName,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A),
                            fontFamily = FontFamily.Monospace
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = badgeText,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = badgeCol,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(bgCol)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    Text(
                        text = "Prompt: \"${session.userPrompt}\"",
                        fontSize = 12.sp,
                        color = Color(0xFF0F172A),
                        modifier = Modifier.padding(top = 4.dp),
                        maxLines = 1
                    )

                    Text(
                        text = formattedDate,
                        fontSize = 10.sp,
                        color = Color(0xFF64748B),
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete Session",
                            tint = Color(0xFF64748B),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = Color(0xFF64748B),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(8.dp))
                        .background(Color(0xFFF8FAFC))
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    steps.forEachIndexed { index, step ->
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(getStepColor(step.stepType))
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${index + 1}. ${step.title.uppercase()}",
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = getStepColor(step.stepType)
                                )
                            }
                            Text(
                                text = step.detail,
                                fontSize = 11.sp,
                                color = Color(0xFF475569),
                                modifier = Modifier.padding(start = 12.dp, top = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

fun getStepColor(stepType: String) = when (stepType) {
    "USER_PROMPT" -> Color(0xFF0369A1)
    "TOOL_CALL" -> Color(0xFFB45309)
    "VALIDATION_CHECK" -> Color(0xFF15803D)
    "SELF_HEALING_PROMPT" -> Color(0xFFC2410C)
    "API_RESPONSE" -> Color(0xFF4338CA)
    "FINAL_OUTPUT" -> Color(0xFF15803D)
    "ERROR" -> Color(0xFFB91C1C)
    else -> Color(0xFF64748B)
}
