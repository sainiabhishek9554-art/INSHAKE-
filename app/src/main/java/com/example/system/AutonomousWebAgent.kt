package com.example.system

import android.content.Context
import android.content.Intent
import android.net.Uri
import java.net.URLEncoder

data class AutonomousWebTaskResult(
    val taskQuery: String,
    val siteTitle: String,
    val targetUrl: String,
    val description: String,
    val confirmationMessage: String,
    val isCuratedSite: Boolean = true
)

object AutonomousWebAgent {

    /**
     * Determines whether the user command is an autonomous web/browser request.
     * E.g. "AI SEARCH BEST FREE SITE ON MY BROWSER TO DOWNLOAD SONGS",
     * "search on browser best compiler", "open site to download wallpapers", etc.
     */
    fun isAutonomousBrowserCommand(prompt: String): Boolean {
        val lower = prompt.lowercase().trim()

        val mentionsBrowserOrSite = lower.contains("browser") ||
                lower.contains("chrome") ||
                lower.contains("site") ||
                lower.contains("website") ||
                lower.contains("web site") ||
                lower.contains("portal") ||
                lower.contains("link") ||
                lower.contains("internet")

        val isSearchOrTaskAction = lower.contains("search") ||
                lower.contains("find") ||
                lower.contains("dhoondho") ||
                lower.contains("dhoond") ||
                lower.contains("open") ||
                lower.contains("kholo") ||
                lower.contains("best") ||
                lower.contains("free") ||
                lower.contains("download") ||
                lower.contains("browse") ||
                lower.contains("look up") ||
                lower.contains("visit")

        if (lower.startsWith("ai search") || lower.startsWith("search on browser") || lower.startsWith("open on browser")) {
            return true
        }

        return mentionsBrowserOrSite && isSearchOrTaskAction
    }

    /**
     * Analyzes the user's command and resolves the absolute best target site, URL,
     * description, and spoken confirmation.
     */
    fun resolveAutonomousTask(prompt: String): AutonomousWebTaskResult {
        val lower = prompt.lowercase().trim()

        // Extract the core task from natural language
        val coreTask = cleanTaskQuery(prompt)

        // 1. Songs / Music / Audio Download (User's primary highlight example)
        if (lower.contains("song") || lower.contains("music") || lower.contains("mp3") || lower.contains("gana") || lower.contains("audio track")) {
            return if (lower.contains("bollywood") || lower.contains("hindi") || lower.contains("punjabi") || lower.contains("desi")) {
                AutonomousWebTaskResult(
                    taskQuery = coreTask,
                    siteTitle = "JioSaavn Free Music Portal",
                    targetUrl = "https://www.jiosaavn.com",
                    description = "Millions of Hindi, Bollywood, Punjabi and international songs with free streaming and downloads.",
                    confirmationMessage = "⚡ Sovereign Agent: Found the top portal for songs. Launching JioSaavn on your browser."
                )
            } else {
                AutonomousWebTaskResult(
                    taskQuery = coreTask,
                    siteTitle = "Free Music Archive (FMA)",
                    targetUrl = "https://freemusicarchive.org",
                    description = "The premier legal library for high-quality, royalty-free MP3 song downloads and Creative Commons tracks.",
                    confirmationMessage = "⚡ Sovereign Agent: Found the best legal free site to download songs. Launching Free Music Archive (freemusicarchive.org) on your browser."
                )
            }
        }

        // 2. Movies / Video Streaming
        if (lower.contains("movie") || lower.contains("film") || lower.contains("cinema") || lower.contains("video download") || lower.contains("stream movie")) {
            return AutonomousWebTaskResult(
                taskQuery = coreTask,
                siteTitle = "Internet Archive Moving Images",
                targetUrl = "https://archive.org/details/movies",
                description = "Over 10 million free, legal public-domain movies, documentaries, and classic films.",
                confirmationMessage = "⚡ Sovereign Agent: Found the best free legal movie archive. Opening Internet Archive Movies on your browser."
            )
        }

        // 3. Free Stock Photos / Wallpapers / Images
        if (lower.contains("photo") || lower.contains("image") || lower.contains("wallpaper") || lower.contains("stock photo") || lower.contains("picture")) {
            return AutonomousWebTaskResult(
                taskQuery = coreTask,
                siteTitle = "Unsplash Free HD Photos",
                targetUrl = "https://unsplash.com",
                description = "Over 3 million beautiful high-resolution free stock photos and wallpapers with unrestricted licensing.",
                confirmationMessage = "⚡ Sovereign Agent: Found the best free site for photos and wallpapers. Opening Unsplash on your browser."
            )
        }

        // 4. Learn Coding / Programming / Tutorials
        if (lower.contains("code") || lower.contains("coding") || lower.contains("learn python") || lower.contains("learn java") || lower.contains("programming") || lower.contains("web development")) {
            return AutonomousWebTaskResult(
                taskQuery = coreTask,
                siteTitle = "freeCodeCamp",
                targetUrl = "https://www.freecodecamp.org",
                description = "World's leading 100% free programming curriculum, interactive tutorials, and verified certifications.",
                confirmationMessage = "⚡ Sovereign Agent: Found the top platform to learn coding for free. Launching freeCodeCamp on your browser."
            )
        }

        // 5. Online Code Compilers & IDEs
        if (lower.contains("compiler") || lower.contains("online ide") || lower.contains("run code") || lower.contains("online editor")) {
            return AutonomousWebTaskResult(
                taskQuery = coreTask,
                siteTitle = "Programiz Online Compiler",
                targetUrl = "https://www.programiz.com/online-compiler",
                description = "Fast, lightweight online compilers for Python, C++, Java, JavaScript, and C#.",
                confirmationMessage = "⚡ Sovereign Agent: Found the best fast online compiler. Launching Programiz on your browser."
            )
        }

        // 6. Resume / CV Builders
        if (lower.contains("resume") || lower.contains("cv") || lower.contains("bio data") || lower.contains("curriculum vitae")) {
            return AutonomousWebTaskResult(
                taskQuery = coreTask,
                siteTitle = "FlowCV Resume Builder",
                targetUrl = "https://flowcv.com",
                description = "Modern, ATS-friendly free resume builder with flexible formatting and instant PDF export.",
                confirmationMessage = "⚡ Sovereign Agent: Found the highest-rated free resume builder. Launching FlowCV on your browser."
            )
        }

        // 7. PDF Tools & Converters
        if (lower.contains("pdf") || lower.contains("convert word to pdf") || lower.contains("compress pdf") || lower.contains("merge pdf")) {
            return AutonomousWebTaskResult(
                taskQuery = coreTask,
                siteTitle = "iLovePDF Online Tools",
                targetUrl = "https://www.ilovepdf.com",
                description = "Comprehensive suite of 100% free PDF merging, splitting, compressing, and editing tools.",
                confirmationMessage = "⚡ Sovereign Agent: Found the best free PDF utility portal. Launching iLovePDF on your browser."
            )
        }

        // 8. File / Video / Audio Converters
        if (lower.contains("convert") || lower.contains("converter") || lower.contains("mp4 to mp3") || lower.contains("format")) {
            return AutonomousWebTaskResult(
                taskQuery = coreTask,
                siteTitle = "CloudConvert Universal Converter",
                targetUrl = "https://cloudconvert.com",
                description = "Universal online file converter supporting audio, video, document, and image formats.",
                confirmationMessage = "⚡ Sovereign Agent: Found the top universal file converter. Launching CloudConvert on your browser."
            )
        }

        // 9. Free eBooks / Books / Reading
        if (lower.contains("book") || lower.contains("novel") || lower.contains("ebook") || lower.contains("kitab") || lower.contains("literature")) {
            return AutonomousWebTaskResult(
                taskQuery = coreTask,
                siteTitle = "Project Gutenberg Free eBooks",
                targetUrl = "https://www.gutenberg.org",
                description = "Library of over 70,000 free public-domain eBooks in EPUB and Kindle format.",
                confirmationMessage = "⚡ Sovereign Agent: Found the best free eBook library. Launching Project Gutenberg on your browser."
            )
        }

        // 10. Sound Effects / Audio FX
        if (lower.contains("sound effect") || lower.contains("sfx") || lower.contains("audio fx") || lower.contains("sample")) {
            return AutonomousWebTaskResult(
                taskQuery = coreTask,
                siteTitle = "Freesound Collaborative Audio",
                targetUrl = "https://freesound.org",
                description = "Massive database of Creative Commons licensed audio clips, sound effects, and Foley samples.",
                confirmationMessage = "⚡ Sovereign Agent: Found the top sound effects archive. Launching Freesound on your browser."
            )
        }

        // 11. Specific popular domains requested directly
        if (lower.contains("youtube")) {
            val q = coreTask.replace("youtube", "").trim()
            val url = if (q.isNotBlank()) "https://www.youtube.com/results?search_query=${encode(q)}" else "https://www.youtube.com"
            return AutonomousWebTaskResult(
                taskQuery = coreTask,
                siteTitle = "YouTube",
                targetUrl = url,
                description = "World's largest video streaming and discovery platform.",
                confirmationMessage = "⚡ Sovereign Agent: Opening YouTube search on your browser."
            )
        }
        if (lower.contains("github")) {
            val q = coreTask.replace("github", "").trim()
            val url = if (q.isNotBlank()) "https://github.com/search?q=${encode(q)}" else "https://github.com"
            return AutonomousWebTaskResult(
                taskQuery = coreTask,
                siteTitle = "GitHub",
                targetUrl = url,
                description = "Open source code repositories, software libraries, and developer tools.",
                confirmationMessage = "⚡ Sovereign Agent: Opening GitHub on your browser."
            )
        }
        if (lower.contains("amazon")) {
            val q = coreTask.replace("amazon", "").trim()
            val url = if (q.isNotBlank()) "https://www.amazon.in/s?k=${encode(q)}" else "https://www.amazon.in"
            return AutonomousWebTaskResult(
                taskQuery = coreTask,
                siteTitle = "Amazon Store",
                targetUrl = url,
                description = "Online marketplace, electronics, books, and deals.",
                confirmationMessage = "⚡ Sovereign Agent: Opening Amazon on your browser."
            )
        }

        // 12. General Autonomous Web Search:
        // Automatically curates a precision Google search query for the user's task
        val searchUrl = "https://www.google.com/search?q=${encode(coreTask)}"
        val cleanLabel = if (coreTask.length > 30) coreTask.take(28) + "..." else coreTask
        return AutonomousWebTaskResult(
            taskQuery = coreTask,
            siteTitle = "Web Search: $cleanLabel",
            targetUrl = searchUrl,
            description = "Targeted search engine query curated and launched on your browser.",
            confirmationMessage = "⚡ Sovereign Agent: Searched for '$coreTask' in the background and launched the top results on your browser.",
            isCuratedSite = false
        )
    }

    /**
     * Executes the task autonomously: launches the browser with the target URL,
     * records the action into Copilot background activity logs, and returns the result.
     */
    fun executeAutonomousTask(
        phoneController: PhoneSystemController,
        prompt: String
    ): AutonomousWebTaskResult {
        val taskResult = resolveAutonomousTask(prompt)

        // Launch browser immediately
        phoneController.openBrowserUrl(taskResult.targetUrl)

        // Record to Background Activity Log Manager for system visibility
        try {
            BackgroundActivityLogManager.logActivity(
                title = "Web Agent: ${taskResult.siteTitle}",
                description = "${taskResult.description} (URL: ${taskResult.targetUrl})",
                category = "WEB_AGENT",
                actionPayload = taskResult.targetUrl
            )
        } catch (_: Exception) {}

        return taskResult
    }

    private fun cleanTaskQuery(rawPrompt: String): String {
        var clean = rawPrompt.trim()

        // Strip common prefixes
        val prefixes = listOf(
            "ai search",
            "search on my browser for",
            "search on my browser",
            "search on browser for",
            "search on browser",
            "search on chrome for",
            "search on chrome",
            "search the web for",
            "search web for",
            "search for",
            "search",
            "find best free site on my browser to",
            "find best free site to",
            "find best site on my browser to",
            "find best site to",
            "find on browser",
            "find on my browser",
            "find",
            "open on browser",
            "open on my browser",
            "open in browser",
            "open in my browser",
            "open site for",
            "open site to",
            "open",
            "look up on browser",
            "look up",
            "browser pe search karo",
            "browser me search karo",
            "browser me kholo",
            "browser pe kholo"
        )

        val lower = clean.lowercase()
        for (prefix in prefixes) {
            if (lower.startsWith(prefix)) {
                clean = clean.substring(prefix.length).trim()
                break
            }
        }

        // Clean trailing or middle "on my browser" / "in browser"
        clean = clean
            .replace(Regex("(?i)\\s*on my browser\\s*"), " ")
            .replace(Regex("(?i)\\s*in my browser\\s*"), " ")
            .replace(Regex("(?i)\\s*on browser\\s*"), " ")
            .replace(Regex("(?i)\\s*in browser\\s*"), " ")
            .replace(Regex("(?i)\\s*browser pe\\s*"), " ")
            .replace(Regex("(?i)\\s*browser me\\s*"), " ")
            .trim()

        return if (clean.isNotBlank()) clean else rawPrompt.trim()
    }

    /**
     * Executes the autonomous browser action on the Android device by opening
     * the resolved best target URL in the user's default browser.
     */
    fun executeBrowserTask(context: Context, task: AutonomousWebTaskResult): Boolean {
        return try {
            val formattedUrl = if (!task.targetUrl.startsWith("http://", ignoreCase = true) &&
                !task.targetUrl.startsWith("https://", ignoreCase = true)) {
                "https://${task.targetUrl}"
            } else task.targetUrl

            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(formattedUrl)).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            e.printStackTrace()
            try {
                val searchIntent = Intent(Intent.ACTION_WEB_SEARCH).apply {
                    putExtra(android.app.SearchManager.QUERY, task.taskQuery)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(searchIntent)
                true
            } catch (fallbackEx: Exception) {
                fallbackEx.printStackTrace()
                false
            }
        }
    }

    private fun encode(s: String): String {
        return try {
            URLEncoder.encode(s, "UTF-8")
        } catch (e: Exception) {
            s.replace(" ", "+")
        }
    }
}
