package io.github.itstrue54.gridironacademy.ui

import androidx.compose.ui.test.*
import io.github.itstrue54.gridironacademy.content.ClasspathContentSource
import io.github.itstrue54.gridironacademy.content.ContentLoader
import io.github.itstrue54.gridironacademy.ui.components.TermSheet
import io.github.itstrue54.gridironacademy.ui.theme.GridironTheme
import io.github.itstrue54.gridironacademy.ui.theme.Skin
import kotlin.test.Test
import kotlin.test.assertTrue

/** The term sheet a drill's idea chip opens (recall design 5.1): the Kid line or the full one. */
@OptIn(ExperimentalTestApi::class)
class TermSheetUiTest {
    private val td = ContentLoader.load(ClasspathContentSource()).glossary.entries.first { it.id == "touchdown" }

    @Test fun showsKidLineForKid() = runComposeUiTest {
        var closed = false
        setContent { GridironTheme(skin = Skin.Kid, dark = false) { TermSheet(td, onClose = { closed = true }) } }
        onNodeWithText(td.kid).assertExists()
        onNodeWithText(td.term).assertExists()
        onNodeWithText("Close").performClick()
        assertTrue(closed)
    }

    @Test fun showsFullLineForAdult() = runComposeUiTest {
        setContent { GridironTheme(skin = Skin.Adult, dark = true) { TermSheet(td, onClose = {}) } }
        onNodeWithText(td.full).assertExists()
    }
}
