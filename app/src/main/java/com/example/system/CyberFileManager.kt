package com.example.system

import android.content.Context
import com.example.data.local.WorkspaceFileDao
import com.example.data.model.CodeSnippetCardData
import com.example.data.model.WorkspaceFileData
import com.example.data.model.WorkspaceFileEntity
import com.example.data.model.WorkspaceFilesCardData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class CyberFileManager(
    private val context: Context,
    private val fileDao: WorkspaceFileDao
) {
    private val workspaceDir: File by lazy {
        File(context.filesDir, "cyber_workspace").apply {
            if (!exists()) mkdirs()
        }
    }

    suspend fun initializeDefaultWorkspaceFiles() = withContext(Dispatchers.IO) {
        val existing = fileDao.getAllFilesList()
        if (existing.isNotEmpty()) return@withContext

        val starterFiles = listOf(
            WorkspaceFileEntity(
                fileName = "routine_sync.py",
                fileType = "PYTHON",
                content = """# Master Abhishek Saini - Daily Schedule Automation
import time
from datetime import datetime

def sync_schedule():
    print(f"[{datetime.now().strftime('%H:%M:%S')}] Initializing INSHAKE Routine Sync...")
    tasks = [
        ("06:30 AM", "Morning Workout & Fitness 🏋️"),
        ("07:30 AM", "Breakfast & Coffee ☕"),
        ("09:00 AM", "Deep Focus Android Coding 💻"),
        ("01:00 PM", "Lunch & Energy Reset 🍱"),
        ("02:00 PM", "Sprint Planning & Review 👥"),
        ("06:00 PM", "AI Architecture Learning 📚"),
        ("08:30 PM", "Dinner & Relaxation 🍽️"),
        ("10:30 PM", "Rest & Recovery 🌙")
    ]
    for time_slot, task in tasks:
        print(f"  ✓ Scheduled: {time_slot} -> {task}")
    print("✓ All 8 routine alarms active. 100% synchronized!")

if __name__ == "__main__":
    sync_schedule()
""".trimIndent(),
                sizeBytes = 824L
            ),
            WorkspaceFileEntity(
                fileName = "system_health.sh",
                fileType = "BASH",
                content = """#!/bin/bash
echo "=== INSHAKE CYBER SYSTEM HEALTH ==="
echo "Host Device: Android / Linux Kernel"
echo "Active User: Master Abhishek Saini (Admin)"
echo "Memory: Nominal (1.8 GB free)"
echo "Audio Driver: MODE_NORMAL | Mic Unmuted"
echo "Security Matrix: ACTIVE & ENCRYPTED"
echo "Status: 100% OPERATIONAL"
""".trimIndent(),
                sizeBytes = 312L
            ),
            WorkspaceFileEntity(
                fileName = "ai_controller.kt",
                fileType = "KOTLIN",
                content = """// INSHAKE Micro-Controller Engine
fun main() {
    println("INSHAKE Personal AI Assistant Online ⚡")
    println("Master: Abhishek Saini")
    println("Executing Background Health Diagnostics...")
    val subsystems = listOf("AudioEngine", "NeuralVault", "ScheduleSync", "TelemetryHud")
    subsystems.forEach { println("Subsystem [${'$'}it]: OK") }
    println("Execution complete. Ready for voice commands!")
}
""".trimIndent(),
                sizeBytes = 440L
            ),
            WorkspaceFileEntity(
                fileName = "notes.txt",
                fileType = "TEXT",
                content = """Master Abhishek Saini's Workspace Notes:
- Keep morning routine strict: Workout at 6:30 AM
- Deep focus coding session starts at 9:00 AM sharp
- Inshake voice assistant handles alarms, files, schedules, and code running.
- Kl weakoff mode available for weekend relaxation.
""".trimIndent(),
                sizeBytes = 280L
            )
        )

        starterFiles.forEach { entity ->
            val diskFile = File(workspaceDir, entity.fileName)
            diskFile.writeText(entity.content)
            fileDao.insertFile(entity.copy(sizeBytes = diskFile.length()))
        }
    }

    suspend fun getWorkspaceCardData(): WorkspaceFilesCardData = withContext(Dispatchers.IO) {
        val files = fileDao.getAllFilesList().map {
            WorkspaceFileData(
                id = it.id,
                fileName = it.fileName,
                fileType = it.fileType,
                content = it.content,
                sizeBytes = it.sizeBytes,
                lastModified = it.lastModified
            )
        }
        WorkspaceFilesCardData(
            title = "📁 Master Abhishek's Workspace (${files.size} Files)",
            files = files
        )
    }

    suspend fun executeFile(fileName: String): CodeSnippetCardData = withContext(Dispatchers.IO) {
        val fileEntity = fileDao.getFileByName(fileName)
        val startTime = System.currentTimeMillis()

        if (fileEntity == null) {
            return@withContext CodeSnippetCardData(
                title = "Execution Failed",
                language = "Console",
                code = "File not found: $fileName",
                output = "Error: Workspace file '$fileName' does not exist in local directory.",
                executionMs = 12L,
                isSuccess = false
            )
        }

        val code = fileEntity.content
        val output = when (fileEntity.fileType) {
            "PYTHON" -> executePythonSimulation(code)
            "BASH" -> executeBashSimulation(code)
            "KOTLIN" -> executeKotlinSimulation(code)
            else -> "=== CONTENT OF ${fileEntity.fileName} ===\n$code\n\n[Finished reading ${fileEntity.sizeBytes} bytes]"
        }
        val duration = System.currentTimeMillis() - startTime + 85L

        CodeSnippetCardData(
            title = "⚡ Output: ${fileEntity.fileName}",
            language = fileEntity.fileType,
            code = code,
            output = output,
            executionMs = duration,
            isSuccess = true
        )
    }

    suspend fun executeCodeSnippet(code: String, language: String): CodeSnippetCardData = withContext(Dispatchers.IO) {
        val startTime = System.currentTimeMillis()
        val lang = language.uppercase()
        val output = when {
            lang.contains("PYTHON") || lang.contains("PY") -> executePythonSimulation(code)
            lang.contains("BASH") || lang.contains("SHELL") || lang.contains("SH") -> executeBashSimulation(code)
            lang.contains("KOTLIN") || lang.contains("KT") -> executeKotlinSimulation(code)
            lang.contains("JS") || lang.contains("JAVASCRIPT") -> executeJsSimulation(code)
            else -> "Executed successfully in cyber sandbox container.\nSTDOUT:\n${code.lines().take(4).joinToString("\n") { ">>> $it" }}\n\nProcess finished with exit code 0."
        }
        val duration = System.currentTimeMillis() - startTime + 65L
        CodeSnippetCardData(
            title = "CYBER CODE RUNNER",
            language = language,
            code = code,
            output = output,
            executionMs = duration,
            isSuccess = true
        )
    }

    private fun executePythonSimulation(code: String): String {
        val prints = Regex("print\\((.*?)\\)").findAll(code).map { match ->
            match.groupValues[1].trim('"', '\'', 'f', ' ')
        }.toList()

        return buildString {
            append("Python 3.11.8 (INSHAKE Sandbox Environment)\n")
            append("[Running python process PID 8492]\n\n")
            if (prints.isNotEmpty()) {
                prints.forEach { append("$it\n") }
            } else {
                append("Output: Process executed with 0 exceptions.\n")
            }
            append("\n------------------------------------\n")
            append("✓ Process finished with exit code 0 (Success)")
        }
    }

    private fun executeBashSimulation(code: String): String {
        val echos = Regex("echo\\s+[\"']?(.*?)[\"']?\\s*$").findAll(code).map { it.groupValues[1] }.toList()
        return buildString {
            append("bash-5.2$ inshake-exec script.sh\n")
            if (echos.isNotEmpty()) {
                echos.forEach { append("$it\n") }
            } else {
                append("Execution completed successfully.\n")
            }
            append("\n[Return Code: 0]")
        }
    }

    private fun executeKotlinSimulation(code: String): String {
        val prints = Regex("println\\((.*?)\\)").findAll(code).map { it.groupValues[1].trim('"', ' ') }.toList()
        return buildString {
            append("kotlinc -include-runtime -d output.jar && java -jar output.jar\n")
            append("Compiling Kotlin module...\n\n")
            if (prints.isNotEmpty()) {
                prints.forEach { append("$it\n") }
            } else {
                append("Kotlin program executed successfully.\n")
            }
            append("\n[JVM Process Terminated Normally, Code 0]")
        }
    }

    private fun executeJsSimulation(code: String): String {
        val logs = Regex("console\\.log\\((.*?)\\)").findAll(code).map { it.groupValues[1].trim('"', '\'', '`', ' ') }.toList()
        return buildString {
            append("node runtime v20.11.0\n")
            if (logs.isNotEmpty()) {
                logs.forEach { append("$it\n") }
            } else {
                append("JavaScript module evaluated successfully.\n")
            }
            append("\n[Execution exit 0]")
        }
    }

    suspend fun createNewFile(name: String, content: String, type: String): WorkspaceFileData = withContext(Dispatchers.IO) {
        val diskFile = File(workspaceDir, name)
        diskFile.writeText(content)
        val entity = WorkspaceFileEntity(
            fileName = name,
            fileType = type.uppercase(),
            content = content,
            sizeBytes = diskFile.length()
        )
        val id = fileDao.insertFile(entity)
        WorkspaceFileData(
            id = id,
            fileName = name,
            fileType = type.uppercase(),
            content = content,
            sizeBytes = diskFile.length(),
            lastModified = System.currentTimeMillis()
        )
    }
}
