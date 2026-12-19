package com.pixelkarma.pktask

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.lifecycleScope
import androidx.core.content.edit
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val prefs = getSharedPreferences("tasks", MODE_PRIVATE)
        val initial = prefs.getString("board", null)?.let(Board::decode) ?: Board()
        // Keep grants through the Undo window. Reclaim orphaned grants on the next launch.
        lifecycleScope.launch(Dispatchers.IO) {
            val used = initial.entries.flatMap { it.files }.map { it.uri }.toSet()
            contentResolver.persistedUriPermissions.filter { it.uri.toString() !in used }.forEach {
                runCatching { contentResolver.releasePersistableUriPermission(it.uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            }
        }
        setContent {
            var board by remember { mutableStateOf(initial) }
            val night = isSystemInDarkTheme()
            val colors = remember(board.primaryColor, night) { board.primaryColor.scheme(night) }
            MaterialTheme(colorScheme = colors) {
                TaskScreen(board, save = {
                    prefs.edit { putString("board", it.encode()) }
                    board = it
                }, resolve = ::resolve, open = ::open)
            }
        }
    }

    private suspend fun resolve(uri: Uri): Document? = withContext(Dispatchers.IO) {
        runCatching {
            val name = contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { if (it.moveToFirst()) it.getString(0) else null }
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            Document(uri.toString(), name ?: "Document")
        }.getOrNull()
    }

    private fun open(file: Document) {
        runCatching {
            val uri = file.uri.toUri()
            startActivity(Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, contentResolver.getType(uri) ?: "*/*")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            })
        }.onFailure {
            Toast.makeText(this, "File unavailable or no app can open it", Toast.LENGTH_LONG).show()
        }
    }
}
