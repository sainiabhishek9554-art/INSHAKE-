package com.example

import com.example.data.api.AICoderStudioService
import com.example.data.model.ProjectArchitectureType
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AICoderStudioServiceTest {

    private val service = AICoderStudioService()

    @Test
    fun testGenerateErpArchitecture() = runBlocking {
        val result = service.generateProject(
            userIdeaPrompt = "Electronics manufacturing ERP with inventory and accounting",
            projectType = ProjectArchitectureType.ERP_ENTERPRISE
        )

        assertTrue(result.isSuccess)
        val project = result.getOrThrow()

        assertNotNull(project)
        assertTrue(project.projectName.isNotEmpty())
        assertTrue(project.files.isNotEmpty())

        val folders = project.getAllFolders()
        assertTrue(folders.isNotEmpty())

        // Verify key ERP files exist
        val hasSchema = project.files.any { it.path.contains("schema.sql") }
        val hasController = project.files.any { it.path.contains("InventoryController.kt") }
        val hasFrontend = project.files.any { it.path.contains("page.tsx") }

        assertTrue(hasSchema)
        assertTrue(hasController)
        assertTrue(hasFrontend)
    }

    @Test
    fun testGeneratePosArchitecture() = runBlocking {
        val result = service.generateProject(
            userIdeaPrompt = "Touch screen retail POS with thermal receipt printer",
            projectType = ProjectArchitectureType.POS_RETAIL
        )

        assertTrue(result.isSuccess)
        val project = result.getOrThrow()

        assertEquals(ProjectArchitectureType.POS_RETAIL, project.projectType)
        assertTrue(project.files.any { it.path.contains("PosCheckoutEngine.kt") })
        assertTrue(project.files.any { it.path.contains("ThermalReceiptPrinter.kt") })
    }

    @Test
    fun testExportBundlesAndScripts() = runBlocking {
        val result = service.generateProject(
            userIdeaPrompt = "POS billing system",
            projectType = ProjectArchitectureType.POS_RETAIL
        )
        val project = result.getOrThrow()

        // 1. Entire Project Bundle
        val entireBundle = project.exportEntireProjectAsBundle()
        assertTrue(entireBundle.contains("COMPLETE PROJECT ARCHITECTURE & FILES BUNDLE"))
        assertTrue(entireBundle.contains(project.projectName))
        assertTrue(entireBundle.contains("PosCheckoutEngine.kt"))

        // 2. Folder Bundle
        val folders = project.getAllFolders()
        val focusedFolder = folders.firstOrNull { it.isNotEmpty() } ?: ""
        val folderBundle = project.exportFolderAsBundle(focusedFolder)
        assertTrue(folderBundle.contains("FOLDER BUNDLE: $focusedFolder"))

        // 3. Shell Extraction Script
        val shellScript = project.exportAsShellScript()
        assertTrue(shellScript.startsWith("#!/usr/bin/env bash"))
        assertTrue(shellScript.contains("mkdir -p"))
        assertTrue(shellScript.contains("cat << 'EOF_INSHAKE_"))
    }
}
