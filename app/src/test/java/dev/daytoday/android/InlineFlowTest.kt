package dev.daytoday.android

import dev.daytoday.android.engine.inlineAccessoryHint
import dev.daytoday.android.engine.inlineSentenceCopy
import dev.daytoday.android.engine.inlineTodoItems
import dev.daytoday.android.engine.todoStats
import dev.daytoday.android.model.DayEntry
import dev.daytoday.android.model.DayItem
import dev.daytoday.android.model.InlineFlowState
import dev.daytoday.android.model.InlineUiMode
import dev.daytoday.android.model.ItemKind
import dev.daytoday.android.model.TodoGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InlineFlowTest {
    private val day = DayEntry(
        date = "2026-12-18",
        items = listOf(
            DayItem(id = "a", text = "write the deck", glyph = "document", kind = ItemKind.INTENTION, done = false),
            DayItem(id = "b", text = "call the dentist", glyph = "tooth", kind = ItemKind.REMEMBER),
        ),
    )

    @Test fun persistedItemsMapToStructuredGroupsAndStatsIgnoreDrafts() {
        val items = day.inlineTodoItems()
        assertEquals(listOf("write the deck", "call the dentist"), items.map { it.text })
        assertEquals(listOf(TodoGroup.NORMAL, TodoGroup.REMINDER), items.map { it.group })
        assertEquals(0 to 1, todoStats(items))

        var state = InlineFlowState().beginTodo().editDraft("buy oat milk")
        assertEquals("buy oat milk", state.draftTodo)
        // The draft is still only UI state; the mapped todo list and its stats are unchanged.
        assertEquals(0 to 1, todoStats(day.inlineTodoItems()))
        assertEquals(InlineUiMode.EDITING_TODO, state.mode)

        val commit = state.onReturn()
        assertEquals("buy oat milk", commit.addedTodo)
        assertEquals("", commit.state.draftTodo)
        assertEquals(InlineUiMode.EDITING_TODO, commit.state.mode)
        val afterCommit = day.copy(
            items = day.items + DayItem(
                id = "c",
                text = commit.addedTodo!!,
                kind = ItemKind.INTENTION,
            ),
        )
        assertEquals(0 to 2, todoStats(afterCommit.inlineTodoItems()))
    }

    @Test fun returnOnEmptyDraftLeavesEditingTodo() {
        val state = InlineFlowState().beginTodo().editDraft("   ")
        val commit = state.onReturn()
        assertNull(commit.addedTodo)
        assertEquals(InlineUiMode.IDLE, commit.state.mode)
        assertEquals("", commit.state.draftTodo)
    }

    @Test fun doneCommitsNonEmptyDraftThenBlursAndReturnsIdle() {
        val state = InlineFlowState().beginTodo().editDraft("  stretch  ")
        val commit = state.onDone()
        assertEquals("stretch", commit.addedTodo)
        assertEquals(InlineUiMode.IDLE, commit.state.mode)
        assertEquals("", commit.state.draftTodo)

        val empty = InlineFlowState().beginTodo()
        val emptyCommit = empty.onDone()
        assertNull(emptyCommit.addedTodo)
        assertEquals(InlineUiMode.IDLE, emptyCommit.state.mode)
    }

    @Test fun noteEditingKeepsMultilineTextAndCommitsOnDone() {
        val state = InlineFlowState().beginNote("old note").editNote("line one\nline two")
        assertEquals(InlineUiMode.EDITING_NOTE, state.mode)
        assertEquals("line one\nline two", state.noteText)
        val commit = state.onDone()
        assertEquals("line one\nline two", commit.savedNote)
        assertEquals(InlineUiMode.IDLE, commit.state.mode)
        assertNull(commit.addedTodo)
    }

    @Test fun microcopyFollowsTheThreeRulesExactly() {
        val zh = inlineSentenceCopy("zh")
        assertEquals("再写一件，或换行继续。", inlineAccessoryHint(InlineFlowState().beginTodo(), zh))
        assertEquals("按换行添加。", inlineAccessoryHint(InlineFlowState().beginTodo().editDraft("喝多了"), zh))
        assertEquals("一句就够了。", inlineAccessoryHint(InlineFlowState().beginNote(""), zh))
        assertEquals("", inlineAccessoryHint(InlineFlowState(), zh))
        assertEquals("再加一件", zh.inlinePlaceholder)
        assertEquals("完成", zh.doneLabel)
        // English and Japanese also have copy rather than showing Chinese strings.
        assertTrue(inlineSentenceCopy("en").todoEmptyHint.contains("Return"))
        assertTrue(inlineSentenceCopy("ja").noteHint.isNotBlank())
    }

    @Test fun draftSanitizesNewlinesAndCapsLength() {
        val state = InlineFlowState().beginTodo().editDraft("first\nsecond\rthird")
        assertEquals("firstsecondthird", state.draftTodo)
        assertEquals(120, state.editDraft("x".repeat(300)).draftTodo.length)
    }
}
