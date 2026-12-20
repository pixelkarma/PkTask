package com.pixelkarma.pktask

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import kotlinx.coroutines.launch

private enum class ViewMode { Overview, Tasks, Projects }

@Composable
fun TaskScreen(board: Board, save: (Board) -> Unit, resolve: suspend (Uri) -> Document?, open: (Document) -> Unit) {
    var mode by rememberSaveable { mutableStateOf(ViewMode.Overview) }
    var query by rememberSaveable { mutableStateOf<String?>(null) }
    var settings by rememberSaveable { mutableStateOf(false) }
    var detailId by rememberSaveable { mutableStateOf<String?>(null) }
    var creatingTask by rememberSaveable { mutableStateOf(false) }
    var creatingProject by rememberSaveable { mutableStateOf(false) }
    var draft by rememberSaveable { mutableStateOf("") }
    var expanded by rememberSaveable { mutableStateOf(listOf<String>()) }
    var target by rememberSaveable { mutableStateOf<String?>(null) }
    val current by rememberUpdatedState(board)
    val scope = rememberCoroutineScope()
    val snack = remember { SnackbarHostState() }
    val scroll = rememberLazyListState()
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val id = target
        target = null
        if (uri != null) scope.launch {
            val file = resolve(uri)
            val project = current.entries.find { it.id == id }
            if (file != null && project != null) save(current.update(project.attach(file)))
            else snack.showSnackbar("Couldn’t link this file")
        }
    }

    fun finish(entry: Entry) {
        val before = current
        save(before.remove(entry))
        expanded = expanded - entry.id
        snack.currentSnackbarData?.dismiss()
        scope.launch {
            val result = snack.showSnackbar(
                if (entry.project) "Project finished" else "Task completed",
                "Undo", duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) save(current.restore(entry, before))
        }
    }

    fun dismissInput() {
        keyboard?.hide()
        focus.clearFocus()
        draft = ""
        creatingTask = false
        creatingProject = false
    }

    fun addTask() {
        if (!creatingTask || draft.isBlank()) return
        save(current.add(Entry(draft.trim())))
        dismissInput()
        scroll.requestScrollToItem(0)
    }

    val detail = board.activeEntries.find { it.id == detailId && it.project }
    fun leaveProject() {
        dismissInput()
        detailId = null
    }
    BackHandler(query != null) { query = null }
    BackHandler(creatingProject || creatingTask) { dismissInput() }
    BackHandler(detail != null) { leaveProject() }
    BackHandler(settings) { settings = false }
    val visible = board.activeEntries.filter { it.matches(query.orEmpty()) }
    val tasks = visible.filter { !it.project && mode != ViewMode.Projects }
    val projects = visible.filter { it.project && mode != ViewMode.Tasks }
    val colors = MaterialTheme.colorScheme
    Scaffold(Modifier.imePadding(), snackbarHost = { SnackbarHost(snack) }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().wrapContentWidth().widthIn(max = 720.dp)
            .padding(horizontal = 16.dp)) {
            if (settings) {
                SettingsPage(board, save) {
                    dismissInput()
                    settings = false
                    scroll.requestScrollToItem(0)
                }
                return@Column
            }
            if (creatingProject) {
                NewProjectPage(board, cancel = ::dismissInput) { name, category ->
                    val updated = current.createProject(name, category)
                    save(updated)
                    dismissInput()
                    val tasksBefore = updated.activeEntries.count { !it.project }
                    scroll.requestScrollToItem(if (mode == ViewMode.Overview && tasksBefore > 0) tasksBefore + 1 else 0)
                }
                return@Column
            }
            if (detail != null) {
                ProjectDetail(detail, board.activeCategory, back = ::leaveProject,
                    change = { save(current.update(it)) },
                    finish = {
                        leaveProject()
                        finish(detail)
                    },
                    attach = {
                        target = detail.id
                        picker.launch(arrayOf("*/*"))
                    }, open = open)
                return@Column
            }
            Row(Modifier.fillMaxWidth().heightIn(min = 68.dp), verticalAlignment = Alignment.CenterVertically) {
                if (query == null) {
                    ScrollableTabRow(
                        selectedTabIndex = board.categories.indexOfFirst { it.id == board.activeId },
                        modifier = Modifier.weight(1f), edgePadding = 0.dp,
                        containerColor = colors.background, contentColor = colors.primary, divider = {}
                    ) {
                        board.categories.forEach { category ->
                            Tab(selected = category.id == board.activeId, onClick = {
                                if (category.id != current.activeId) dismissInput()
                                save(current.copy(activeId = category.id))
                                scroll.requestScrollToItem(0)
                            }, unselectedContentColor = colors.onSurfaceVariant, text = {
                                Text(category.name, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                            })
                        }
                    }
                    IconButton({ dismissInput(); query = "" }) { Icon(Icons.Default.Search, "Search") }
                    IconButton({ dismissInput(); snack.currentSnackbarData?.dismiss(); settings = true }) { Icon(Icons.Default.Settings, "Settings") }
                } else {
                    val requester = remember { FocusRequester() }
                    OutlinedTextField(query.orEmpty(), { query = it }, Modifier.weight(1f).focusRequester(requester),
                        singleLine = true, placeholder = { Text("Search ${board.categories.first { it.id == board.activeId }.name}") })
                    LaunchedEffect(Unit) { requester.requestFocus() }
                    IconButton({ query = null }) { Icon(Icons.Default.Close, "Close search") }
                }
            }
            Row(Modifier.fillMaxWidth().background(colors.surfaceContainer, RoundedCornerShape(16.dp)).padding(4.dp)) {
                ViewMode.entries.forEach { tab ->
                    val active = tab == mode
                    Surface(onClick = {
                        if (mode != tab && creatingTask) dismissInput()
                        mode = tab
                        scope.launch { scroll.scrollToItem(0) }
                    }, modifier = Modifier.weight(1f).semantics { selected = active }, shape = RoundedCornerShape(12.dp),
                        color = if (active) colors.primary else colors.surfaceContainer,
                        contentColor = if (active) colors.onPrimary else colors.onSurface) {
                        Box(Modifier.heightIn(min = 44.dp), contentAlignment = Alignment.Center) {
                            Text(tab.name, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = scroll,
                contentPadding = PaddingValues(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (tasks.isEmpty() && projects.isEmpty()) item {
                    Column(Modifier.fillParentMaxWidth().padding(vertical = 40.dp),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.CheckCircle, null, Modifier.size(42.dp), tint = colors.primary)
                        Text(if (!query.isNullOrBlank()) "No matches" else when (mode) {
                            ViewMode.Overview -> "Nothing outstanding"
                            ViewMode.Tasks -> "No open tasks"
                            ViewMode.Projects -> "No open projects"
                        }, Modifier.padding(top = 10.dp), style = MaterialTheme.typography.titleMedium)
                    }
                }
                if (tasks.isNotEmpty()) item { Section("Quick tasks", tasks.size) }
                items(tasks, key = { it.id }) { task ->
                    var editing by rememberSaveable { mutableStateOf(false) }
                    Surface(shape = RoundedCornerShape(14.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(false, { finish(task) })
                            Text(task.title, Modifier.weight(1f).clickable { editing = true }.padding(14.dp))
                        }
                    }
                    if (editing) {
                        var category by rememberSaveable { mutableStateOf(task.categoryId) }
                        Editor("Edit task", task.title, { editing = false }, extra = {
                            CategoryPicker(board.categories, category) { category = it }
                        }) {
                            save(current.update(task.copy(title = it, categoryId = category)))
                        }
                    }
                }
                if (projects.isNotEmpty()) item { Section("Projects", projects.size) }
                items(projects, key = { it.id }) { project ->
                    val shown = project.id in expanded
                    ProjectCard(project, shown,
                        toggle = { expanded = if (shown) expanded - project.id else expanded + project.id },
                        change = { save(current.update(it)) },
                        showDetails = {
                            dismissInput()
                            detailId = project.id
                        })
                }
            }
            if (query == null) {
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!creatingTask) {
                        if (mode != ViewMode.Projects) Button({ creatingTask = true }, Modifier.weight(1f)) {
                            Icon(Icons.Default.Add, null)
                            Text("Task")
                        }
                        if (mode != ViewMode.Tasks) OutlinedButton({ creatingProject = true }, Modifier.weight(1f)) {
                            Icon(Icons.Default.Add, null)
                            Text("Project")
                        }
                    } else {
                        val requester = remember { FocusRequester() }
                        OutlinedTextField(draft, { draft = it }, Modifier.weight(1f).focusRequester(requester),
                            shape = RoundedCornerShape(16.dp), singleLine = true,
                            placeholder = { Text("Task name") },
                            trailingIcon = {
                                IconButton(::dismissInput) { Icon(Icons.Default.Close, "Cancel") }
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { addTask() }))
                        Button(::addTask, enabled = draft.isNotBlank()) { Text("Add") }
                        LaunchedEffect(Unit) {
                            requester.requestFocus()
                            keyboard?.show()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Section(label: String, count: Int) {
    Row(Modifier.padding(start = 4.dp, top = 10.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(count.toString(), Modifier.padding(start = 8.dp), color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun NewProjectPage(board: Board, cancel: () -> Unit, create: (String, String) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var categoryId by rememberSaveable { mutableStateOf(board.activeId) }
    var choosing by remember { mutableStateOf(false) }
    val selected = board.categories.first { it.id == categoryId }
    val requester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    fun submit() {
        if (name.isNotBlank()) create(name, categoryId)
    }
    Row(Modifier.fillMaxWidth().heightIn(min = 60.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(cancel) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Cancel") }
        Text("New project", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
        Button(::submit, enabled = name.isNotBlank()) { Text("Add") }
    }
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth().focusRequester(requester),
            label = { Text("Project name") }, singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submit() }))
        Box {
            OutlinedButton({
                keyboard?.hide()
                choosing = true
            }, Modifier.fillMaxWidth().heightIn(min = 56.dp), shape = RoundedCornerShape(12.dp)) {
                Text("Category", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(12.dp))
                Text(selected.name, Modifier.weight(1f))
                Icon(Icons.Default.ArrowDropDown, "Choose category")
            }
            DropdownMenu(choosing, { choosing = false }) {
                board.categories.forEach { category ->
                    DropdownMenuItem(text = { Text(category.name) },
                        leadingIcon = {
                            Box(Modifier.size(18.dp).background((category.color ?: board.primaryColor).dark,
                                CircleShape))
                        },
                        trailingIcon = {
                            if (category.id == categoryId) Icon(Icons.Default.Check, "Selected")
                        },
                        onClick = {
                            categoryId = category.id
                            choosing = false
                        })
                }
            }
        }
    }
    LaunchedEffect(Unit) {
        requester.requestFocus()
        keyboard?.show()
    }
}
