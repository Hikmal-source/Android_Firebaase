package com.hikmal.todoapp.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.firebase.auth.FirebaseAuth
import com.hikmal.todoapp.model.Todo
import com.hikmal.todoapp.viewmodel.AuthViewModel
import com.hikmal.todoapp.viewmodel.TodoViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodoListScreen(
    todoViewModel: TodoViewModel = viewModel(),
    authViewModel: AuthViewModel = viewModel(),
    onLogout: () -> Unit
) {
    // Mengambil data todo dari ViewModel (real-time)
    val todos by todoViewModel.todos.collectAsState()

    // Mengambil pesan operasi (error/sukses)
    val opState by todoViewModel.opState.collectAsState()

    // Mendapatkan email user yang sedang login
    val userEmail = FirebaseAuth.getInstance().currentUser?.email ?: ""

    // State lokal untuk input todo baru
    var newTitle by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf("medium") }

    // State untuk dialog edit dan hapus
    var editTodo by remember { mutableStateOf<Todo?>(null) }
    var deleteTodo by remember { mutableStateOf<Todo?>(null) }

    // Snackbar untuk menampilkan pesan
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // Efek samping ketika pesan operasi berubah
    LaunchedEffect(opState) {
        opState?.let { message ->
            scope.launch {
                snackbarHostState.showSnackbar(message)
                todoViewModel.clearOpState()
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            // TopAppBar dengan judul dan tombol logout
            TopAppBar(
                title = { Text("Todo List - $userEmail") },
                actions = {
                    IconButton(onClick = {
                        authViewModel.logout()
                        onLogout()
                    }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "Logout"
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            // Tombol floating action button untuk refresh (opsional)
            FloatingActionButton(onClick = { /* Refresh tidak diperlukan karena real-time */ }) {
                Icon(Icons.Default.Refresh, contentDescription = "Refresh")
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Card untuk menambah todo baru
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // Input judul todo
                    OutlinedTextField(
                        value = newTitle,
                        onValueChange = { newTitle = it },
                        label = { Text("Todo baru...") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Prioritas",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Start,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf("low", "medium", "high").forEach { p ->
                            FilterChip(
                                selected = priority == p,
                                onClick = { priority = p },
                                label = { Text(p.uppercase()) },
                                modifier = Modifier.padding(end = 8.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            todoViewModel.createTodo(newTitle, priority)
                            newTitle = "" // Reset input
                        },
                        enabled = newTitle.isNotBlank(),
                        modifier = Modifier.fillMaxWidth() // Menjadi tombol melebar penuh agar rapi
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Tambah")
                    }
                }
            }

            // Informasi jumlah todo
            Text(
                text = "${todos.size} todo (${todos.count { it.done }} selesai)",
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = 16.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Daftar todo (real-time update)
            if (todos.isEmpty()) {
                // Tampilkan pesan jika tidak ada todo
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Belum ada todo. Tambahkan yang pertama!")
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(todos, key = { it.id }) { todo ->
                        TodoItem(
                            todo = todo,
                            onToggle = { todoViewModel.toggleDone(todo.id, todo.done) },
                            onEdit = { editTodo = todo },
                            onDelete = { deleteTodo = todo }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(80.dp)) }
                }
            }
        }
    }

    // Dialog edit todo
    editTodo?.let { todo ->
        var editTitle by remember(todo.id) { mutableStateOf(todo.title) }

        AlertDialog(
            onDismissRequest = { editTodo = null },
            title = { Text("Edit Todo") },
            text = {
                OutlinedTextField(
                    value = editTitle,
                    onValueChange = { editTitle = it },
                    label = { Text("Judul") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        todoViewModel.updateTitle(todo.id, editTitle)
                        editTodo = null
                    },
                    enabled = editTitle.isNotBlank()
                ) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                TextButton(onClick = { editTodo = null }) {
                    Text("Batal")
                }
            }
        )
    }

    // Dialog konfirmasi hapus todo
    deleteTodo?.let { todo ->
        AlertDialog(
            onDismissRequest = { deleteTodo = null },
            title = { Text("Hapus Todo?") },
            text = { Text("'${todo.title}' akan dihapus permanen.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        todoViewModel.deleteTodo(todo.id)
                        deleteTodo = null
                    }
                ) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTodo = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

/**
 * Komponen untuk menampilkan satu item todo
 *
 * @param todo Data todo yang akan ditampilkan
 * @param onToggle Callback ketika checkbox diklik
 * @param onEdit Callback ketika tombol edit diklik
 * @param onDelete Callback ketika tombol hapus diklik
 */
@Composable
fun TodoItem(
    todo: Todo,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    // Warna berdasarkan prioritas
    val priorityColor = when (todo.priority) {
        "high" -> MaterialTheme.colorScheme.error
        "medium" -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Checkbox untuk toggle status selesai
            Checkbox(
                checked = todo.done,
                onCheckedChange = { onToggle() }
            )

            Spacer(modifier = Modifier.width(8.dp))

            // Informasi todo
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = todo.title,
                    style = MaterialTheme.typography.bodyLarge,
                    textDecoration = if (todo.done) TextDecoration.LineThrough else null,
                    color = if (todo.done) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = todo.priority.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = priorityColor
                )
            }

            // Tombol edit
            IconButton(onClick = onEdit) {
                Icon(Icons.Default.Edit, contentDescription = "Edit")
            }

            // Tombol hapus
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Hapus",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun TodoItemPreview() {
    MaterialTheme {
        TodoItem(
            todo = Todo(
                id = "1",
                title = "Belajar Firebase Security Rules",
                done = false,
                priority = "high"
            ),
            onToggle = {},
            onEdit = {},
            onDelete = {}
        )
    }
}