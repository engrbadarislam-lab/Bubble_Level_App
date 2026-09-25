package com.lw.bubble.level.ui.records

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lw.bubble.level.R
import com.lw.bubble.level.ui.theme.LevelTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NoteEditorScreen(
    vm: NoteEditorViewModel,
    onDone: () -> Unit,
) {
    val c = LevelTheme.colors
    val note by vm.note.collectAsStateWithLifecycle()

    val dateText = remember(note.updatedAt) {
        runCatching { SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(note.updatedAt)) }
            .getOrDefault("")
    }

    Column(Modifier.fillMaxSize().background(c.background).safeDrawingPadding().padding(16.dp)) {
        // Top bar: save (check) + delete
        Row(
            Modifier.fillMaxWidth().border(1.dp, c.outline, RoundedCornerShape(16.dp)).padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(48.dp).clickable { vm.save(); onDone() },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Filled.Check, contentDescription = stringResource(R.string.save), tint = c.textPrimary) }

            Box(Modifier.weight(1f))

            Box(
                Modifier.size(48.dp).clickable { vm.delete(); onDone() },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Filled.DeleteOutline, contentDescription = stringResource(R.string.delete), tint = c.textPrimary) }
        }

        // Title
        TextField(
            value = note.title,
            onValueChange = vm::onTitleChange,
            placeholder = { Text(stringResource(R.string.note_title_hint), color = c.textMuted, fontSize = 22.sp) },
            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 22.sp, fontWeight = FontWeight.SemiBold),
            colors = fieldColors(c.accent, c.outline, c.textPrimary),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        )

        Text(
            dateText, color = c.textMuted, fontSize = 13.sp,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp, end = 4.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.End,
        )

        // Body
        TextField(
            value = note.body,
            onValueChange = vm::onBodyChange,
            placeholder = { Text(stringResource(R.string.note_body_hint), color = c.textMuted, fontSize = 18.sp) },
            colors = fieldColors(Color.Transparent, Color.Transparent, c.textPrimary),
            modifier = Modifier.fillMaxSize().padding(top = 4.dp),
        )
    }
}

@Composable
private fun fieldColors(focused: Color, unfocused: Color, text: Color) =
    TextFieldDefaults.colors(
        focusedContainerColor = Color.Transparent,
        unfocusedContainerColor = Color.Transparent,
        focusedIndicatorColor = focused,
        unfocusedIndicatorColor = unfocused,
        cursorColor = text,
        focusedTextColor = text,
        unfocusedTextColor = text,
    )
