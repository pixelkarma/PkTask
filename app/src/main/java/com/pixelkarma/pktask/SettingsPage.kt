package com.pixelkarma.pktask

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@Composable
fun CategoryPicker(categories: List<Category>, selected: String?, choose: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        categories.forEach { category ->
            FilterChip(selected == category.id, { choose(category.id) }, label = { Text(category.name) })
        }
    }
}

@Composable
fun SettingsPage(board: Board, save: (Board) -> Unit, back: () -> Unit) {
    var draft by rememberSaveable { mutableStateOf("") }
    var categoryColor by rememberSaveable { mutableStateOf<PrimaryColor?>(null) }
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    var removing by rememberSaveable { mutableStateOf<String?>(null) }
    val focus = LocalFocusManager.current
    fun reset() {
        focus.clearFocus()
        draft = ""
        categoryColor = null
        editing = null
        removing = null
    }
    fun submit() {
        if (!board.validName(draft, editing)) return
        save(editing?.let { board.editCategory(it, draft, categoryColor) } ?: board.addCategory(draft, categoryColor))
        reset()
    }

    var pickingColor by rememberSaveable { mutableStateOf(false) }
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    if (pickingColor) {
        PrimaryColorPage(board.primaryColor, { save(board.copy(primaryColor = it)) }) { pickingColor = false }
        return
    }
    Row(Modifier.fillMaxWidth().heightIn(min = 60.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
        Text("Settings", style = MaterialTheme.typography.titleLarge)
    }
    Column(Modifier.fillMaxWidth().verticalScroll(scroll).padding(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(shape = RoundedCornerShape(16.dp)) {
            Column {
                Row(Modifier.fillMaxWidth().clickable {
                    focus.clearFocus()
                    pickingColor = true
                }.heightIn(min = 48.dp).padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text("Default color", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    Text(board.primaryColor.name, style = MaterialTheme.typography.bodyMedium)
                    Icon(Icons.Default.KeyboardArrowRight, "All colors")
                }
                ColorSwatches(board.primaryColor) { save(board.copy(primaryColor = it)) }
            }
        }
        Text("Categories", style = MaterialTheme.typography.titleMedium)
        Text("Each tab has its own overview, tasks and projects.", style = MaterialTheme.typography.bodyMedium)
        val duplicate = draft.isNotBlank() && !board.validName(draft, editing)
        OutlinedTextField(draft, { draft = it }, Modifier.fillMaxWidth(), singleLine = true,
            label = { Text(if (editing == null) "New category" else "Edit category") },
            isError = duplicate, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submit() }))
        if (duplicate) Text("This name is already in use.", color = MaterialTheme.colorScheme.error)
        Surface(shape = RoundedCornerShape(16.dp)) {
            Column {
                Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp).heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text("Category color", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    Text(categoryColor?.name ?: "Default", style = MaterialTheme.typography.bodyMedium)
                    if (categoryColor != null) {
                        IconButton({ categoryColor = null }) { Icon(Icons.Default.Close, "Use default color") }
                    }
                }
                ColorSwatches(categoryColor) { categoryColor = it }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            if (editing != null) TextButton({ reset() }) { Text("Cancel") }
            Button(::submit, enabled = board.validName(draft, editing)) {
                Text(if (editing == null) "Add category" else "Save changes")
            }
        }
        board.categories.forEach { category ->
            val count = board.entries.count { it.categoryId == category.id }
            Surface(shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.fillMaxWidth().padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.padding(end = 10.dp).size(18.dp)
                            .background((category.color ?: board.primaryColor).dark, CircleShape))
                        Column(Modifier.weight(1f)) {
                            Text(category.name, style = MaterialTheme.typography.titleMedium)
                            Text(if (count == 1) "1 item" else "$count items", style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton({
                            reset()
                            editing = category.id
                            draft = category.name
                            categoryColor = category.color
                            scope.launch { scroll.animateScrollTo(0) }
                        }) { Icon(Icons.Default.Edit, "Edit ${category.name}") }
                        IconButton({
                            reset()
                            removing = category.id
                        }, enabled = board.categories.size > 1) {
                            Icon(Icons.Default.Delete, "Remove ${category.name}")
                        }
                    }
                    if (removing == category.id) {
                        RemovalOptions(board, category, cancel = { reset() }) {
                            save(it)
                            reset()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RemovalOptions(board: Board, category: Category, cancel: () -> Unit, save: (Board) -> Unit) {
    val items = board.entries.filter { it.categoryId == category.id }
    val others = board.categories.filterNot { it.id == category.id }
    var destination by rememberSaveable(category.id) { mutableStateOf<String?>(null) }
    var confirming by rememberSaveable(category.id) { mutableStateOf(false) }
    val error = MaterialTheme.colorScheme.error

    HorizontalDivider(Modifier.padding(vertical = 8.dp))
    when {
        items.isEmpty() -> {
            Text("Remove this empty category?")
            TextButton({ save(board.deleteCategory(category.id)) }) { Text("Remove", color = error) }
        }
        confirming -> {
            val projects = items.count { it.project }
            val tasks = items.size - projects
            val links = items.sumOf { it.files.size }
            Text("Delete “${category.name}” permanently?", style = MaterialTheme.typography.titleMedium)
            Text(buildList {
                if (tasks > 0) add(if (tasks == 1) "1 task" else "$tasks tasks")
                if (projects > 0) add(if (projects == 1) "1 project" else "$projects projects")
                if (links > 0) add(if (links == 1) "1 file link" else "$links file links")
            }.joinToString(" · "), Modifier.padding(vertical = 8.dp))
            Text("All items, steps and notes in this category will be deleted. This cannot be undone.")
            if (links > 0) Text("Original files will stay in their current locations.", Modifier.padding(top = 8.dp))
            Button({ save(board.deleteCategory(category.id)) }, Modifier.fillMaxWidth().padding(top = 12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = error, contentColor = MaterialTheme.colorScheme.onError)) {
                Text("Delete permanently")
            }
        }
        else -> {
            Text("Move all items to another category or delete them with this category.")
            CategoryPicker(others, destination) { destination = it }
            Button({ destination?.let { save(board.removeCategory(category.id, it)) } },
                Modifier.fillMaxWidth(), enabled = destination != null) {
                Text("Move items and remove category")
            }
            TextButton({ confirming = true }, Modifier.fillMaxWidth()) {
                Text("Delete category and contents", color = error)
            }
        }
    }
    TextButton(cancel, Modifier.fillMaxWidth()) { Text("Cancel") }
}

@Composable
private fun ColorSwatches(selected: PrimaryColor?, choose: (PrimaryColor) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth().padding(bottom = 8.dp).selectableGroup()) {
        val columns = if (maxWidth >= 288.dp) 6 else 3
        Column {
            PrimaryColor.entries.chunked(columns).forEach { options ->
                Row(Modifier.fillMaxWidth()) {
                    options.forEach { option ->
                        val active = selected == option
                        Box(Modifier.weight(1f).height(48.dp)
                            .semantics { contentDescription = option.name }
                            .selectable(active, role = Role.RadioButton) { choose(option) },
                            contentAlignment = Alignment.Center) {
                            val ring = if (active) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                else Modifier
                            Box(Modifier.size(44.dp).then(ring).padding(5.dp).background(option.dark, CircleShape),
                                contentAlignment = Alignment.Center) {
                                if (active) Icon(Icons.Default.Check, null, tint = Color.Black)
                            }
                        }
                    }
                }
            }
        }
    }
}
