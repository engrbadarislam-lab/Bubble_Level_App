package com.lw.bubble.level.ui.records

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lw.bubble.level.R
import com.lw.bubble.level.ads.AdaptiveBannerAd
import com.lw.bubble.level.data.records.TaskEntity
import com.lw.bubble.level.ui.theme.LevelTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun formatDate(millis: Long): String =
    runCatching { SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(millis)) }
        .getOrDefault("")

@Composable
fun RecordsScreen(
    vm: RecordsViewModel,
    adsEnabled: Boolean,
    onBack: () -> Unit,
    onOpenNote: (Long) -> Unit,
) {
    val c = LevelTheme.colors
    var tab by remember { mutableStateOf(0) } // 0 = Notes, 1 = Tasks
    var showTaskInput by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(c.background).safeDrawingPadding()) {
      Box(Modifier.weight(1f).fillMaxWidth()) {
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            // Header
            Row(
                Modifier.fillMaxWidth().border(1.dp, c.outline, RoundedCornerShape(16.dp)).padding(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(48.dp).clickable(onClick = onBack), contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back), tint = c.textPrimary)
                }
                Text(stringResource(R.string.records), color = c.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(start = 12.dp))
            }

            Spacer(Modifier.height(16.dp))

            // Tabs
            Row(Modifier.fillMaxWidth()) {
                TabItem(stringResource(R.string.notes), selected = tab == 0, Modifier.weight(1f)) { tab = 0; showTaskInput = false }
                TabItem(stringResource(R.string.tasks), selected = tab == 1, Modifier.weight(1f)) { tab = 1 }
            }

            Spacer(Modifier.height(8.dp))

            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (tab == 0) NotesTab(vm, onOpenNote) else TasksTab(vm)
            }
        }

        // FAB
        Box(
            Modifier.align(Alignment.BottomEnd).padding(24.dp).size(64.dp)
                .background(c.accent, RoundedCornerShape(20.dp))
                .clickable {
                    if (tab == 0) onOpenNote(0L) else showTaskInput = true
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.add), tint = Color.Black,
                modifier = Modifier.size(32.dp))
        }

        // Inline task input panel
        if (showTaskInput) {
            TaskInputPanel(
                modifier = Modifier.align(Alignment.BottomCenter),
                onCancel = { showTaskInput = false },
                onSave = { text -> vm.addTask(text); showTaskInput = false },
            )
        }
      }

        AdaptiveBannerAd("ads_radarscreen_banner", modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun TabItem(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = LevelTheme.colors
    Column(modifier.clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = if (selected) c.accent else c.textMuted, fontSize = 20.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            modifier = Modifier.padding(vertical = 8.dp))
        Box(
            Modifier.fillMaxWidth(0.5f).height(3.dp)
                .background(if (selected) c.accent else Color.Transparent, RoundedCornerShape(2.dp))
        )
    }
}

@Composable
private fun EmptyState(text: String) {
    val c = LevelTheme.colors
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text, color = c.textPrimary, fontSize = 22.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun NotesTab(vm: RecordsViewModel, onOpenNote: (Long) -> Unit) {
    val c = LevelTheme.colors
    val notes by vm.notes.collectAsStateWithLifecycle()
    if (notes.isEmpty()) {
        EmptyState(stringResource(R.string.notes_empty))
        return
    }
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(notes, key = { it.id }) { note ->
            Column(
                Modifier.fillMaxWidth()
                    .background(c.surface, RoundedCornerShape(14.dp))
                    .border(1.dp, c.outline, RoundedCornerShape(14.dp))
                    .clickable { onOpenNote(note.id) }
                    .padding(16.dp),
            ) {
                Text(
                    note.title.ifBlank { stringResource(R.string.untitled) },
                    color = c.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                if (note.body.isNotBlank()) {
                    Text(note.body, color = c.textMuted, fontSize = 14.sp, maxLines = 2,
                        overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                }
                Text(formatDate(note.updatedAt), color = c.textMuted, fontSize = 12.sp,
                    modifier = Modifier.padding(top = 8.dp))
            }
        }
    }
}

@Composable
private fun TasksTab(vm: RecordsViewModel) {
    val c = LevelTheme.colors
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    if (tasks.isEmpty()) {
        EmptyState(stringResource(R.string.tasks_empty))
        return
    }
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(tasks, key = { it.id }) { task ->
            TaskRow(task, onToggle = { vm.toggleTask(task) }, onDelete = { vm.deleteTask(task) })
        }
    }
}

@Composable
private fun TaskRow(task: TaskEntity, onToggle: () -> Unit, onDelete: () -> Unit) {
    val c = LevelTheme.colors
    Row(
        Modifier.fillMaxWidth()
            .background(c.surface, RoundedCornerShape(12.dp))
            .border(1.dp, c.outline, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(32.dp).clickable(onClick = onToggle), contentAlignment = Alignment.Center) {
            Icon(
                if (task.done) Icons.Filled.CheckCircle else Icons.Outlined.Circle,
                contentDescription = "Toggle",
                tint = if (task.done) c.accent else c.textMuted,
            )
        }
        Text(
            task.content,
            color = if (task.done) c.textMuted else c.textPrimary,
            fontSize = 17.sp,
            modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
        )
        Box(Modifier.size(32.dp).clickable(onClick = onDelete), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.DeleteOutline, contentDescription = stringResource(R.string.delete), tint = c.textMuted)
        }
    }
}

@Composable
private fun TaskInputPanel(modifier: Modifier = Modifier, onCancel: () -> Unit, onSave: (String) -> Unit) {
    val c = LevelTheme.colors
    var text by remember { mutableStateOf("") }
    Column(
        modifier.fillMaxWidth()
            .background(c.surfaceHi, RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            .padding(16.dp),
    ) {
        TextField(
            value = text,
            onValueChange = { text = it },
            placeholder = { Text(stringResource(R.string.task_content_hint), color = c.textMuted) },
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedIndicatorColor = c.accent,
                unfocusedIndicatorColor = c.outline,
                cursorColor = c.accent,
                focusedTextColor = c.textPrimary,
                unfocusedTextColor = c.textPrimary,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).clickable(onClick = onCancel), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cancel), tint = c.textPrimary)
            }
            Spacer(Modifier.weight(1f))
            Box(
                Modifier.background(c.accent, RoundedCornerShape(14.dp))
                    .clickable { onSave(text) }
                    .padding(horizontal = 40.dp, vertical = 14.dp),
            ) {
                Text(stringResource(R.string.save), color = Color.Black, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
