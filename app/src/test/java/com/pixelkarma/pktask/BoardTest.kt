package com.pixelkarma.pktask

import org.junit.Assert.*
import org.junit.Test

class BoardTest {
    private val task = Entry("Read")
    private val project = Entry("Trip", project = true, steps = listOf(Step("Pack"), Step("Book", true)),
        notes = "Meet at 4", files = listOf(Document("content://docs/1", "Ticket.pdf")))
    private val board = Board().add(task).add(project)

    @Test fun roundTrip() {
        assertEquals(board, Board.decode(board.encode()))
        assertEquals(Board(), Board.decode(Board().encode()))
    }

    @Test fun undoRestoresOnlyRemovedProject() {
        val newer = Entry("Read")
        val edited = task.copy(title = "Read book")
        val updated = board.remove(project).update(edited).add(newer)
        val restored = updated.restore(project, board)
        assertEquals(listOf(newer, project, edited), restored.entries)
        assertEquals(restored, restored.restore(project, board))
    }

    @Test fun completedTaskDoesNotPersist() {
        val copy = Board.decode(board.remove(task).encode())
        assertEquals(listOf(project), copy.entries)
    }

    @Test fun progressDoesNotFinishProject() {
        assertEquals(0f, project.copy(steps = emptyList()).progress)
        assertEquals(0.5f, project.progress)
        val done = project.copy(steps = project.steps.map { it.copy(done = true) })
        assertEquals(1f, done.progress)
        assertEquals(0, done.remaining)
        assertEquals(done, board.update(done).entries.first())
    }

    @Test fun searchIncludesProjectContents() {
        for (term in listOf("trip", " PACK ", "at 4", "ticket")) assertTrue(project.matches(term))
        assertFalse(project.matches("train"))
    }

    @Test fun sameFileCanBeLinkedOncePerProject() {
        assertEquals(project, project.attach(project.files.single()))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectBlankTitle() { board.add(Entry("  ")) }

    @Test fun repeatedStepEntryKeepsExistingProgressAndIgnoresWhitespace() {
        val updated = project.addStep("  Map route ").addStep("   ").addStep("Print tickets")
        assertEquals(project.steps + listOf(Step("Map route"), Step("Print tickets")), updated.steps)
        assertEquals(3, updated.remaining)
    }

    @Test fun expandingNotesAndStepEditsSurviveReload() {
        val notes = (1..30).joinToString("\n") { "Line $it" }
        val updated = project.copy(notes = notes).addStep("Check in")
        val stored = Board.decode(board.update(updated).encode())
        assertEquals(updated, stored.entries.first())
        assertEquals(project.files, stored.entries.first().files)
    }

    @Test fun legacyBoardDefaultsToPersonalWithoutLosingContent() {
        val old = Board.decode("""{"entries":[{"id":"p","title":"Trip","project":true,"notes":"Passport","steps":[],"files":[]}]}""")
        assertEquals("Passport", old.activeEntries.single().notes)
        assertTrue(old.copy(activeId = "work").activeEntries.isEmpty())
    }

    @Test fun overviewAndSearchStayInsideSelectedCategoryAfterReload() {
        val work = board.copy(activeId = "work").add(Entry("Invoice")).add(Entry("Meeting", true))
        val loaded = Board.decode(work.encode())
        assertEquals(listOf("Meeting", "Invoice"), loaded.activeEntries.map { it.title })
        assertFalse(loaded.activeEntries.any { it.matches("ticket") })
        val personal = loaded.copy(activeId = "personal")
        assertEquals(listOf(project, task), personal.activeEntries)
        assertFalse(personal.activeEntries.any { it.matches("invoice") })
    }

    @Test fun undoAfterSwitchingCategoriesRestoresToOriginalOnly() {
        val restored = board.remove(project).copy(activeId = "work").restore(project, board)
        assertTrue(restored.activeEntries.isEmpty())
        assertEquals(board.entries, restored.copy(activeId = "personal").activeEntries)
    }

    @Test fun renamePreservesMembershipAndExplicitRemovalMovesOnlyChosenGroup() {
        val home = board.addCategory(" Home ").add(Entry("Paint"))
        val renamed = home.editCategory(home.activeId, "House", null)
        assertEquals("Paint", renamed.activeEntries.single().title)
        assertFalse(renamed.validName(" HOUSE "))
        val moved = renamed.removeCategory(home.activeId, "work")
        assertEquals(listOf("Paint"), moved.activeEntries.map { it.title })
        assertEquals(board.entries, moved.copy(activeId = "personal").activeEntries)
    }

    @Test(expected = IllegalArgumentException::class)
    fun cannotRemoveLastCategory() {
        board.removeCategory("work", "personal").removeCategory("personal", "personal")
    }

    @Test fun deletingActiveCategoryRemovesOnlyItsContentsAfterReload() {
        val workProject = Entry("Work trip", project = true, files = project.files)
        val both = board.copy(activeId = "work").add(workProject).copy(activeId = "personal")
        val reloaded = Board.decode(both.deleteCategory("personal").encode())
        assertEquals(listOf("work"), reloaded.categories.map { it.id })
        assertEquals("work", reloaded.activeId)
        assertEquals(listOf(workProject.copy(categoryId = "work")), reloaded.entries)
        assertEquals(reloaded.entries, reloaded.activeEntries)
    }

    @Test fun deletingInactiveCategoryPreservesSelectionAndEntries() {
        val home = board.addCategory("Home").add(Entry("Paint")).copy(activeId = "personal")
        assertEquals(board, home.deleteCategory(home.categories.last().id))
    }

    @Test(expected = IllegalArgumentException::class)
    fun cannotDeleteLastCategoryAndContents() {
        board.deleteCategory("work").deleteCategory("personal")
    }

    @Test fun projectCreationSelectsDestinationAndEditsCannotMoveIt() {
        val work = board.createEntry("  Brief  ", "work", project = true)
        val created = work.activeEntries.single()
        assertEquals("Brief", created.title)
        assertTrue(created.project)
        val edited = work.update(created.copy(categoryId = "personal", notes = "Review"))
        assertEquals(created.copy(notes = "Review"), edited.activeEntries.single())
        assertEquals(board.entries, edited.copy(activeId = "personal").activeEntries)
    }

    @Test(expected = IllegalArgumentException::class)
    fun unknownProjectDestinationIsRejected() {
        board.createEntry("Brief", "missing", project = true)
    }

    @Test fun categoryThemesSurviveRenameReloadAndSwitching() {
        val custom = board.copy(primaryColor = PrimaryColor.Amber)
            .editCategory("work", "Office", PrimaryColor.Sky)
            .addCategory("Garden", PrimaryColor.Mint)
        val stored = Board.decode(custom.encode())
        assertEquals(PrimaryColor.Mint, stored.activeColor)
        assertEquals(PrimaryColor.Amber, stored.copy(activeId = "personal").activeColor)
        val work = stored.createEntry("Brief", "work", project = true)
        assertEquals(PrimaryColor.Sky, work.activeColor)
        assertEquals("Office", work.activeCategory.name)
        assertEquals(PrimaryColor.Amber, work.editCategory("work", "Work", null).activeColor)
    }

    @Test fun oldCategoriesInheritSavedGlobalColor() {
        val old = Board.decode("""{"categories":[{"id":"work","name":"Work"}],"activeId":"work","primaryColor":"Rose"}""")
        assertEquals(PrimaryColor.Rose, old.activeColor)
        assertEquals(PrimaryColor.Lavender, old.copy(primaryColor = PrimaryColor.Lavender).activeColor)
    }

    @Test fun newTaskGoesOnlyToChosenCategory() {
        val saved = board.createEntry("  Call client  ", "work", project = false)
        val loaded = Board.decode(saved.encode())
        assertEquals("work", loaded.activeId)
        val added = loaded.activeEntries.single()
        assertFalse(added.project)
        assertEquals("Call client", added.title)
        assertEquals(board.entries, loaded.copy(activeId = "personal").activeEntries)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectEmptyTaskOnCreation() {
        board.createEntry("   ", "work", project = false)
    }

    @Test fun categoryEditorAllowsColorOnlyChangeAndRejectsDuplicateName() {
        assertTrue(board.validName("Personal", "personal"))
        assertFalse(board.validName(" work ", "personal"))
        val changed = board.editCategory("personal", "Personal", PrimaryColor.Rose)
        assertEquals(PrimaryColor.Rose, changed.activeColor)
        assertEquals(board.entries, changed.entries)
    }
}
