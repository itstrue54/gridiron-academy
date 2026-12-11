package io.github.itstrue54.gridironacademy.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import io.github.itstrue54.gridironacademy.model.GlossaryEntry
import io.github.itstrue54.gridironacademy.ui.resources.Res
import io.github.itstrue54.gridironacademy.ui.resources.close
import io.github.itstrue54.gridironacademy.ui.theme.Gridiron
import io.github.itstrue54.gridironacademy.ui.theme.Voice
import org.jetbrains.compose.resources.stringResource

/**
 * One glossary term, opened from a drill's idea chip (recall design 5.1): the term and its
 * Kid line in the Kid voice, the full line otherwise.
 */
@Composable
fun TermSheet(entry: GlossaryEntry, onClose: () -> Unit) {
    val kid = Gridiron.skin.voice == Voice.KID
    val c = Gridiron.colors
    // Theme ink on the raised surface: Material's default accent fails 4.5:1 on white.
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = c.surfaceRaised,
        titleContentColor = c.ink,
        textContentColor = c.ink,
        title = { Text(entry.term, style = Gridiron.type.headline) },
        text = { Text(if (kid) entry.kid else entry.full, style = Gridiron.type.body) },
        confirmButton = {
            TextButton(onClick = onClose) { Text(stringResource(Res.string.close), style = Gridiron.type.answer, color = c.ink) }
        },
    )
}
