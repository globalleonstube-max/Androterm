package com.example

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

enum class LineType {
    INPUT,
    STDOUT,
    STDERR,
    SYSTEM,
    SUCCESS
}

data class TerminalLine(
    val text: String,
    val type: LineType = LineType.STDOUT
)

data class GoFile(
    val name: String,
    val file: File,
    val isDirectory: Boolean
)

class TerminalViewModel(application: Application) : AndroidViewModel(application) {

    private val context = application.applicationContext

    // Directories
    private val baseWorkspaceDir: File = File(context.filesDir, "go_workspace").apply {
        if (!exists()) {
            mkdirs()
        }
    }

    // States
    private val _currentDirectory = MutableStateFlow(baseWorkspaceDir)
    val currentDirectory: StateFlow<File> = _currentDirectory.asStateFlow()

    private val _terminalLines = MutableStateFlow<List<TerminalLine>>(emptyList())
    val terminalLines: StateFlow<List<TerminalLine>> = _terminalLines.asStateFlow()

    private val _workspaceFiles = MutableStateFlow<List<GoFile>>(emptyList())
    val workspaceFiles: StateFlow<List<GoFile>> = _workspaceFiles.asStateFlow()

    private val _selectedFile = MutableStateFlow<GoFile?>(null)
    val selectedFile: StateFlow<GoFile?> = _selectedFile.asStateFlow()

    private val _editorContent = MutableStateFlow("")
    val editorContent: StateFlow<String> = _editorContent.asStateFlow()

    private val _isExecuting = MutableStateFlow(false)
    val isExecuting: StateFlow<Boolean> = _isExecuting.asStateFlow()

    private val _commandHistory = MutableStateFlow<List<String>>(emptyList())
    val commandHistory: StateFlow<List<String>> = _commandHistory.asStateFlow()

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val defaultMainGo = """package main

import "fmt"

func main() {
    fmt.Println("🚀 Hello, Go World from Android Terminal!")
    
    // Quick demonstration of calculation
    sum := 0
    for i := 1; i <= 10; i++ {
        sum += i
    }
    fmt.Printf("Sum of 1..10 is: %d\n", sum)
}
"""

    private val defaultGoMod = """module example.com/workspace

go 1.20
"""

    init {
        // Prepare initial template files in the workspace
        setupDefaultWorkspace()
        refreshWorkspaceFiles()
        
        // Add welcome text to console
        appendSystemMessage("--- 💻 GO INTERACTIVE TERMINAL & BUILDER ---")
        appendSystemMessage("Welcome! You can run local Linux commands via the Terminal.")
        appendSystemMessage("Your local workspace directory is: ${baseWorkspaceDir.absolutePath}")
        appendSystemMessage("Use the 'Go Workspace' tab to edit files.")
        appendSystemMessage("Use 'Build & Run' or execute 'go run' to compile your projects.")
        appendSuccessMessage("Terminal is ready. Type 'help' to see tips.")
    }

    private fun setupDefaultWorkspace() {
        val mainFile = File(baseWorkspaceDir, "main.go")
        if (!mainFile.exists()) {
            try {
                mainFile.writeText(defaultMainGo)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        val modFile = File(baseWorkspaceDir, "go.mod")
        if (!modFile.exists()) {
            try {
                modFile.writeText(defaultGoMod)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        // Set main.go as the initial selected file
        if (mainFile.exists()) {
            val goFile = GoFile("main.go", mainFile, false)
            _selectedFile.value = goFile
            _editorContent.value = defaultMainGo
        }
    }

    fun refreshWorkspaceFiles() {
        viewModelScope.launch(Dispatchers.IO) {
            val list = baseWorkspaceDir.listFiles()?.map {
                GoFile(it.name, it, it.isDirectory)
            }?.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() })) ?: emptyList()
            _workspaceFiles.value = list

            // If selected file is no longer in workspace, clear it
            val selected = _selectedFile.value
            if (selected != null && !selected.file.exists()) {
                _selectedFile.value = null
                _editorContent.value = ""
            }
        }
    }

    fun selectFile(goFile: GoFile) {
        if (goFile.isDirectory) return
        viewModelScope.launch(Dispatchers.IO) {
            _selectedFile.value = goFile
            try {
                _editorContent.value = goFile.file.readText()
            } catch (e: Exception) {
                _editorContent.value = ""
                appendErrorMessage("Failed to read file: ${e.message}")
            }
        }
    }

    fun createNewFile(fileName: String, content: String = "") {
        viewModelScope.launch(Dispatchers.IO) {
            val cleanName = fileName.trim()
            if (cleanName.isEmpty()) return@launch
            val newFile = File(baseWorkspaceDir, cleanName)
            try {
                if (newFile.exists()) {
                    appendErrorMessage("File already exists: $cleanName")
                    return@launch
                }
                newFile.writeText(content)
                appendSuccessMessage("Created file: $cleanName")
                refreshWorkspaceFiles()

                // Auto-select the newly created file if it's not a folder
                val goFile = GoFile(cleanName, newFile, false)
                _selectedFile.value = goFile
                _editorContent.value = content
            } catch (e: Exception) {
                appendErrorMessage("Error creating file: ${e.message}")
            }
        }
    }

    fun deleteFile(goFile: GoFile) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if (goFile.file.deleteRecursively()) {
                    appendSuccessMessage("Deleted: ${goFile.name}")
                    refreshWorkspaceFiles()
                } else {
                    appendErrorMessage("Failed to delete ${goFile.name}")
                }
            } catch (e: Exception) {
                appendErrorMessage("Error deleting file: ${e.message}")
            }
        }
    }

    fun saveCurrentFile(content: String) {
        val selected = _selectedFile.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                selected.file.writeText(content)
                _editorContent.value = content
                appendSuccessMessage("Saved successfully: ${selected.name}")
            } catch (e: Exception) {
                appendErrorMessage("failed to save: ${e.message}")
            }
        }
    }

    // Execute shell command
    fun executeCommand(commandLine: String) {
        val cmdText = commandLine.trim()
        if (cmdText.isEmpty()) return

        // Add to history
        val history = _commandHistory.value.toMutableList()
        if (history.isEmpty() || history.last() != cmdText) {
            history.add(cmdText)
            _commandHistory.value = history
        }

        // Print original prompt to console
        val relativePrompt = getPromptHeader()
        appendTerminalLine("$relativePrompt $cmdText", LineType.INPUT)

        _isExecuting.value = true

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val parts = cmdText.split("\\s+".toRegex())
                val baseCmd = parts[0]

                // Custom built-in handlers
                when (baseCmd) {
                    "help" -> {
                        showHelp()
                        _isExecuting.value = false
                        return@launch
                    }
                    "clear" -> {
                        _terminalLines.value = emptyList()
                        _isExecuting.value = false
                        return@launch
                    }
                    "cd" -> {
                        handleCdCommand(parts)
                        _isExecuting.value = false
                        return@launch
                    }
                    "go" -> {
                        // Intercept Go commands
                        handleGoCommand(parts, cmdText)
                        _isExecuting.value = false
                        return@launch
                    }
                }

                // Run actual bash command inside Android shell
                val process = ProcessBuilder()
                    .directory(_currentDirectory.value)
                    .command("sh", "-c", cmdText)
                    .redirectErrorStream(true)
                    .start()

                val reader = process.inputStream.bufferedReader()
                var line: String? = reader.readLine()
                while (line != null) {
                    appendTerminalLine(line, LineType.STDOUT)
                    line = reader.readLine()
                }

                val exitCode = process.waitFor()
                if (exitCode != 0) {
                    appendTerminalLine("Process finished with status $exitCode", LineType.STDERR)
                }
            } catch (e: Exception) {
                appendTerminalLine("Error executing command: ${e.message}", LineType.STDERR)
            } finally {
                _isExecuting.value = false
            }
        }
    }

    private fun handleCdCommand(parts: List<String>) {
        val targetPath = if (parts.size > 1) parts[1] else ""
        if (targetPath.isEmpty() || targetPath == "~") {
            _currentDirectory.value = baseWorkspaceDir
            appendSystemMessage("Returned to workspace base.")
        } else {
            val targetFile = File(_currentDirectory.value, targetPath).canonicalFile
            if (targetFile.exists() && targetFile.isDirectory) {
                // Ensure they don't escape deep out of app sandbox for general UI safety
                if (targetFile.absolutePath.contains(context.filesDir.absolutePath)) {
                    _currentDirectory.value = targetFile
                } else {
                    appendErrorMessage("Access Denied: Sandbox constraint prevents cd outside filesDir.")
                }
            } else {
                appendErrorMessage("cd: no such file or directory: $targetPath")
            }
        }
        refreshWorkspaceFiles()
    }

    private fun handleGoCommand(parts: List<String>, fullCommand: String) {
        if (parts.size > 1 && parts[1] == "run") {
            val fileName = if (parts.size > 2) parts[2] else "main.go"
            val fileToRun = File(_currentDirectory.value, fileName)
            if (fileToRun.exists()) {
                appendSystemMessage("Checking local environment for 'go' toolchain...")
                if (checkLocalGoExists()) {
                    runLocalGoProcess(fullCommand)
                } else {
                    appendSystemMessage("Local 'go' compiler not found on Android device.")
                    appendSystemMessage("Redirecting execution to Cloud Go Sandbox (Go Playground API)...")
                    runGoCloud(fileToRun.readText(), fileName)
                }
            } else {
                appendErrorMessage("go run: file '$fileName' not found in workspace.")
            }
        } else if (parts.size > 1 && (parts[1] == "build" || parts[1] == "version" || parts[1] == "test")) {
            // Check local vs remote
            if (checkLocalGoExists()) {
                runLocalGoProcess(fullCommand)
            } else {
                appendSystemMessage("Go CLI action '$fullCommand' requested, but local compiler is absent.")
                appendSystemMessage("Running cloud compilation equivalent for workspace files.")
                val mainGoFile = File(baseWorkspaceDir, "main.go")
                if (mainGoFile.exists()) {
                    runGoCloud(mainGoFile.readText(), mainGoFile.name)
                } else {
                    appendErrorMessage("No 'main.go' found to build.")
                }
            }
        } else {
            appendSystemMessage("Unknown or unsupported 'go' subcommand. Running in local sh process:")
            runLocalGoProcess(fullCommand)
        }
    }

    private fun checkLocalGoExists(): Boolean {
        return try {
            val process = Runtime.getRuntime().exec("which go")
            process.waitFor() == 0
        } catch (e: Exception) {
            false
        }
    }

    private fun runLocalGoProcess(cmd: String) {
        try {
            val process = ProcessBuilder()
                .directory(_currentDirectory.value)
                .command("sh", "-c", cmd)
                .redirectErrorStream(true)
                .start()

            val reader = process.inputStream.bufferedReader()
            var line: String? = reader.readLine()
            while (line != null) {
                appendTerminalLine(line, LineType.STDOUT)
                line = reader.readLine()
            }
            process.waitFor()
        } catch (e: Exception) {
            appendTerminalLine("Go run failed: ${e.message}", LineType.STDERR)
        }
    }

    // Launch Go code compilation on Playground cloud sandbox (for instant compilation)
    fun runGoCloud(goCode: String, fileName: String) {
        _isExecuting.value = true
        appendSystemMessage("☁️ [BUILD ENGINE] Sending Go container compilation task...")
        appendSystemMessage("Executing: $fileName in safe virtual environment...")

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val jsonPayload = JSONObject().apply {
                    put("version", 2)
                    put("body", goCode)
                }

                val body = jsonPayload.toString().toRequestBody("application/json".toMediaType())
                val request = Request.Builder()
                    .url("https://play.golang.org/compile")
                    .post(body)
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        appendTerminalLine("Cloud execution HTTP error code: ${response.code}", LineType.STDERR)
                        return@launch
                    }

                    val jsonStr = response.body?.string() ?: ""
                    if (jsonStr.isEmpty()) {
                        appendTerminalLine("Received empty response from Go compilator", LineType.STDERR)
                        return@launch
                    }

                    val resObj = JSONObject(jsonStr)
                    val errors = resObj.optString("Errors", "")
                    if (errors.isNotEmpty()) {
                        appendTerminalLine("--- ⛔ COMPILATION ERROR ---", LineType.STDERR)
                        appendTerminalLine(errors, LineType.STDERR)
                    } else {
                        appendSuccessMessage("--- ✨ COMPILATION SUCCESSFUL ---")
                        // Events contain output
                        val events = resObj.optJSONArray("Events")
                        if (events != null && events.length() > 0) {
                            for (i in 0 until events.length()) {
                                val item = events.getJSONObject(i)
                                val msg = item.optString("Message", "")
                                appendTerminalLine(msg.removeSuffix("\n"), LineType.STDOUT)
                            }
                        } else {
                            appendSystemMessage("Compiled successfully, but produced no standard output.")
                        }
                    }
                }
            } catch (e: IOException) {
                appendTerminalLine("Network connection failed. Check internet access: ${e.message}", LineType.STDERR)
            } catch (e: Exception) {
                appendTerminalLine("Playground execution failure: ${e.message}", LineType.STDERR)
            } finally {
                _isExecuting.value = false
            }
        }
    }

    private fun showHelp() {
        appendSystemMessage("=================== SHELL TERMINAL TIPS ===================")
        appendSystemMessage("sh: Run standard Android utilities like: ls, pwd, cat, echo, mkdir, date.")
        appendSystemMessage("cd <dir>: Change active terminal directories in the workspace.")
        appendSystemMessage("clear: Erase terminal scroll history.")
        appendSystemMessage("go run <file.go>: Compiles and runs a Go program. Automatic Cloud sandbox")
        appendSystemMessage("                  redirection is used if 'go' CLI tool is absent locally.")
        appendSystemMessage("===========================================================")
    }

    // Helper functions
    private fun getPromptHeader(): String {
        val relPath = _currentDirectory.value.absolutePath
            .replace(context.filesDir.absolutePath, "~")
        return "user@android:$relPath\$"
    }

    private fun appendTerminalLine(text: String, type: LineType) {
        val currentList = _terminalLines.value.toMutableList()
        currentList.add(TerminalLine(text, type))
        // Maintain last 400 lines to avoid memory strain
        if (currentList.size > 400) {
            currentList.removeAt(0)
        }
        _terminalLines.value = currentList
    }

    fun appendSystemMessage(msg: String) {
        appendTerminalLine(msg, LineType.SYSTEM)
    }

    fun appendErrorMessage(msg: String) {
        appendTerminalLine(msg, LineType.STDERR)
    }

    fun appendSuccessMessage(msg: String) {
        appendTerminalLine(msg, LineType.SUCCESS)
    }

    fun clearTerminal() {
        _terminalLines.value = emptyList()
    }
}
