package com.pixelkarma.pktask

import com.google.gson.Gson
import java.util.UUID

data class Step(val title: String, val done: Boolean = false)
data class Document(val uri: String, val name: String)

data class Category(val id: String, val name: String, val color: PrimaryColor? = null)
private const val PERSONAL = "personal"

// Keep no-arg defaults so Gson loads pre-category boards into Personal.
data class Entry(
    val title: String = "",
    val project: Boolean = false,
    val id: String = UUID.randomUUID().toString(),
    val steps: List<Step> = emptyList(),
    val notes: String = "",
    val files: List<Document> = emptyList(),
    val categoryId: String = PERSONAL
) {
    val remaining get() = steps.count { !it.done }
    val progress get() = if (steps.isEmpty()) 0f else 1f - remaining.toFloat() / steps.size

    fun matches(query: String): Boolean {
        fun String.hit() = contains(query.trim(), ignoreCase = true)
        return title.hit() || notes.hit() || steps.any { it.title.hit() } || files.any { it.name.hit() }
    }

    fun addStep(text: String): Entry {
        if (text.isBlank()) return this
        return copy(steps = steps + Step(text.trim()))
    }

    fun attach(file: Document) = copy(files = (files + file).distinctBy { it.uri })
}

data class Board(
    val entries: List<Entry> = emptyList(),
    val categories: List<Category> = listOf(Category(PERSONAL, "Personal"), Category("work", "Work")),
    val activeId: String = PERSONAL,
    val primaryColor: PrimaryColor = PrimaryColor.Mint
) {
    val activeCategory get() = categories.first { it.id == activeId }
    val activeColor get() = activeCategory.color ?: primaryColor
    val activeEntries get() = entries.filter { it.categoryId == activeId }

    fun validName(name: String, except: String? = null) = name.isNotBlank() &&
        categories.none { it.id != except && it.name.equals(name.trim(), ignoreCase = true) }

    fun addCategory(name: String, color: PrimaryColor? = null): Board {
        require(validName(name))
        val category = Category(UUID.randomUUID().toString(), name.trim(), color)
        return copy(categories = categories + category, activeId = category.id)
    }

    fun editCategory(id: String, name: String, color: PrimaryColor?): Board {
        require(validName(name, id))
        return copy(categories = categories.map { if (it.id == id) it.copy(name = name.trim(), color = color) else it })
    }

    fun removeCategory(id: String, destination: String): Board {
        require(id != destination && categories.any { it.id == destination })
        return copy(
            categories = categories.filterNot { it.id == id },
            activeId = if (activeId == id) destination else activeId,
            entries = entries.map { if (it.categoryId == id) it.copy(categoryId = destination) else it }
        )
    }

    fun deleteCategory(id: String): Board {
        require(categories.size > 1 && categories.any { it.id == id })
        val remaining = categories.filterNot { it.id == id }
        return copy(
            categories = remaining,
            activeId = if (activeId == id) remaining.first().id else activeId,
            entries = entries.filterNot { it.categoryId == id }
        )
    }

    fun add(entry: Entry): Board {
        require(entry.title.isNotBlank())
        return copy(entries = listOf(entry.copy(categoryId = activeId)) + entries)
    }

    fun createEntry(title: String, categoryId: String, project: Boolean): Board {
        require(categories.any { it.id == categoryId })
        return copy(activeId = categoryId).add(Entry(title.trim(), project = project))
    }

    fun update(entry: Entry) = copy(entries = entries.map { existing ->
        when {
            existing.id != entry.id -> existing
            existing.project -> entry.copy(categoryId = existing.categoryId)
            else -> entry
        }
    })

    fun remove(entry: Entry) = copy(entries = entries.filterNot { it.id == entry.id })

    // Restore relative to the next surviving row, preserving edits made during Undo.
    fun restore(entry: Entry, before: Board): Board {
        if (entries.any { it.id == entry.id }) return this
        if (categories.none { it.id == entry.categoryId }) return this
        val following = before.entries.dropWhile { it.id != entry.id }.drop(1).map { it.id }.toSet()
        val position = entries.indexOfFirst { it.id in following }
        return copy(entries = entries.toMutableList().apply {
            add(if (position < 0) size else position, entry)
        })
    }

    fun encode(): String = gson.toJson(this)

    companion object {
        private val gson = Gson()
        fun decode(json: String): Board = gson.fromJson(json, Board::class.java)
    }
}
