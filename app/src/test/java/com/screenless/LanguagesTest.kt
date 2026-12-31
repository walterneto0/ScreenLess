package com.screenless

import org.junit.Assert.assertEquals
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class LanguagesTest {
    private val res = File("src/main/res")
    private val placeholder = Regex("%(\\d\\$)?[sd]")

    /** Name of each text -> its placeholders. Every form of a plural must have the same ones. */
    private fun texts(folder: String): Map<String, Set<List<String>>> {
        val root = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File(res, "$folder/strings.xml")).documentElement
        fun marks(e: Element) = placeholder.findAll(e.textContent).map { it.value }.sorted().toList()
        fun all(tag: String, from: Element = root) = from.getElementsByTagName(tag).let { l -> List(l.length) { l.item(it) as Element } }
        return all("string").associate { it.getAttribute("name") to setOf(marks(it)) } +
            all("plurals").associate { p -> p.getAttribute("name") to all("item", p).map(::marks).toSet() }
    }

    @Test fun everyLanguageHasEveryText() {
        val english = texts("values")
        LANGUAGES.map { it.first }.filter { it != "en" }.forEach { assertEquals(it, english, texts("values-$it")) }
    }

    @Test fun listMatchesTheFolders() {
        val folders = res.listFiles()!!.filter { it.name.startsWith("values-") && File(it, "strings.xml").exists() }
        assertEquals(folders.map { it.name.removePrefix("values-") }.toSet() + "en", LANGUAGES.map { it.first }.toSet())
    }
}
