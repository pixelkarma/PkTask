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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp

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
    var adding by rememberSaveable { mutableStateOf(false) }
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    var removing by rememberSaveable { mutableStateOf<String?>(null) }
    var pickingColor by rememberSaveable { mutableStateOf(false) }
    val scroll = rememberScrollState()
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
                    pickingColor = true
                }.heightIn(min = 48.dp).padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text("Default color", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    Text(board.primaryColor.name, style = MaterialTheme.typography.bodyMedium)
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "All colors")
                }
                ColorSwatches(board.primaryColor) { save(board.copy(primaryColor = it)) }
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Categories", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            IconButton({ adding = true }) { Icon(Icons.Default.Add, "New category") }
        }
        board.categories.forEach { category ->
            key(category.id) {
                CategoryRow(board, category, edit = { editing = category.id }, remove = { removing = category.id })
            }
        }
    }

    if (adding || editing != null) {
        CategoryEditor(board, board.categories.find { it.id == editing },
            dismiss = { adding = false; editing = null }, save = save)
    }
    board.categories.find { it.id == removing }?.let { category ->
        AlertDialog(onDismissRequest = { removing = null },
            title = { Text("Remove ${category.name}?") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    RemovalOptions(board, category, cancel = { removing = null }) {
                        removing = null
                        save(it)
                    }
                }
            }, confirmButton = {})
    }
}

@Composable
private fun CategoryRow(board: Board, category: Category, edit: () -> Unit, remove: () -> Unit) {
    val count = board.entries.count { it.categoryId == category.id }
    val canRemove = board.categories.size > 1
    val swipe = rememberSwipeToDismissBoxState()
    LaunchedEffect(swipe.currentValue) {
        if (swipe.currentValue != SwipeToDismissBoxValue.Settled) {
            if (canRemove) remove()
            swipe.reset()
        }
    }
    val shape = RoundedCornerShape(16.dp)
    SwipeToDismissBox(state = swipe, enableDismissFromStartToEnd = canRemove,
        enableDismissFromEndToStart = canRemove,
        backgroundContent = {
            if (swipe.dismissDirection != SwipeToDismissBoxValue.Settled) {
                val start = swipe.dismissDirection == SwipeToDismissBoxValue.StartToEnd
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.error, shape).padding(horizontal = 20.dp),
                    contentAlignment = if (start) Alignment.CenterStart else Alignment.CenterEnd) {
                    Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.onError)
                }
            }
        }) {
        Surface(onClick = edit, shape = shape, modifier = Modifier.fillMaxWidth().semantics {
            if (canRemove) customActions = listOf(CustomAccessibilityAction("Remove ${category.name}") {
                remove()
                true
            })
        }) {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(18.dp).background((category.color ?: board.primaryColor).dark, CircleShape))
                Text(category.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Text(if (count == 1) "1 item" else "$count items", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun CategoryEditor(board: Board, category: Category?, dismiss: () -> Unit, save: (Board) -> Unit) {
    var draft by rememberSaveable { mutableStateOf(category?.name.orEmpty()) }
    var color by rememberSaveable { mutableStateOf(category?.color) }
    val valid = board.validName(draft, category?.id)
    val requester = remember { FocusRequester() }
    fun submit() {
        if (!valid) return
        save(if (category == null) board.addCategory(draft, color) else board.editCategory(category.id, draft, color))
        dismiss()
    }
    AlertDialog(onDismissRequest = dismiss,
        title = { Text(if (category == null) "New category" else "Edit category") },
        text = {
            LaunchedEffect(Unit) { requester.requestFocus() }
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(draft, { draft = it }, Modifier.fillMaxWidth().focusRequester(requester),
                    singleLine = true, label = { Text("Category name") }, isError = draft.isNotBlank() && !valid,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submit() }))
                if (draft.isNotBlank() && !valid) Text("This name is already in use.", color = MaterialTheme.colorScheme.error)
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Category color", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                    Text(color?.name ?: "Default")
                    if (color != null) IconButton({ color = null }) { Icon(Icons.Default.Close, "Use default color") }
                }
                ColorSwatches(color) { color = it }
            }
        },
        confirmButton = {
            Button(::submit, enabled = valid) { Text(if (category == null) "Add" else "Save") }
        },
        dismissButton = { TextButton(dismiss) { Text("Cancel") } })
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
