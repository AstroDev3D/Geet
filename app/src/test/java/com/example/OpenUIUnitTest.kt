package com.example

import com.example.ui.openui.GeetOpenUISchema
import com.example.ui.openui.OpenUILangParser
import com.example.ui.openui.OpenUINode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenUIUnitTest {

    @Test
    fun parsesLibrarySnapshotScriptIntoBentoTree() {
        val script = GeetOpenUISchema.librarySnapshotScript(
            trackCount = 42,
            likedCount = 7,
            playlistCount = 3,
            losslessCount = 12,
            totalDurationLabel = "2h 15m",
        )
        val doc = OpenUILangParser.parse(script)
        val root = doc.root as? OpenUINode.Component
        assertNotNull(root)
        assertEquals("Stack", root?.name)
        assertEquals(2, root?.args?.size)

        val row1 = root?.args?.get(0) as? OpenUINode.Component
        assertEquals("BentoRow", row1?.name)
        val tracksTile = row1?.args?.get(0) as? OpenUINode.Component
        assertEquals("StatTile", tracksTile?.name)
        assertEquals("42", (tracksTile?.args?.get(1) as? OpenUINode.TextValue)?.value)
        assertEquals("2h 15m", (tracksTile?.args?.get(2) as? OpenUINode.TextValue)?.value)
        assertEquals("downloaded", (tracksTile?.args?.get(4) as? OpenUINode.TextValue)?.value)
    }

    @Test
    fun toleratesPartialStreamingTrailingLine() {
        val partial = """
            t = StatTile("Library", "5", "18 min", "library", "downloaded")
            root = BentoRow(t
        """.trimIndent()
        val doc = OpenUILangParser.parse(partial)
        assertTrue(doc.bindings.containsKey("t"))
        assertNotNull(doc.root)
    }
}
