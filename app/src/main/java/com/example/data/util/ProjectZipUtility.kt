package com.example.data.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.model.GeneratedProjectArchitecture
import java.io.File
import java.io.FileOutputStream

object ProjectZipUtility {

    /**
     * Creates a physical .zip file in the app cache directory for immediate sharing or inspection.
     */
    fun createProjectZipFile(context: Context, project: GeneratedProjectArchitecture): File {
        val sanitizedName = project.projectName.replace(Regex("[^a-zA-Z0-9_-]"), "_").lowercase()
        val zipsDir = File(context.cacheDir, "zips").apply { mkdirs() }
        val zipFile = File(zipsDir, "${sanitizedName}_architecture.zip")
        
        val zipBytes = project.generateZipByteArray()
        FileOutputStream(zipFile).use { fos ->
            fos.write(zipBytes)
            fos.flush()
        }
        return zipFile
    }

    /**
     * Shares the .zip file using Android FileProvider and standard share intent.
     */
    fun shareProjectZip(context: Context, project: GeneratedProjectArchitecture): Boolean {
        return try {
            val zipFile = createProjectZipFile(context, project)
            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                zipFile
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/zip"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "${project.projectName} - Complete Software Architecture & Source Code (.zip)")
                putExtra(
                    Intent.EXTRA_TEXT,
                    "📦 Project: ${project.projectName}\n" +
                            "💡 Tagline: ${project.tagline}\n" +
                            "⚡ Tech Stack: ${project.frontendStack} | ${project.backendStack} | ${project.databaseStack}\n" +
                            "📄 Files: ${project.files.size} across ${project.getAllFolders().size} directories\n" +
                            "Generated with INSHAKE Deep Thinking AI Coder Brain."
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val chooser = Intent.createChooser(shareIntent, "Export & Share Project ZIP: ${project.projectName}").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Error creating zip: ${e.message}", Toast.LENGTH_LONG).show()
            false
        }
    }

    /**
     * Saves the .zip file to the public Downloads directory so the user can access it via device files.
     */
    fun saveProjectZipToDownloads(context: Context, project: GeneratedProjectArchitecture): Uri? {
        return try {
            val sanitizedName = project.projectName.replace(Regex("[^a-zA-Z0-9_-]"), "_").lowercase()
            val fileName = "${sanitizedName}_full_project.zip"
            val zipBytes = project.generateZipByteArray()

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/zip")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/INSHAKE_Projects")
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
                if (uri != null) {
                    resolver.openOutputStream(uri)?.use { os ->
                        os.write(zipBytes)
                        os.flush()
                    }
                    Toast.makeText(context, "💾 Downloaded to Downloads/INSHAKE_Projects/$fileName", Toast.LENGTH_LONG).show()
                    uri
                } else {
                    // Fallback to cache and share
                    shareProjectZip(context, project)
                    null
                }
            } else {
                val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                val targetFile = File(downloadsDir, fileName)
                targetFile.writeBytes(zipBytes)
                Toast.makeText(context, "💾 Saved to ${targetFile.absolutePath}", Toast.LENGTH_LONG).show()
                Uri.fromFile(targetFile)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            // Fallback to sharing
            shareProjectZip(context, project)
            null
        }
    }

    fun formatBytes(bytes: Long): String = ByteFormatUtils.formatBytes(bytes)
}
