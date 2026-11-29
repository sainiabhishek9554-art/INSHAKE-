package com.example

import com.example.data.util.CodeSyntaxChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CodeSyntaxCheckerTest {

    @Test
    fun testMissingImportsIdentificationAndFixInKotlin() {
        val codeWithoutImports = """
            package com.example.demo

            class MyScreenViewModel : ViewModel() {
                val state = MutableStateFlow("init")
            }
        """.trimIndent()

        val result = CodeSyntaxChecker.validateAndRepair(
            filename = "MyScreenViewModel.kt",
            language = "kotlin",
            content = codeWithoutImports
        )

        assertTrue(result.missingImports.contains("import androidx.lifecycle.ViewModel"))
        assertTrue(result.missingImports.contains("import kotlinx.coroutines.flow.MutableStateFlow"))
        assertTrue(result.autoFixedContent.contains("import androidx.lifecycle.ViewModel"))
        assertTrue(result.autoFixedContent.contains("import kotlinx.coroutines.flow.MutableStateFlow"))
    }

    @Test
    fun testStructuralUnclosedBracesAutoFix() {
        val truncatedCode = """
            package com.example.demo

            class UnclosedService {
                fun process() {
                    if (true) {
                        println("Hello")
        """.trimIndent()

        val result = CodeSyntaxChecker.validateAndRepair(
            filename = "UnclosedService.kt",
            language = "kotlin",
            content = truncatedCode
        )

        assertTrue(result.hasErrors)
        // Auto-repaired content should have inserted missing closing braces at EOF
        val openBraces = result.autoFixedContent.count { it == '{' }
        val closeBraces = result.autoFixedContent.count { it == '}' }
        assertEquals(openBraces, closeBraces)
    }

    @Test
    fun testJsonSyntaxValidationAndTrailingCommaFix() {
        val jsonWithTrailingComma = """
            {
                "name": "INSHAKE",
                "version": "1.0",
            }
        """.trimIndent()

        val result = CodeSyntaxChecker.validateAndRepair(
            filename = "config.json",
            language = "json",
            content = jsonWithTrailingComma
        )

        // Verify trailing comma was stripped and json parses cleanly
        org.json.JSONObject(result.autoFixedContent)
        assertFalse(result.autoFixedContent.contains("\",\n            }\""))
    }
}
