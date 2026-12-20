package com.pixelkarma.pktask

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextDecoration

import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.ui.text.style.TextOverflow

@Composable
fun ProjectCard(
    entry: Entry, expanded: Boolean, toggle: () -> Unit, change: (Entry) -> Unit,
    showDetails: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
        Column {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).clickable(onClickLabel = "Open project", onClick = showDetails).padding(16.dp)) {
                    Text(entry.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Progress(entry)
                    val summary = buildList {
                        if (entry.steps.isNotEmpty()) add("${entry.remaining} left")
                        if (entry.notes.isNotEmpty()) add("Notes")
                        if (entry.files.isNotEmpty()) add(if (entry.files.size == 1) "1 file" else "${entry.files.size} files")
                    }
                    if (summary.isNotEmpty()) Text(summary.joinToString("  ·  "),
                        style = MaterialTheme.typography.bodySmall, color = colors.primary)
                }
                IconButton(toggle) {
                    Icon(if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        if (expanded) "Collapse" else "Expand")
                }
            }
            if (expanded) {
                HorizontalDivider(color = colors.surfaceContainer)
                Checklist(entry, change)
                if (entry.notes.isNotBlank()) {
                    Text(entry.notes, Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        maxLines = 3, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
                }
                TextButton(showDetails, Modifier.padding(horizontal = 6.dp)) { Text("Open project") }
            }
        }
    }
}

@Composable
private fun Progress(entry: Entry) {
    if (entry.steps.isNotEmpty()) {
        LinearProgressIndicator(progress = { entry.progress },
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
            trackColor = MaterialTheme.colorScheme.surfaceContainer)
    }
}

@Composable
private fun Checklist(entry: Entry, change: (Entry) -> Unit, edit: ((Int) -> Unit)? = null) {
    entry.steps.forEachIndexed { index, step ->
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Checkbox(step.done, { done ->
                change(entry.copy(steps = entry.steps.toMutableList().apply {
                    this[index] = step.copy(done = done)
                }))
            })
            val action = if (edit == null) Modifier else Modifier.clickable { edit(index) }
            Text(step.title, Modifier.weight(1f).then(action).padding(vertical = 12.dp, horizontal = 4.dp),
                textDecoration = if (step.done) TextDecoration.LineThrough else null,
                color = if (step.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
            if (edit != null) IconButton({ edit(index) }) {
                Icon(Icons.Default.Edit, "Edit ${step.title}", Modifier.size(18.dp))
            }
        }
    }
}

@Composable
fun ProjectDetail(
    entry: Entry, category: Category, back: () -> Unit, change: (Entry) -> Unit, finish: () -> Unit,
    attach: () -> Unit, open: (Document) -> Unit
) {
    var menu by remember { mutableStateOf(false) }
    var renaming by rememberSaveable { mutableStateOf(false) }
    var finishing by rememberSaveable { mutableStateOf(false) }
    var editing by rememberSaveable { mutableStateOf<Int?>(null) }
    var stepDraft by rememberSaveable { mutableStateOf("") }
    val stepFocus = remember { FocusRequester() }
    val stepPosition = remember { BringIntoViewRequester() }
    var revealStep by remember { mutableStateOf(false) }
    LaunchedEffect(revealStep) {
        if (revealStep) {
            withFrameNanos { }
            stepPosition.bringIntoView()
            revealStep = false
        }
    }
    fun addStep() {
        if (stepDraft.isBlank()) return
        change(entry.addStep(stepDraft))
        stepDraft = ""
        stepFocus.requestFocus()
        revealStep = true
    }

    Row(Modifier.fillMaxWidth().heightIn(min = 60.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
        Text(category.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Box {
            IconButton({ menu = true }) { Icon(Icons.Default.MoreVert, "Project options") }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(text = { Text("Rename") }, onClick = {
                    menu = false
                    renaming = true
                })
                DropdownMenuItem(text = { Text("Finish project") }, onClick = {
                    menu = false
                    finishing = true
                })
            }
        }
    }
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(entry.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Surface(shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(vertical = 14.dp)) {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    Text(if (entry.steps.isEmpty()) "Steps" else "Steps · ${entry.remaining} left",
                        style = MaterialTheme.typography.titleMedium)
                    Progress(entry)
                }
                Checklist(entry, change) { editing = it }
                OutlinedTextField(stepDraft, { stepDraft = it },
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(top = 8.dp).focusRequester(stepFocus)
                        .bringIntoViewRequester(stepPosition),
                    singleLine = true, placeholder = { Text("Add a step") },
                    trailingIcon = {
                        IconButton(::addStep, enabled = stepDraft.isNotBlank()) { Icon(Icons.Default.Add, "Add step") }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { addStep() }))
            }
        }
        OutlinedTextField(entry.notes, { change(entry.copy(notes = it)) }, Modifier.fillMaxWidth(),
            label = { Text("Notes") }, placeholder = { Text("Add a note…") }, minLines = 3,
            shape = RoundedCornerShape(16.dp))
        Surface(shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Files", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    TextButton(attach) { Icon(Icons.Default.Add, null); Text("Link file") }
                }
                if (entry.files.isEmpty()) Text("No linked files", Modifier.padding(bottom = 8.dp),
                    style = MaterialTheme.typography.bodyMedium)
                entry.files.forEach { file ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(file.name, Modifier.weight(1f).clickable { open(file) }.padding(vertical = 14.dp),
                            color = MaterialTheme.colorScheme.primary, textDecoration = TextDecoration.Underline)
                        IconButton({ change(entry.copy(files = entry.files - file)) }) {
                            Icon(Icons.Default.Close, "Unlink ${file.name}")
                        }
                    }
                }
            }
        }
    }
    if (finishing) AlertDialog(onDismissRequest = { finishing = false }, title = { Text("Finish project?") },
        text = { Text("This removes the project, including its checklist and notes. Linked files stay in their original locations.") },
        confirmButton = { Button(finish) { Text("Finish") } },
        dismissButton = { TextButton({ finishing = false }) { Text("Cancel") } })
    if (renaming) Editor("Rename project", entry.title, { renaming = false }) { change(entry.copy(title = it)) }
    editing?.let { index ->
        val step = entry.steps[index]
        Editor("Edit step", step.title, { editing = null }, remove = {
            change(entry.copy(steps = entry.steps.toMutableList().apply { removeAt(index) }))
        }) { title ->
            change(entry.copy(steps = entry.steps.toMutableList().apply { this[index] = step.copy(title = title) }))
        }
    }
}

@Composable
fun Editor(label: String, initial: String, close: () -> Unit,
           extra: @Composable () -> Unit = {}, remove: (() -> Unit)? = null, save: (String) -> Unit) {
    var value by rememberSaveable { mutableStateOf(initial) }
    val valid = value.isNotBlank()
    fun submit() {
        if (valid) {
            save(value.trim())
            close()
        }
    }
    AlertDialog(onDismissRequest = close, title = { Text(label) },
        text = {
            Column {
                val focus = remember { FocusRequester() }
                LaunchedEffect(Unit) { focus.requestFocus() }
                OutlinedTextField(value, { value = it }, Modifier.fillMaxWidth().focusRequester(focus),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submit() }))
                extra()
                if (remove != null) TextButton({ remove(); close() }) { Text("Remove step", color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = { Button(::submit, enabled = valid) { Text("Save") } },
        dismissButton = { TextButton(close) { Text("Cancel") } })
}
