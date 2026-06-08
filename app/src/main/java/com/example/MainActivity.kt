package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.theme.MyApplicationTheme
import java.io.File
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Scaffold(
                    modifier = Modifier.fillMaxSize()
                ) { innerPadding ->
                    val viewModel: TerminalViewModel = viewModel()
                    TerminalScreen(
                        viewModel = viewModel,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

// High Density Theme Styling Constants
private val HighDensityBg = Color(0xFF1C1B1F)
private val HighDensityCard = Color(0xFF2B2930)
private val HighDensityBorder = Color(0xFF49454F)
private val HighDensityAccent = Color(0xFFD0BCFF)
private val HighDensityPrimaryContainer = Color(0xFF381E72)
private val HighDensityText = Color(0xFFE6E1E5)
private val HighDensitySecondaryText = Color(0xFFCAC4D0)
private val HighDensityHintText = Color(0xFF938F99)

@Composable
fun TerminalScreen(
    viewModel: TerminalViewModel,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("Terminal", "Go Workspace", "Build & Sandbox")

    val terminalLines by viewModel.terminalLines.collectAsState()
    val isExecuting by viewModel.isExecuting.collectAsState()
    val workspaceFiles by viewModel.workspaceFiles.collectAsState()
    val selectedFile by viewModel.selectedFile.collectAsState()
    val editorContent by viewModel.editorContent.collectAsState()
    val currentDirectory by viewModel.currentDirectory.collectAsState()

    var showCreateDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(HighDensityBg)
    ) {
        // App header (High Density Layout styled as the design spec)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(HighDensityBg)
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                // High density terminal icon token container
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(HighDensityAccent)
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Terminal,
                        contentDescription = "Terminal Icon",
                        tint = HighDensityPrimaryContainer,
                        modifier = Modifier.size(22.dp)
                    )
                }
                
                Spacer(modifier = Modifier.width(12.dp))
                
                Column {
                    Text(
                        text = "GoBuilder v1.4",
                        fontWeight = FontWeight.SemiBold,
                        color = HighDensityText,
                        fontSize = 15.sp,
                        fontFamily = FontFamily.Monospace,
                        lineHeight = 16.sp
                    )
                    Text(
                        text = "Active: ~/go_workspace/${selectedFile?.name ?: "main.go"}",
                        color = HighDensityAccent.copy(alpha = 0.8f),
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        lineHeight = 12.sp
                    )
                }
                
                Spacer(modifier = Modifier.weight(1f))
                
                // Header action deck
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Settings-like action icon triggering code dialog
                    IconButton(
                        onClick = { showCreateDialog = true },
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(HighDensityBorder.copy(alpha = 0.5f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "New Module Settings",
                            tint = HighDensityText,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    // Direct Compile / Play Arrow button
                    IconButton(
                        onClick = {
                            if (selectedFile != null) {
                                viewModel.runGoCloud(editorContent, selectedFile!!.name)
                            } else {
                                viewModel.appendErrorMessage("Select or create a file in the Workspace first.")
                            }
                        },
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(HighDensityAccent),
                        colors = IconButtonDefaults.iconButtonColors(contentColor = HighDensityPrimaryContainer)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Launch active workflow",
                            tint = HighDensityPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // High density line tabs
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = HighDensityBg,
            contentColor = HighDensityAccent,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                    color = HighDensityAccent
                )
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    modifier = Modifier.testTag("tab_$index"),
                    text = {
                        Text(
                            text = title,
                            fontWeight = if (selectedTab == index) FontWeight.Medium else FontWeight.Normal,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.sp,
                            color = if (selectedTab == index) HighDensityAccent else HighDensitySecondaryText
                        )
                    }
                )
            }
        }

        Divider(color = HighDensityBorder)

        // Main Tabs Switch
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (selectedTab) {
                0 -> TerminalView(
                    viewModel = viewModel,
                    terminalLines = terminalLines,
                    isExecuting = isExecuting,
                    currentDirectory = currentDirectory
                )
                1 -> WorkspaceView(
                    viewModel = viewModel,
                    workspaceFiles = workspaceFiles,
                    selectedFile = selectedFile,
                    editorContent = editorContent,
                    onCreateFileClick = { showCreateDialog = true }
                )
                2 -> SandboxView(
                    viewModel = viewModel,
                    selectedFile = selectedFile,
                    onNavigateToTerminal = { selectedTab = 0 },
                    onNavigateToWorkspace = { selectedTab = 1 }
                )
            }
        }

        // Create File Dialog
        if (showCreateDialog) {
            var newFileName by remember { mutableStateOf("") }
            var templateIndex by remember { mutableStateOf(0) }
            val templates = listOf("Simple Main File", "Compute Prime Numbers", "Standard Math Mock")

            val templateContents = listOf(
                """package main

import "fmt"

func main() {
    fmt.Println("Hello, Workspace!")
}
""",
                """package main

import (
    "fmt"
    "math"
)

func isPrime(num int) bool {
    if num <= 1 {
        return false
    }
    for i := 2; i <= int(math.Sqrt(float64(num))); i++ {
        if num%i == 0 {
            return false
        }
    }
    return true
}

func main() {
    fmt.Println("--- Prime Numbers Generator ---")
    count := 0
    for i := 2; i < 50; i++ {
        if isPrime(i) {
            fmt.Printf("%d is prime\n", i)
            count++
        }
    }
    fmt.Printf("Total primes found: %d\n", count)
}
""",
                """package main

import "fmt"

func main() {
    fmt.Println("--- Go Standard Sandbox ---")
    // Simple custom computations
    a := 42
    b := 137
    sum := a + b
    product := a * b
    fmt.Printf("Sum of %d + %d = %d\n", a, b, sum)
    fmt.Printf("Product of %d * %d = %d\n", a, b, product)
}
"""
            )

            AlertDialog(
                onDismissRequest = { showCreateDialog = false },
                title = {
                    Text(
                        "Create New Go File",
                        fontFamily = FontFamily.Monospace,
                        color = HighDensityText
                    )
                },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = newFileName,
                            onValueChange = { newFileName = it },
                            label = { Text("File Name (e.g. main.go)", color = HighDensitySecondaryText) },
                            textStyle = TextStyle(fontFamily = FontFamily.Monospace, color = HighDensityText),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = HighDensityText,
                                unfocusedTextColor = HighDensityText,
                                focusedBorderColor = HighDensityAccent,
                                unfocusedBorderColor = HighDensityBorder,
                                focusedLabelColor = HighDensityAccent,
                                unfocusedLabelColor = HighDensitySecondaryText
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("filename_input")
                        )

                        Text(
                            "Choose Starter Template:",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = HighDensitySecondaryText
                        )

                        templates.forEachIndexed { idx, name ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (templateIndex == idx) HighDensityAccent.copy(alpha = 0.15f) else Color.Transparent)
                                    .border(
                                        width = 1.dp,
                                        color = if (templateIndex == idx) HighDensityAccent else HighDensityBorder.copy(alpha = 0.3f),
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable { templateIndex = idx }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = templateIndex == idx,
                                    onClick = { templateIndex = idx },
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = HighDensityAccent,
                                        unselectedColor = HighDensityBorder
                                    )
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = name,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    color = HighDensityText
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            var finalName = newFileName.trim()
                            if (finalName.isNotEmpty()) {
                                if (!finalName.endsWith(".go") && !finalName.contains(".")) {
                                    finalName += ".go"
                                }
                                viewModel.createNewFile(finalName, templateContents[templateIndex])
                            }
                            showCreateDialog = false
                        }
                    ) {
                        Text("Create", color = HighDensityAccent, fontFamily = FontFamily.Monospace)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showCreateDialog = false }) {
                        Text("Cancel", color = HighDensitySecondaryText, fontFamily = FontFamily.Monospace)
                    }
                },
                containerColor = HighDensityBg
            )
        }
    }
}

@Composable
fun TerminalView(
    viewModel: TerminalViewModel,
    terminalLines: List<TerminalLine>,
    isExecuting: Boolean,
    currentDirectory: File
) {
    var rawInputText by remember { mutableStateOf("") }
    val lazyListState = rememberLazyListState()
    val focusManager = LocalFocusManager.current

    val dynamicPrompt = "user@android:${currentDirectory.name}$ "

    val commandShortcuts = listOf(
        "ls",
        "help",
        "clear",
        "go run main.go",
        "go version",
        "pwd",
        "cd .."
    )

    // Dynamic telemetry details fluctuating if compiling or executing
    var simulatedCpuBars by remember { mutableStateOf(listOf(0.40f, 0.60f, 0.30f, 0.80f, 0.45f)) }
    var simulatedMem by remember { mutableStateOf(142) }

    LaunchedEffect(isExecuting) {
        if (isExecuting) {
            while (true) {
                kotlinx.coroutines.delay(120)
                simulatedCpuBars = List(5) { (30..88).random() / 100f }
                simulatedMem = (148..167).random()
            }
        } else {
            simulatedCpuBars = listOf(0.40f, 0.60f, 0.30f, 0.80f, 0.45f)
            simulatedMem = 142
        }
    }

    // Auto scroll to bottom
    LaunchedEffect(terminalLines.size) {
        if (terminalLines.isNotEmpty()) {
            lazyListState.animateScrollToItem(terminalLines.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
    ) {
        // Output Console with Black 40% translucency
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.Black.copy(alpha = 0.4f))
                .border(1.dp, HighDensityBorder, RoundedCornerShape(12.dp))
                .padding(12.dp)
        ) {
            if (terminalLines.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Shell log is empty. Execute commands from shortcut pill bar.",
                        color = HighDensityHintText,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    state = lazyListState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(terminalLines) { line ->
                        val textColor = when (line.type) {
                            LineType.INPUT -> HighDensityAccent
                            LineType.STDOUT -> HighDensityText
                            LineType.STDERR -> Color(0xFFF2B8B5) // soft error red
                            LineType.SYSTEM -> HighDensityAccent.copy(alpha = 0.8f)
                            LineType.SUCCESS -> Color(0xFFB1F0CD) // soft success green
                        }
                        
                        Text(
                            text = line.text,
                            color = textColor,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("terminal_output_line")
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // High Density telemetry deck (CPU Usage + Memory stats cards)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // CPU Usage Deck
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(HighDensityCard)
                    .border(1.dp, HighDensityBorder, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Column {
                    Text(
                        text = "CPU USAGE",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = HighDensityAccent
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.height(20.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        simulatedCpuBars.forEachIndexed { i, factor ->
                            val opacity = when (i) {
                                0 -> 0.20f
                                1 -> 0.40f
                                2 -> 0.20f
                                3 -> 0.80f
                                else -> 0.45f
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(factor)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(HighDensityAccent.copy(alpha = opacity))
                            )
                        }
                    }
                }
            }

            // Memory Deck
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(HighDensityCard)
                    .border(1.dp, HighDensityBorder, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Column {
                    Text(
                        text = "MEM (RSS)",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = HighDensityAccent
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = simulatedMem.toString(),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = HighDensityText
                        )
                        Text(
                            text = "MB",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = HighDensitySecondaryText,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                }
            }
        }

        // Pill Bar for Shortcuts
        Text(
            text = "Command Shortcuts",
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            color = HighDensitySecondaryText,
            modifier = Modifier.padding(bottom = 6.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp)
                .horizontalScrollOrEmpty(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            commandShortcuts.forEach { shortcut ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(HighDensityCard)
                        .border(1.dp, HighDensityAccent.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                        .clickable {
                            viewModel.executeCommand(shortcut)
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("shortcut_$shortcut")
                ) {
                    Text(
                        text = shortcut,
                        color = HighDensityAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        // Outer Command Input row (styled as High Density bottom deck input)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(HighDensityCard)
                .border(1.dp, HighDensityBorder, RoundedCornerShape(24.dp))
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowRight,
                contentDescription = "Prompt marker",
                tint = HighDensityAccent,
                modifier = Modifier.size(20.dp)
            )
            
            Spacer(modifier = Modifier.width(4.dp))

            BasicTextField(
                value = rawInputText,
                onValueChange = { rawInputText = it },
                textStyle = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    color = HighDensityText,
                    fontSize = 12.sp
                ),
                cursorBrush = SolidColor(HighDensityAccent),
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Go,
                    keyboardType = KeyboardType.Text
                ),
                keyboardActions = KeyboardActions(
                    onGo = {
                        val toExec = rawInputText.trim()
                        if (toExec.isNotEmpty()) {
                            viewModel.executeCommand(toExec)
                            rawInputText = ""
                        }
                        focusManager.clearFocus()
                    }
                ),
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp)
                    .testTag("terminal_input_field")
            )

            // Circular interactive command send button
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(if (rawInputText.trim().isNotEmpty() && !isExecuting) HighDensityAccent else HighDensityBg.copy(alpha = 0.5f))
                    .clickable(
                        enabled = rawInputText.trim().isNotEmpty() && !isExecuting,
                        onClick = {
                            val toExec = rawInputText.trim()
                            if (toExec.isNotEmpty()) {
                                viewModel.executeCommand(toExec)
                                rawInputText = ""
                            }
                            focusManager.clearFocus()
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Send,
                    contentDescription = "Send Command",
                    tint = if (rawInputText.trim().isNotEmpty() && !isExecuting) HighDensityPrimaryContainer else HighDensitySecondaryText,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
fun WorkspaceView(
    viewModel: TerminalViewModel,
    workspaceFiles: List<GoFile>,
    selectedFile: GoFile?,
    editorContent: String,
    onCreateFileClick: () -> Unit
) {
    var editorTextState by remember(editorContent) { mutableStateOf(editorContent) }

    Row(
        modifier = Modifier.fillMaxSize()
    ) {
        // Left column: Files Explorer (Compact, occupying 1/3 of the screen width)
        Column(
            modifier = Modifier
                .width(140.dp)
                .fillMaxHeight()
                .background(HighDensityBg)
                .padding(vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "EXPLORER",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = HighDensitySecondaryText
                )
                
                IconButton(
                    onClick = onCreateFileClick,
                    modifier = Modifier
                        .size(24.dp)
                        .testTag("create_file_fab")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Create File",
                        tint = HighDensityAccent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Divider(color = HighDensityBorder, modifier = Modifier.padding(vertical = 4.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                items(workspaceFiles) { goFile ->
                    val isCurrent = selectedFile?.name == goFile.name
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (isCurrent) HighDensityCard else Color.Transparent)
                            .clickable { viewModel.selectFile(goFile) }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (goFile.isDirectory) Icons.Default.Folder else Icons.Outlined.Code,
                            contentDescription = "File icon",
                            tint = if (isCurrent) HighDensityAccent else HighDensityHintText,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        
                        Text(
                            text = goFile.name,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            maxLines = 1,
                            color = if (isCurrent) HighDensityText else HighDensitySecondaryText,
                            modifier = Modifier.weight(1f)
                        )

                        // Inline Delete button for high speed
                        if (goFile.name != "main.go" && goFile.name != "go.mod") {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete File",
                                tint = Color(0xFFF2B8B5),
                                modifier = Modifier
                                    .size(14.dp)
                                    .clickable { viewModel.deleteFile(goFile) }
                            )
                        }
                    }
                }
            }
        }

        // Vertical divider between left side files explorer and right side editor code block
        Box(modifier = Modifier.fillMaxHeight().width(1.dp).background(HighDensityBorder))

        // Right column: Code Editor
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(HighDensityBg)
        ) {
            if (selectedFile == null) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CodeOff,
                            contentDescription = "No file selected",
                            tint = HighDensityHintText,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = "No file active",
                            fontFamily = FontFamily.Monospace,
                            color = HighDensityHintText,
                            fontSize = 13.sp
                        )
                        Button(
                            onClick = onCreateFileClick,
                            colors = ButtonDefaults.buttonColors(containerColor = HighDensityCard)
                        ) {
                            Text("Create File", color = HighDensityAccent, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                        }
                    }
                }
            } else {
                // Header of active file
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(HighDensityCard)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.EditNote,
                            contentDescription = "Editing file",
                            tint = HighDensityAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = selectedFile.name,
                            fontFamily = FontFamily.Monospace,
                            color = HighDensityText,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = { viewModel.saveCurrentFile(editorTextState) },
                            modifier = Modifier
                                .size(28.dp)
                                .testTag("save_code_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Save,
                                contentDescription = "Save File",
                                tint = HighDensityAccent,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                viewModel.saveCurrentFile(editorTextState)
                                viewModel.runGoCloud(editorTextState, selectedFile.name)
                            },
                            modifier = Modifier
                                .size(28.dp)
                                .testTag("run_cloud_code_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Compile Cloud",
                                tint = HighDensityAccent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Linewise Guttered Code Block Area
                val lines = editorTextState.split("\n")
                val lineCount = maxOf(1, lines.size)
                val gutterNums = (1..lineCount).joinToString("\n") { it.toString() }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.3f))
                        .padding(top = 4.dp)
                ) {
                    val scrollState = rememberScrollState()
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                    ) {
                        // Gutter line numbers
                        Text(
                            text = gutterNums,
                            style = TextStyle(
                                fontFamily = FontFamily.Monospace,
                                color = HighDensityHintText.copy(alpha = 0.6f),
                                fontSize = 11.sp,
                                textAlign = TextAlign.End,
                                lineHeight = 18.sp
                            ),
                            modifier = Modifier
                                .width(28.dp)
                                .padding(end = 6.dp, top = 2.dp)
                        )

                        Divider(
                            color = HighDensityBorder,
                            modifier = Modifier
                                .fillMaxHeight()
                                .width(1.dp)
                        )

                        // Editable input
                        BasicTextField(
                            value = editorTextState,
                            onValueChange = { editorTextState = it },
                            textStyle = TextStyle(
                                fontFamily = FontFamily.Monospace,
                                color = HighDensityText,
                                fontSize = 11.sp,
                                lineHeight = 18.sp
                            ),
                            cursorBrush = SolidColor(HighDensityAccent),
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = 8.dp, end = 8.dp, bottom = 48.dp)
                                .testTag("code_editor_text_field")
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SandboxView(
    viewModel: TerminalViewModel,
    selectedFile: GoFile?,
    onNavigateToTerminal: () -> Unit,
    onNavigateToWorkspace: () -> Unit
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Build Core Info Header
        Card(
            colors = CardDefaults.cardColors(containerColor = HighDensityCard),
            border = BorderStroke(1.dp, HighDensityBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudQueue,
                        contentDescription = "Cloud Icon",
                        tint = HighDensityAccent,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Go Cloud Engine",
                        fontWeight = FontWeight.Bold,
                        color = HighDensityText,
                        fontSize = 15.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Text(
                    text = "Most mobile processes don't support native Go compiler targets due to OS sandbox limitations. This tab utilizes real-time API integrations containing robust remote compile boxes to run execution tests under 15 seconds.",
                    color = HighDensitySecondaryText,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    lineHeight = 16.sp
                )

                Divider(color = HighDensityBorder)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Active file:",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        color = HighDensitySecondaryText
                    )
                    Text(
                        text = selectedFile?.name ?: "No file active",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        color = if (selectedFile != null) HighDensityAccent else Color(0xFFF2B8B5),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Action Deck Card
        Card(
            colors = CardDefaults.cardColors(containerColor = HighDensityCard),
            border = BorderStroke(1.dp, HighDensityBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "EXECUTION ACTIONS",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = HighDensitySecondaryText
                )

                Button(
                    onClick = {
                        if (selectedFile != null) {
                            viewModel.runGoCloud(viewModel.editorContent.value, selectedFile.name)
                            onNavigateToTerminal()
                        } else {
                            viewModel.appendErrorMessage("Build Error: Select or create a file in the workspace first.")
                            onNavigateToWorkspace()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HighDensityAccent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("run_cloud_sandbox_action")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayCircleFilled,
                            contentDescription = "Play Icon",
                            tint = HighDensityPrimaryContainer
                        )
                        Text(
                            text = "Launch Cloud Compilation",
                            color = HighDensityPrimaryContainer,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onNavigateToWorkspace,
                        border = BorderStroke(1.dp, HighDensityAccent),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                    ) {
                        Text("Open Workspace", color = HighDensityAccent, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                    }

                    OutlinedButton(
                        onClick = onNavigateToTerminal,
                        border = BorderStroke(1.dp, HighDensitySecondaryText),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                    ) {
                        Text("View Terminal", color = HighDensitySecondaryText, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                    }
                }
            }
        }

        // Quick Benchmarks Details
        Card(
            colors = CardDefaults.cardColors(containerColor = HighDensityCard),
            border = BorderStroke(1.dp, HighDensityBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Handyman,
                        contentDescription = "Diagnostics Icon",
                        tint = HighDensityAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "System Diagnostics",
                        fontWeight = FontWeight.Bold,
                        color = HighDensityText,
                        fontSize = 13.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Divider(color = HighDensityBorder)

                DiagnosticsItem(label = "Shell Engine", value = "Standard sh (ProcessBuilder)")
                DiagnosticsItem(label = "Sandbox Path", value = "~/go_workspace")
                DiagnosticsItem(label = "Build Target", value = "Go Web Assembly / x64 virtualizer")
                DiagnosticsItem(label = "Network Pipeline", value = "OkHttp & Playground Endpoints")
            }
        }
    }
}

@Composable
fun DiagnosticsItem(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            color = HighDensitySecondaryText
        )
        Text(
            text = value,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            color = HighDensityText
        )
    }
}

// Help modifier scroll horizontal if content overflows
@Composable
fun Modifier.horizontalScrollOrEmpty(): Modifier {
    val state = rememberScrollState()
    return this.horizontalScroll(state)
}
