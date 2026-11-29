package com.example.data.util

import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.util.Stack

/**
 * Basic Syntax Checker & Auto-Remediation Engine for Code Blocks.
 * Validates structural integrity (balanced braces/brackets/quotes, JSON syntax, HTML/XML tags),
 * identifies missing imports, and auto-fixes structural/import deficiencies before saving files
 * to the temp project directory during multi-file project generation.
 */
data class SyntaxIssue(
    val line: Int,
    val message: String,
    val isError: Boolean = true // true = structural error, false = warning / auto-fix notification
)

data class CodeSyntaxValidationResult(
    val isValid: Boolean,
    val hasErrors: Boolean,
    val errors: List<SyntaxIssue>,
    val missingImports: List<String>,
    val autoFixedContent: String,
    val summaryReport: String
)

object CodeSyntaxChecker {
    private const val TAG = "CodeSyntaxChecker"

    fun validateAndRepair(
        filename: String,
        language: String,
        content: String
    ): CodeSyntaxValidationResult {
        val issues = mutableListOf<SyntaxIssue>()
        val missingImports = mutableListOf<String>()
        var workingContent = content
        val lang = language.lowercase().trim()
        val ext = filename.substringAfterLast('.', "").lowercase().trim()

        if (workingContent.isBlank()) {
            issues.add(SyntaxIssue(line = 1, message = "File content is completely empty", isError = true))
            return CodeSyntaxValidationResult(
                isValid = false,
                hasErrors = true,
                errors = issues,
                missingImports = emptyList(),
                autoFixedContent = workingContent,
                summaryReport = buildSummary(filename, issues, emptyList(), false)
            )
        }

        // 1. JSON Structural Validation & Auto-repair
        if (lang == "json" || ext == "json") {
            workingContent = validateAndFixJson(workingContent, issues)
            val hasErrors = issues.any { it.isError }
            return CodeSyntaxValidationResult(
                isValid = !hasErrors,
                hasErrors = hasErrors,
                errors = issues,
                missingImports = emptyList(),
                autoFixedContent = workingContent,
                summaryReport = buildSummary(filename, issues, emptyList(), workingContent != content)
            )
        }

        // 2. Structural Delimiter Balance Check (Braces, Brackets, Parentheses)
        workingContent = checkAndRepairDelimiterBalance(filename, lang, workingContent, issues)

        // 3. Truncation & Abrupt Ending Check
        checkTruncation(workingContent, issues)

        // 4. Missing Import Identification & Auto-Insertion
        val importCheckResult = checkAndFixMissingImports(lang, ext, workingContent)
        missingImports.addAll(importCheckResult.missingImports)
        workingContent = importCheckResult.fixedContent

        if (importCheckResult.missingImports.isNotEmpty()) {
            importCheckResult.missingImports.forEach { imp ->
                issues.add(
                    SyntaxIssue(
                        line = 1,
                        message = "Missing import identified and auto-inserted: $imp",
                        isError = false
                    )
                )
            }
        }

        // 5. XML / HTML Structural Tag Check
        if (lang == "xml" || lang == "html" || ext == "xml" || ext == "html" || ext == "svg") {
            checkXmlHtmlTags(workingContent, issues)
        }

        val hasErrors = issues.any { it.isError }
        val wasAutoFixed = workingContent != content

        if (wasAutoFixed) {
            try {
                Log.i(TAG, "CodeSyntaxChecker auto-remediated $filename (${issues.size} issues/notes handled)")
            } catch (_: Throwable) {
                println("CodeSyntaxChecker auto-remediated $filename (${issues.size} issues/notes handled)")
            }
        }

        return CodeSyntaxValidationResult(
            isValid = !hasErrors,
            hasErrors = hasErrors,
            errors = issues,
            missingImports = missingImports,
            autoFixedContent = workingContent,
            summaryReport = buildSummary(filename, issues, missingImports, wasAutoFixed)
        )
    }

    private fun validateAndFixJson(content: String, issues: MutableList<SyntaxIssue>): String {
        var clean = content.trim()
        try {
            if (clean.startsWith("{")) {
                JSONObject(clean)
            } else if (clean.startsWith("[")) {
                JSONArray(clean)
            }
            return clean
        } catch (e: Exception) {
            issues.add(SyntaxIssue(line = 1, message = "JSON syntax error: ${e.localizedMessage}", isError = true))

            // Attempt trailing comma removal
            clean = clean.replace(Regex(",\\s*([}\\]])"), "$1")

            val openBraces = clean.count { it == '{' } - clean.count { it == '}' }
            val openBrackets = clean.count { it == '[' } - clean.count { it == ']' }

            var repaired = clean
            repeat(openBrackets.coerceAtLeast(0)) { repaired += "\n]" }
            repeat(openBraces.coerceAtLeast(0)) { repaired += "\n}" }

            try {
                if (repaired.startsWith("{")) JSONObject(repaired) else if (repaired.startsWith("[")) JSONArray(repaired)
                issues.add(SyntaxIssue(line = 1, message = "JSON structural delimiters auto-repaired successfully", isError = false))
                return repaired
            } catch (_: Exception) {
                return content
            }
        }
    }

    private fun checkAndRepairDelimiterBalance(
        filename: String,
        lang: String,
        content: String,
        issues: MutableList<SyntaxIssue>
    ): String {
        val stack = Stack<Pair<Char, Int>>()
        var lineNum = 1
        var inString = false
        var stringChar = ' '
        var inSingleComment = false
        var inBlockComment = false
        var i = 0
        val len = content.length

        while (i < len) {
            val c = content[i]
            val next = if (i + 1 < len) content[i + 1] else ' '

            if (c == '\n') {
                lineNum++
                inSingleComment = false
            }

            if (!inSingleComment && !inBlockComment) {
                if (inString) {
                    if (c == '\\') {
                        i += 2
                        continue
                    }
                    if (c == stringChar) {
                        inString = false
                    }
                } else {
                    if (c == '/' && next == '/') {
                        inSingleComment = true
                        i += 2
                        continue
                    } else if (c == '#' && (lang == "python" || lang == "bash" || lang == "yaml" || lang == "yml" || lang == "sh")) {
                        inSingleComment = true
                        i++
                        continue
                    } else if (c == '/' && next == '*') {
                        inBlockComment = true
                        i += 2
                        continue
                    } else if (c == '"' || c == '\'' || c == '`') {
                        inString = true
                        stringChar = c
                    } else {
                        when (c) {
                            '{', '(', '[' -> stack.push(Pair(c, lineNum))
                            '}' -> {
                                if (stack.isNotEmpty() && stack.peek().first == '{') stack.pop()
                                else issues.add(SyntaxIssue(lineNum, "Unmatched closing brace '}'", isError = true))
                            }
                            ')' -> {
                                if (stack.isNotEmpty() && stack.peek().first == '(') stack.pop()
                                else issues.add(SyntaxIssue(lineNum, "Unmatched closing parenthesis ')'", isError = true))
                            }
                            ']' -> {
                                if (stack.isNotEmpty() && stack.peek().first == '[') stack.pop()
                                else issues.add(SyntaxIssue(lineNum, "Unmatched closing bracket ']'", isError = true))
                            }
                        }
                    }
                }
            } else if (inBlockComment && c == '*' && next == '/') {
                inBlockComment = false
                i += 2
                continue
            }

            i++
        }

        if (inString) {
            issues.add(SyntaxIssue(lineNum, "Unclosed string literal at end of file", isError = true))
        }

        if (stack.isNotEmpty()) {
            val unclosedSummary = stack.map { "${it.first} (line ${it.second})" }.joinToString(", ")
            issues.add(SyntaxIssue(lineNum, "Unclosed structural delimiters: $unclosedSummary", isError = true))

            val sb = StringBuilder(content)
            if (inString) sb.append("\"")
            if (inBlockComment) sb.append(" */")

            val missingList = stack.toList().reversed()
            var addedFixes = false
            for (pair in missingList) {
                val matchingClosing = when (pair.first) {
                    '{' -> "}"
                    '(' -> ")"
                    '[' -> "]"
                    else -> ""
                }
                if (matchingClosing.isNotEmpty()) {
                    sb.append("\n").append(matchingClosing)
                    addedFixes = true
                }
            }

            if (addedFixes) {
                issues.add(SyntaxIssue(lineNum, "Auto-inserted missing closing delimiters at EOF", isError = false))
                return sb.toString()
            }
        }

        return content
    }

    private fun checkTruncation(content: String, issues: MutableList<SyntaxIssue>) {
        val lines = content.trim().lines()
        if (lines.isEmpty()) return
        val lastLine = lines.last().trim()

        val suspiciousEndings = listOf("=", "+", "-", "*", "/", "&&", "||", ",", "(", "{", "[", "->", "=>", "fun", "def", "class", "import", "interface")
        if (suspiciousEndings.any { lastLine.endsWith(it) }) {
            issues.add(SyntaxIssue(lines.size, "Code block appears truncated or incomplete (ends with '$lastLine')", isError = true))
        }
    }

    private fun checkXmlHtmlTags(content: String, issues: MutableList<SyntaxIssue>) {
        val tagRegex = Regex("<(/?)(\\w+)[^>]*>")
        val stack = Stack<String>()
        val selfClosingTags = setOf("img", "input", "br", "hr", "meta", "link", "base", "col", "path", "circle", "rect", "line")

        tagRegex.findAll(content).forEach { match ->
            val isClosing = match.groupValues[1] == "/"
            val tagName = match.groupValues[2].lowercase()
            val fullMatch = match.value

            if (fullMatch.endsWith("/>") || selfClosingTags.contains(tagName) || fullMatch.startsWith("<?") || fullMatch.startsWith("<!")) {
                // Self-closing or declaration tag
            } else if (isClosing) {
                if (stack.isNotEmpty() && stack.peek() == tagName) {
                    stack.pop()
                } else {
                    issues.add(SyntaxIssue(1, "Unmatched XML/HTML closing tag </$tagName>", isError = true))
                }
            } else {
                stack.push(tagName)
            }
        }

        if (stack.isNotEmpty()) {
            issues.add(SyntaxIssue(1, "Unclosed XML/HTML tag <${stack.peek()}>", isError = true))
        }
    }

    private data class ImportCheckResult(
        val missingImports: List<String>,
        val fixedContent: String
    )

    private fun checkAndFixMissingImports(
        lang: String,
        ext: String,
        content: String
    ): ImportCheckResult {
        val missing = mutableListOf<String>()
        var updatedContent = content

        when {
            lang == "kotlin" || lang == "java" || ext == "kt" || ext == "java" -> {
                val kotlinJavaImports = mapOf(
                    "Modifier" to "import androidx.compose.ui.Modifier",
                    "Column" to "import androidx.compose.foundation.layout.Column",
                    "Row" to "import androidx.compose.foundation.layout.Row",
                    "Box" to "import androidx.compose.foundation.layout.Box",
                    "Spacer" to "import androidx.compose.foundation.layout.Spacer",
                    "LazyColumn" to "import androidx.compose.foundation.lazy.LazyColumn",
                    "LazyRow" to "import androidx.compose.foundation.lazy.LazyRow",
                    "Text" to "import androidx.compose.material3.Text",
                    "Button" to "import androidx.compose.material3.Button",
                    "Card" to "import androidx.compose.material3.Card",
                    "Scaffold" to "import androidx.compose.material3.Scaffold",
                    "Icon" to "import androidx.compose.material3.Icon",
                    "IconButton" to "import androidx.compose.material3.IconButton",
                    "Color" to "import androidx.compose.ui.graphics.Color",
                    "FontWeight" to "import androidx.compose.ui.text.font.FontWeight",
                    "dp" to "import androidx.compose.ui.unit.dp",
                    "sp" to "import androidx.compose.ui.unit.sp",
                    "remember" to "import androidx.compose.runtime.remember",
                    "mutableStateOf" to "import androidx.compose.runtime.mutableStateOf",
                    "collectAsState" to "import androidx.compose.runtime.collectAsState",
                    "StateFlow" to "import kotlinx.coroutines.flow.StateFlow",
                    "MutableStateFlow" to "import kotlinx.coroutines.flow.MutableStateFlow",
                    "ViewModel" to "import androidx.lifecycle.ViewModel",
                    "Context" to "import android.content.Context",
                    "Intent" to "import android.content.Intent",
                    "Log" to "import android.util.Log",
                    "Toast" to "import android.widget.Toast",
                    "File" to "import java.io.File",
                    "URL" to "import java.net.URL",
                    "UUID" to "import java.util.UUID",
                    "JSONObject" to "import org.json.JSONObject",
                    "JSONArray" to "import org.json.JSONArray",
                    "Dispatchers" to "import kotlinx.coroutines.Dispatchers",
                    "withContext" to "import kotlinx.coroutines.withContext",
                    "launch" to "import kotlinx.coroutines.launch"
                )

                val importsToAdd = mutableListOf<String>()
                kotlinJavaImports.forEach { (symbol, importStmt) ->
                    if (containsSymbolUsage(updatedContent, symbol) && !updatedContent.contains(importStmt) && !updatedContent.contains("${importStmt.substringBeforeLast('.')}.*")) {
                        missing.add(importStmt)
                        importsToAdd.add(importStmt)
                    }
                }

                if (importsToAdd.isNotEmpty()) {
                    updatedContent = insertKotlinImports(updatedContent, importsToAdd)
                }
            }

            lang == "python" || ext == "py" -> {
                val pythonImports = mapOf(
                    "os." to "import os",
                    "sys." to "import sys",
                    "json." to "import json",
                    "re." to "import re",
                    "time." to "import time",
                    "math." to "import math",
                    "random." to "import random",
                    "asyncio." to "import asyncio",
                    "requests." to "import requests",
                    "FastAPI" to "from fastapi import FastAPI",
                    "BaseModel" to "from pydantic import BaseModel",
                    "pd." to "import pandas as pd",
                    "np." to "import numpy as np",
                    "plt." to "import matplotlib.pyplot as plt",
                    "sqlite3." to "import sqlite3",
                    "Path(" to "from pathlib import Path"
                )

                val importsToAdd = mutableListOf<String>()
                pythonImports.forEach { (symbol, importStmt) ->
                    if (updatedContent.contains(symbol) && !updatedContent.contains(importStmt)) {
                        missing.add(importStmt)
                        importsToAdd.add(importStmt)
                    }
                }

                if (importsToAdd.isNotEmpty()) {
                    val lines = updatedContent.lines().toMutableList()
                    val insertIdx = lines.indexOfFirst { !it.trim().startsWith("#") && !it.trim().startsWith("\"\"\"") && it.isNotBlank() }.coerceAtLeast(0)
                    lines.addAll(insertIdx, importsToAdd)
                    updatedContent = lines.joinToString("\n")
                }
            }

            lang == "typescript" || lang == "javascript" || ext == "ts" || ext == "tsx" || ext == "js" || ext == "jsx" -> {
                val jsImports = mapOf(
                    "useState" to "import { useState } from 'react';",
                    "useEffect" to "import { useEffect } from 'react';",
                    "express" to "import express from 'express';",
                    "axios" to "import axios from 'axios';",
                    "fs." to "import fs from 'fs';",
                    "path." to "import path from 'path';"
                )

                val importsToAdd = mutableListOf<String>()
                jsImports.forEach { (symbol, importStmt) ->
                    if (containsSymbolUsage(updatedContent, symbol) && !updatedContent.contains(symbol) && !updatedContent.contains(importStmt)) {
                        missing.add(importStmt)
                        importsToAdd.add(importStmt)
                    }
                }

                if (importsToAdd.isNotEmpty()) {
                    updatedContent = importsToAdd.joinToString("\n") + "\n" + updatedContent
                }
            }
        }

        return ImportCheckResult(missing, updatedContent)
    }

    private fun containsSymbolUsage(content: String, symbol: String): Boolean {
        val regex = Regex("\\b${Regex.escape(symbol)}\\b")
        return regex.containsMatchIn(content)
    }

    private fun insertKotlinImports(content: String, imports: List<String>): String {
        val lines = content.lines().toMutableList()
        val packageIdx = lines.indexOfFirst { it.trim().startsWith("package ") }
        val lastImportIdx = lines.indexOfLast { it.trim().startsWith("import ") }

        val insertPos = when {
            lastImportIdx != -1 -> lastImportIdx + 1
            packageIdx != -1 -> packageIdx + 1
            else -> {
                val headerCommentIdx = lines.indexOfLast { it.trim().startsWith("//") || it.trim().startsWith("/*") }
                if (headerCommentIdx != -1) headerCommentIdx + 1 else 0
            }
        }

        lines.addAll(insertPos, imports.distinct())
        return lines.joinToString("\n")
    }

    private fun buildSummary(
        filename: String,
        issues: List<SyntaxIssue>,
        missingImports: List<String>,
        wasAutoFixed: Boolean
    ): String {
        val sb = StringBuilder()
        sb.append("Syntax Check: ").append(filename).append(" -> ")
        val errorCount = issues.count { it.isError }
        if (errorCount == 0 && missingImports.isEmpty()) {
            sb.append("PASSED (Clean syntax)")
        } else {
            if (errorCount > 0) sb.append("$errorCount structural issue(s). ")
            if (missingImports.isNotEmpty()) sb.append("${missingImports.size} missing import(s) identified. ")
            if (wasAutoFixed) sb.append("[Auto-Remediated]")
        }
        return sb.toString()
    }
}
