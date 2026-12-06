package com.stillfocus.app

import com.stillfocus.core.LocalBackupCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class Milestone7AppTest {
    private fun locateResFile(relativePath: String): File {
        val fromAppModule = File("src/main/res/$relativePath")
        if (fromAppModule.exists()) return fromAppModule
        val fromRoot = File("app/src/main/res/$relativePath")
        if (fromRoot.exists()) return fromRoot
        error("Could not locate resource file $relativePath")
    }

    private fun extractFormatPlaceholders(text: String): List<String> =
        Regex("%(?:\\d+\\$)?[dsf]|%%").findAll(text).map { it.value }.toList().sorted()

    @Test
    fun appIconCacheScalesOversizedIconsWithoutUpscalingSmallIcons() {
        assertEquals(96 to 96, AppIconCache.scaleDimensions(512, 512, 96))
        assertEquals(96 to 48, AppIconCache.scaleDimensions(400, 200, 96))
        assertEquals(48 to 96, AppIconCache.scaleDimensions(200, 400, 96))
        assertEquals(48 to 48, AppIconCache.scaleDimensions(48, 48, 96))
        assertEquals(96 to 96, AppIconCache.scaleDimensions(-1, -1, 96))
    }

    @Test
    fun englishAndHindiStringsAndPluralsMaintainFullKeyAndFormatParity() {
        val enDoc = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(locateResFile("values/strings.xml")).documentElement
        val hiDoc = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(locateResFile("values-hi/strings.xml")).documentElement

        fun collectStrings(root: Element): Map<String, String> {
            val map = linkedMapOf<String, String>()
            val nodes = root.getElementsByTagName("string")
            for (i in 0 until nodes.length) {
                val el = nodes.item(i) as Element
                map[el.getAttribute("name")] = el.textContent.orEmpty()
            }
            return map
        }

        fun collectPlurals(root: Element): Map<String, Map<String, String>> {
            val map = linkedMapOf<String, Map<String, String>>()
            val nodes = root.getElementsByTagName("plurals")
            for (i in 0 until nodes.length) {
                val el = nodes.item(i) as Element
                val items = linkedMapOf<String, String>()
                val children = el.getElementsByTagName("item")
                for (j in 0 until children.length) {
                    val itemEl = children.item(j) as Element
                    items[itemEl.getAttribute("quantity")] = itemEl.textContent.orEmpty()
                }
                map[el.getAttribute("name")] = items
            }
            return map
        }

        val enStrings = collectStrings(enDoc)
        val hiStrings = collectStrings(hiDoc)
        assertEquals("String keys differ between values/ and values-hi/", enStrings.keys, hiStrings.keys)

        enStrings.forEach { (key, enVal) ->
            val hiVal = hiStrings[key].orEmpty()
            assertTrue("Hindi translation blank for $key", hiVal.isNotBlank())
            assertEquals(
                "Format placeholders mismatch for string $key",
                extractFormatPlaceholders(enVal),
                extractFormatPlaceholders(hiVal)
            )
        }

        val enPlurals = collectPlurals(enDoc)
        val hiPlurals = collectPlurals(hiDoc)
        assertEquals("Plural keys differ between values/ and values-hi/", enPlurals.keys, hiPlurals.keys)
        assertTrue(enPlurals.size >= 15)

        enPlurals.forEach { (key, enForms) ->
            val hiForms = hiPlurals[key].orEmpty()
            assertTrue("EN plural missing 'one' for $key", "one" in enForms)
            assertTrue("EN plural missing 'other' for $key", "other" in enForms)
            assertTrue("HI plural missing 'one' for $key", "one" in hiForms)
            assertTrue("HI plural missing 'other' for $key", "other" in hiForms)
            assertEquals(
                "Plural placeholder mismatch for $key (one)",
                extractFormatPlaceholders(enForms["one"].orEmpty()),
                extractFormatPlaceholders(hiForms["one"].orEmpty())
            )
            assertEquals(
                "Plural placeholder mismatch for $key (other)",
                extractFormatPlaceholders(enForms["other"].orEmpty()),
                extractFormatPlaceholders(hiForms["other"].orEmpty())
            )
            assertTrue(
                "HI quantity='one' (used for 0 in Hindi CLDR) must format count dynamically for $key",
                hiForms["one"].orEmpty().contains("%")
            )
        }
        val reviewHiOne = hiPlurals["modes_builder_review_fmt"]?.get("one").orEmpty()
        assertEquals("Custom · Study · 30 मि · 0 ऐप", reviewHiOne.format(java.util.Locale.forLanguageTag("hi"), "Custom", "Study", 30, 0))
    }

    @Test
    fun backupPreviewAndLocaleConstantsRemainWellFormed() {
        val sampleJson = LocalBackupCodec.encode(
            LocalBackupCodec.ParsedBackup(
                schema = 6,
                exportedAt = 1_700_000_000_000L,
                subjects = listOf("General", "Physics"),
                youtubeItems = listOf(
                    LocalBackupCodec.BackupYouTubeRecord("CHANNEL", "@khanacademy", "Khan Academy", "Physics", true, 123L, "Note")
                ),
                tasks = listOf(
                    LocalBackupCodec.BackupTaskRecord("Revise Ch 1", false, "Physics", 1, 1L, "CHANNEL", "@khanacademy")
                ),
                chapters = emptyList(),
                exams = emptyList(),
                plans = emptyList(),
                rules = emptyList(),
                browserCategories = emptyList(),
                modes = emptyList(),
                history = emptyList(),
                achievements = emptyList(),
                studyPreferences = null,
                sessionTemplates = null,
                parentConfig = null,
                preferences = null
            )
        )
        val preview = LocalBackupCodec.preview(sampleJson)
        assertNotNull(preview)
        assertEquals(6, preview?.schema)
        assertEquals(2, preview?.subjectsCount)
        assertEquals(1, preview?.tasksCount)
        assertEquals(1, preview?.youtubeRulesCount)
        assertFalse(BuildConfig.APPLICATION_ID.isBlank())
        assertEquals("com.stillfocus.app", BuildConfig.APPLICATION_ID)
    }
}
