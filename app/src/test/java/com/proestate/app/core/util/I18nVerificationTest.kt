package com.proestate.app.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.regex.Pattern

/**
 * Verification tests for internationalization (i18n) and RTL/LTR support.
 *
 * These tests ensure:
 * 1. Key parity across all locale resource files (values, values-ar, values-fa)
 * 2. No Arabic/Persian literals in Kotlin UI source files
 */
class I18nVerificationTest {

    private val resDir = File("src/main/res")
    private val srcDir = File("src/main/java")

    @Test
    fun testKeyParityAcrossAllLocaleFiles() {
        val localeDirs = listOf("values", "values-ar", "values-fa")
        val stringFiles = listOf(
            "strings.xml",
            "strings_extra.xml",
            "strings_screens.xml",
            "strings_validation.xml"
        )

        for (fileName in stringFiles) {
            val keySets = mutableMapOf<String, Set<String>>()

            for (locale in localeDirs) {
                val file = File(resDir, "$locale/$fileName")
                assertTrue("Resource file not found: $file", file.exists())

                val keys = parseStringKeys(file)
                keySets[locale] = keys
            }

            // Verify all locales have the same keys
            val baseKeys = keySets["values"]!!
            for (locale in listOf("values-ar", "values-fa")) {
                val localeKeys = keySets[locale]!!
                val missing = baseKeys - localeKeys
                val extra = localeKeys - baseKeys

                assertEquals(
                    "Missing keys in $locale for $fileName: ${missing.joinToString(", ")}",
                    0, missing.size
                )
                assertEquals(
                    "Extra keys in $locale for $fileName: ${extra.joinToString(", ")}",
                    0, extra.size
                )
            }
        }
    }

    @Test
    fun testNoArabicPersianLiteralsInKotlinUISourceFiles() {
        val arabicPattern = Pattern.compile("[\\u0600-\\u06FF\\u0750-\\u077F\\u08A0-\\u08FF\\uFB50-\\uFDFF\\uFE70-\\uFEFF]")
        val violations = mutableListOf<String>()

        findKotlinFiles(srcDir).forEach { file ->
            val content = file.readText()
            val lines = content.split("\n".toRegex()).toList()

            for ((index, line) in lines.withIndex()) {
                val trimmed = line.trimStart()
                // Skip full-line comments
                if (trimmed.startsWith("//") || trimmed.startsWith("/*") || trimmed.startsWith("*")) {
                    continue
                }
                // Remove inline comments (both // and /* */ styles) to check only code
                var codePart = line
                val slashSlashIdx = codePart.indexOf("//")
                if (slashSlashIdx >= 0) {
                    codePart = codePart.substring(0, slashSlashIdx)
                }
                // Remove /* */ style inline comments
                var commentStart = codePart.indexOf("/*")
                while (commentStart >= 0) {
                    val commentEnd = codePart.indexOf("*/", commentStart)
                    if (commentEnd >= 0) {
                        codePart = codePart.substring(0, commentStart) + codePart.substring(commentEnd + 2)
                        commentStart = codePart.indexOf("/*")
                    } else {
                        // Unclosed comment - remove rest of line
                        codePart = codePart.substring(0, commentStart)
                        break
                    }
                }
                codePart = codePart.trim()
                if (codePart.isEmpty()) {
                    continue
                }
                // Skip string resource references (R.string.xxx)
                if (codePart.contains("R.string.")) {
                    continue
                }
                // Skip string literals that are clearly not UI text (package names, annotations, etc.)
                if (codePart.contains("package ") || codePart.contains("import ")) {
                    continue
                }

                val matcher = arabicPattern.matcher(codePart)
                if (matcher.find()) {
                    violations.add("${file.path}:${index + 1}: ${line.trim()}")
                }
            }
        }

        assertEquals(
            "Found Arabic/Persian literals in Kotlin source files (outside comments):\n${violations.joinToString("\n")}",
            0, violations.size
        )
    }

    private fun parseStringKeys(file: File): Set<String> {
        val content = file.readText()
        val pattern = Pattern.compile("<string name=\"([^\"]+)\"")
        val matcher = pattern.matcher(content)
        val keys = mutableSetOf<String>()
        while (matcher.find()) {
            val key = matcher.group(1)
            if (key != null) keys.add(key)
        }
        return keys
    }

    private fun findKotlinFiles(dir: File): List<File> {
        val files = mutableListOf<File>()
        if (dir.exists()) {
            dir.walkTopDown().forEach { file ->
                if (file.extension == "kt") {
                    files.add(file)
                }
            }
        }
        return files
    }
}