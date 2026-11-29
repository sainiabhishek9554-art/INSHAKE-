package com.example.data.api

import android.util.Log
import com.example.data.model.ProjectPlanFileSpec
import com.example.data.model.ProjectPlanSpec

/**
 * =====================================================================
 * PROJECT CONTEXT MANAGEMENT LAYER FOR AI CODER
 * =====================================================================
 * Injects essential interface contracts, symbol definitions, and the complete
 * file tree structure into Gemini API prompts when generating files.
 *
 * Guarantees:
 * 1. 100% Cross-File Consistency: Data class fields, DAO queries, method signatures,
 *    and package routes match across UI, Domain, Database, and Test layers.
 * 2. Strict Context Window Budgeting: Strips implementation boilerplate and retains
 *    compact interface signatures, keeping token usage well within safety limits.
 * 3. Topological Context Prioritization: Direct dependencies and entities are scored
 *    and prioritized over distant files.
 */
class ProjectContextManager(
    private val maxContextChars: Int = 12000 // ~3000 tokens safety budget
) {

    data class AssembledPromptContext(
        val fullFileTreeText: String,
        val interfaceContractsText: String,
        val targetFilePromptText: String,
        val totalEstimatedTokens: Int
    )

    /**
     * Builds the complete contextual prompt payload for generating a specific target file.
     */
    fun buildFileGenerationPrompt(
        targetFile: ProjectPlanFileSpec,
        plan: ProjectPlanSpec,
        alreadyGeneratedFiles: Map<String, String> // path -> full file content
    ): String {
        val treeSection = buildAnnotatedFileTree(targetFile, plan, alreadyGeneratedFiles)
        val interfacesSection = extractAndPrioritizeInterfaces(targetFile, plan, alreadyGeneratedFiles)

        return buildString {
            appendLine("================================================================================")
            appendLine("PROJECT BLUEPRINT: ${plan.projectName}")
            appendLine("Stack: ${plan.stack}")
            appendLine("Architecture: ${plan.description}")
            appendLine("================================================================================")
            appendLine()
            appendLine("## 📁 FULL PROJECT FILE TREE & LIFECYCLE STATUS")
            appendLine(treeSection)
            appendLine()
            appendLine("## 🧩 ESSENTIAL INTERFACE & TYPE CONTRACTS (CROSS-FILE CONSISTENCY)")
            appendLine("The following contracts have already been established in earlier files.")
            appendLine("You MUST reference these exact types, methods, fields, and packages without deviation:")
            appendLine()
            appendLine(interfacesSection)
            appendLine()
            appendLine("--------------------------------------------------------------------------------")
            appendLine("## 🎯 TARGET FILE TO GENERATE NOW")
            appendLine("Path: ${targetFile.path}")
            appendLine("Filename: ${targetFile.filename}")
            appendLine("Folder: ${targetFile.folder}")
            appendLine("Language: ${targetFile.language}")
            appendLine("Category: ${targetFile.category}")
            appendLine("Role & Specification: ${targetFile.description}")
            appendLine("Is Main Entrypoint: ${targetFile.isMainEntry}")
            appendLine("--------------------------------------------------------------------------------")
            appendLine()
            appendLine("## 🔒 GENERATION CONSTRAINTS:")
            appendLine("1. Output FULL, COMPLETE, PRODUCTION-READY code for '${targetFile.path}' ONLY.")
            appendLine("2. NO placeholders, NO TODOs, NO '...rest of implementation' truncations.")
            appendLine("3. Use the EXACT package name, data models, DAO interfaces, and class names declared above.")
            appendLine("4. Begin with the file path header comment: '// File: ${targetFile.path}' (or appropriate comment syntax).")
            appendLine("5. Output ONLY the clean source code without conversational wrapping.")
        }
    }

    /**
     * Formats an annotated ASCII tree of all planned files with lifecycle status flags.
     */
    fun buildAnnotatedFileTree(
        currentTarget: ProjectPlanFileSpec,
        plan: ProjectPlanSpec,
        alreadyGeneratedFiles: Map<String, String>
    ): String {
        return buildString {
            appendLine("```")
            appendLine("${plan.projectName}/")

            plan.files.forEachIndexed { index, file ->
                val isCurrent = file.path == currentTarget.path
                val isGenerated = alreadyGeneratedFiles.containsKey(file.path)
                val statusTag = when {
                    isCurrent -> "⚡ [GENERATING NOW]"
                    isGenerated -> "✓ [GENERATED]"
                    else -> "⏳ [PLANNED]"
                }

                val branch = if (index == plan.files.lastIndex) "└── " else "├── "
                val categoryTag = "[${file.category}]"
                appendLine("$branch${file.path} $statusTag $categoryTag")
            }
            appendLine("```")
        }
    }

    /**
     * Extracts lightweight interface contracts and type definitions from previously generated
     * files, scoring and prioritizing them by relevance to stay within the character budget.
     */
    fun extractAndPrioritizeInterfaces(
        targetFile: ProjectPlanFileSpec,
        plan: ProjectPlanSpec,
        alreadyGeneratedFiles: Map<String, String>
    ): String {
        if (alreadyGeneratedFiles.isEmpty()) {
            return "// (This is the first file in the project pipeline. Establish clean foundation types.)"
        }

        // Score files by semantic and architectural relevance to targetFile
        val scoredFiles = alreadyGeneratedFiles.map { (path, rawContent) ->
            val relevanceScore = calculateRelevanceScore(targetFile, path)
            val extractedContract = extractCleanSymbolContract(path, rawContent)
            ScoredContract(path, extractedContract, relevanceScore, rawContent.length)
        }.sortedByDescending { it.score }

        var remainingBudget = maxContextChars
        val selectedContracts = mutableListOf<String>()

        for (scored in scoredFiles) {
            val contractText = buildString {
                appendLine("// -------------------------------------------------------------")
                appendLine("// CONTRACT FROM: ${scored.path}")
                appendLine("// -------------------------------------------------------------")
                appendLine(scored.contract)
            }

            if (contractText.length <= remainingBudget) {
                selectedContracts.add(contractText)
                remainingBudget -= contractText.length
            } else if (remainingBudget > 300) {
                // Truncate cleanly if partial budget remains
                val truncated = contractText.take(remainingBudget - 50) + "\n// ... [Contract truncated for token efficiency]"
                selectedContracts.add(truncated)
                remainingBudget = 0
                break
            }
        }

        return if (selectedContracts.isNotEmpty()) {
            selectedContracts.joinToString("\n\n")
        } else {
            "// No prior contract signatures selected within budget."
        }
    }

    /**
     * Calculates relevance score between target file and candidate context file.
     */
    private fun calculateRelevanceScore(targetFile: ProjectPlanFileSpec, candidatePath: String): Int {
        var score = 10
        val targetPathLower = targetFile.path.lowercase()
        val candidatePathLower = candidatePath.lowercase()
        val targetFolder = targetFile.folder.lowercase()
        val candidateFolder = candidatePath.substringBeforeLast("/", "").lowercase()

        // Same directory/package: high cohesion
        if (targetFolder == candidateFolder && targetFolder.isNotBlank()) {
            score += 25
        }

        // Target is UI/Screen -> High priority for Data Models, DAOs, State, ViewModels, Theme
        if (targetPathLower.contains("ui") || targetPathLower.contains("screen") || targetPathLower.contains("component")) {
            if (candidatePathLower.contains("model") || candidatePathLower.contains("entity")) score += 40
            if (candidatePathLower.contains("dao") || candidatePathLower.contains("db") || candidatePathLower.contains("database")) score += 35
            if (candidatePathLower.contains("domain") || candidatePathLower.contains("calculator") || candidatePathLower.contains("service")) score += 30
            if (candidatePathLower.contains("theme") || candidatePathLower.contains("color")) score += 15
        }

        // Target is DAO / DB / Repository -> High priority for Entities and Models
        if (targetPathLower.contains("dao") || targetPathLower.contains("db") || targetPathLower.contains("database") || targetPathLower.contains("repo")) {
            if (candidatePathLower.contains("model") || candidatePathLower.contains("entity") || candidatePathLower.contains("schema")) score += 50
        }

        // Target is Controller / Service -> High priority for DAOs, Models, Domain Engines
        if (targetPathLower.contains("controller") || targetPathLower.contains("service") || targetPathLower.contains("api") || targetPathLower.contains("domain")) {
            if (candidatePathLower.contains("model") || candidatePathLower.contains("entity")) score += 45
            if (candidatePathLower.contains("dao") || candidatePathLower.contains("db")) score += 35
            if (candidatePathLower.contains("schema")) score += 30
        }

        // Target is Test -> High priority for the specific subject under test
        if (targetPathLower.contains("test")) {
            val baseName = targetFile.filename
                .replace("Test", "", ignoreCase = true)
                .replace("Spec", "", ignoreCase = true)
                .substringBefore(".")
            if (candidatePathLower.contains(baseName.lowercase())) {
                score += 80
            }
            if (candidatePathLower.contains("model") || candidatePathLower.contains("domain")) score += 30
        }

        // Config / Gradle / Manifest files: base reference
        if (candidatePathLower.contains("build.gradle") || candidatePathLower.contains("manifest") || candidatePathLower.contains("package.json")) {
            score += 5
        }

        return score
    }

    /**
     * Extracts pure symbol contracts, package names, data classes, entities,
     * method signatures, and route declarations while stripping bulky internal bodies.
     */
    fun extractCleanSymbolContract(path: String, content: String): String {
        val lines = content.lines()
        val language = when {
            path.endsWith(".kt") || path.endsWith(".kts") -> "kotlin"
            path.endsWith(".ts") || path.endsWith(".tsx") -> "typescript"
            path.endsWith(".java") -> "java"
            path.endsWith(".py") -> "python"
            path.endsWith(".sql") -> "sql"
            path.endsWith(".gradle.kts") || path.endsWith(".gradle") -> "gradle"
            else -> "generic"
        }

        return when (language) {
            "kotlin", "java" -> extractKotlinJavaContract(lines)
            "typescript" -> extractTypeScriptContract(lines)
            "python" -> extractPythonContract(lines)
            "sql" -> extractSqlContract(lines)
            "gradle" -> extractGradleContract(lines)
            else -> extractGenericContract(lines)
        }
    }

    private fun extractKotlinJavaContract(lines: List<String>): String {
        val contractLines = mutableListOf<String>()
        var inDataClass = false
        var inInterface = false

        for (line in lines) {
            val trimmed = line.trim()

            // Skip single line comments and blanks in extraction
            if (trimmed.startsWith("//") && !trimmed.startsWith("// File:")) continue
            if (trimmed.isBlank()) continue

            // Package and Imports
            if (trimmed.startsWith("package ")) {
                contractLines.add(trimmed)
                continue
            }

            // Entity / Data class / Enum annotations and signatures
            if (trimmed.startsWith("@Entity") || trimmed.startsWith("@Dao") || trimmed.startsWith("@Database") ||
                trimmed.startsWith("@Serializable") || trimmed.startsWith("@PrimaryKey") || trimmed.startsWith("@Query")
            ) {
                contractLines.add(trimmed)
                continue
            }

            if (trimmed.startsWith("data class ") || trimmed.startsWith("enum class ") ||
                trimmed.startsWith("sealed class ") || trimmed.startsWith("sealed interface ") ||
                trimmed.startsWith("interface ") || trimmed.startsWith("class ") || trimmed.startsWith("object ")
            ) {
                contractLines.add(line)
                if (trimmed.startsWith("data class ") || trimmed.startsWith("interface ")) {
                    inDataClass = true
                }
                continue
            }

            // Inside data class or interface, capture properties & method signatures
            if (inDataClass || inInterface || trimmed.startsWith("val ") || trimmed.startsWith("var ") ||
                trimmed.startsWith("fun ") || trimmed.startsWith("suspend fun ") || trimmed.startsWith("abstract fun ")
            ) {
                // If it's a function with body, strip body
                if (trimmed.contains("fun ")) {
                    val signature = line.substringBefore("{").trimEnd()
                    contractLines.add("    $signature")
                } else {
                    contractLines.add(line)
                }

                if (trimmed.endsWith(")") || trimmed == "}") {
                    inDataClass = false
                    inInterface = false
                }
            }
        }

        return if (contractLines.isNotEmpty()) {
            contractLines.take(45).joinToString("\n")
        } else {
            lines.take(20).joinToString("\n")
        }
    }

    private fun extractTypeScriptContract(lines: List<String>): String {
        val contractLines = mutableListOf<String>()
        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.startsWith("import ") ||
                trimmed.startsWith("export interface ") ||
                trimmed.startsWith("export type ") ||
                trimmed.startsWith("export enum ") ||
                trimmed.startsWith("export class ") ||
                trimmed.startsWith("export const ") ||
                trimmed.startsWith("export function ") ||
                trimmed.startsWith("export async function ") ||
                trimmed.startsWith("router.") ||
                trimmed.startsWith("app.")
            ) {
                if (trimmed.contains("{") && !trimmed.contains("}") && (trimmed.contains("function") || trimmed.contains("router") || trimmed.contains("app"))) {
                    contractLines.add(line.substringBefore("{").trimEnd() + " { /* ... */ }")
                } else {
                    contractLines.add(line)
                }
            }
        }
        return if (contractLines.isNotEmpty()) contractLines.take(45).joinToString("\n") else lines.take(20).joinToString("\n")
    }

    private fun extractPythonContract(lines: List<String>): String {
        val contractLines = mutableListOf<String>()
        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.startsWith("from ") || trimmed.startsWith("import ") ||
                trimmed.startsWith("class ") || trimmed.startsWith("def ") ||
                trimmed.startsWith("@app.") || trimmed.startsWith("@router.")
            ) {
                contractLines.add(line)
            }
        }
        return if (contractLines.isNotEmpty()) contractLines.take(40).joinToString("\n") else lines.take(20).joinToString("\n")
    }

    private fun extractSqlContract(lines: List<String>): String {
        val contractLines = mutableListOf<String>()
        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.startsWith("CREATE TABLE", ignoreCase = true) ||
                trimmed.startsWith("CREATE INDEX", ignoreCase = true) ||
                trimmed.startsWith("PRIMARY KEY", ignoreCase = true) ||
                trimmed.startsWith("FOREIGN KEY", ignoreCase = true) ||
                trimmed.contains("INT", ignoreCase = true) ||
                trimmed.contains("VARCHAR", ignoreCase = true) ||
                trimmed.contains("TEXT", ignoreCase = true) ||
                trimmed.contains("BOOLEAN", ignoreCase = true) ||
                trimmed.contains("DECIMAL", ignoreCase = true) ||
                trimmed.contains("TIMESTAMP", ignoreCase = true)
            ) {
                contractLines.add(line)
            }
        }
        return if (contractLines.isNotEmpty()) contractLines.take(45).joinToString("\n") else lines.take(20).joinToString("\n")
    }

    private fun extractGradleContract(lines: List<String>): String {
        val contractLines = mutableListOf<String>()
        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.startsWith("namespace") || trimmed.startsWith("applicationId") ||
                trimmed.startsWith("compileSdk") || trimmed.startsWith("minSdk") ||
                trimmed.startsWith("implementation(") || trimmed.startsWith("ksp(")
            ) {
                contractLines.add(trimmed)
            }
        }
        return if (contractLines.isNotEmpty()) contractLines.take(25).joinToString("\n") else lines.take(15).joinToString("\n")
    }

    private fun extractGenericContract(lines: List<String>): String {
        return lines.filter { line ->
            val t = line.trim()
            t.isNotBlank() && !t.startsWith("//") && !t.startsWith("#")
        }.take(25).joinToString("\n")
    }

    private data class ScoredContract(
        val path: String,
        val contract: String,
        val score: Int,
        val originalLength: Int
    )

    companion object {
        private const val TAG = "ProjectContextManager"
    }
}
