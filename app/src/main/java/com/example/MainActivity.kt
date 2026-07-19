package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider
import com.example.data.local.AppDatabase
import com.example.data.repository.GeminiRepository
import com.example.data.repository.ToolRepository
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.PlaygroundScreen
import com.example.ui.screens.ToolConfigScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.GuardrailViewModel
import com.example.ui.viewmodel.GuardrailViewModelFactory
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

@OptIn(ExperimentalMaterial3Api::class)
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // 1. Initialize DB, Repos, and Factory
        val database = AppDatabase.getDatabase(applicationContext)
        val moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
        val toolRepository = ToolRepository(database.toolDao(), database.validationSessionDao(), moshi)
        val geminiRepository = GeminiRepository(moshi)

        val factory = GuardrailViewModelFactory(application, toolRepository, geminiRepository, moshi)
        val viewModel = ViewModelProvider(this, factory)[GuardrailViewModel::class.java]

        setContent {
            MyApplicationTheme(darkTheme = false) { // Enforce Light Professional Polish theme
                var currentTab by remember { mutableStateOf(0) }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    topBar = {
                        CenterAlignedTopAppBar(
                            title = {
                                Text(
                                    text = "🛡️ VALIDATION GUARDRAILS",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.2.sp,
                                    color = Color(0xFF0F172A)
                                )
                            },
                            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                                containerColor = Color.White
                            ),
                            modifier = Modifier.border(0.5.dp, Color(0xFFE2E8F0))
                        )
                    },
                    bottomBar = {
                        NavigationBar(
                            containerColor = Color.White,
                            tonalElevation = 8.dp,
                            modifier = Modifier
                                .border(1.dp, Color(0xFFE2E8F0))
                                .testTag("bottom_nav_bar")
                        ) {
                            NavigationBarItem(
                                selected = currentTab == 0,
                                onClick = { currentTab = 0 },
                                label = { Text("PLAYGROUND", fontWeight = FontWeight.Bold, fontSize = 10.sp) },
                                icon = {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = "Sandbox Playground",
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Color(0xFF004A77),
                                    selectedTextColor = Color(0xFF004A77),
                                    indicatorColor = Color(0xFFD3E3FD),
                                    unselectedIconColor = Color(0xFF64748B),
                                    unselectedTextColor = Color(0xFF64748B)
                                ),
                                modifier = Modifier.testTag("nav_item_playground")
                            )

                            NavigationBarItem(
                                selected = currentTab == 1,
                                onClick = { currentTab = 1 },
                                label = { Text("TOOL STUDIO", fontWeight = FontWeight.Bold, fontSize = 10.sp) },
                                icon = {
                                    Icon(
                                        imageVector = Icons.Default.Build,
                                        contentDescription = "Tool Configuration Designer",
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Color(0xFF004A77),
                                    selectedTextColor = Color(0xFF004A77),
                                    indicatorColor = Color(0xFFD3E3FD),
                                    unselectedIconColor = Color(0xFF64748B),
                                    unselectedTextColor = Color(0xFF64748B)
                                ),
                                modifier = Modifier.testTag("nav_item_tool_studio")
                            )

                            NavigationBarItem(
                                selected = currentTab == 2,
                                onClick = { currentTab = 2 },
                                label = { Text("AUDIT LOGS", fontWeight = FontWeight.Bold, fontSize = 10.sp) },
                                icon = {
                                    Icon(
                                        imageVector = Icons.Default.History,
                                        contentDescription = "Validation Sessions Audit",
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Color(0xFF004A77),
                                    selectedTextColor = Color(0xFF004A77),
                                    indicatorColor = Color(0xFFD3E3FD),
                                    unselectedIconColor = Color(0xFF64748B),
                                    unselectedTextColor = Color(0xFF64748B)
                                ),
                                modifier = Modifier.testTag("nav_item_logs")
                            )
                        }
                    }
                ) { innerPadding ->
                    when (currentTab) {
                        0 -> PlaygroundScreen(
                            viewModel = viewModel,
                            moshi = moshi,
                            modifier = Modifier.padding(innerPadding)
                        )
                        1 -> ToolConfigScreen(
                            viewModel = viewModel,
                            moshi = moshi,
                            modifier = Modifier.padding(innerPadding)
                        )
                        2 -> HistoryScreen(
                            viewModel = viewModel,
                            moshi = moshi,
                            modifier = Modifier.padding(innerPadding)
                        )
                    }
                }
            }
        }
    }
}
