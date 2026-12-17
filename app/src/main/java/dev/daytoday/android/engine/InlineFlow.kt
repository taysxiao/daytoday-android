package dev.daytoday.android.engine

import dev.daytoday.android.model.DayEntry
import dev.daytoday.android.model.DayItem
import dev.daytoday.android.model.InlineFlowState
import dev.daytoday.android.model.InlineTodoItem
import dev.daytoday.android.model.InlineUiMode
import dev.daytoday.android.model.ItemKind
import dev.daytoday.android.model.TodoGroup

/**
 * Locale copy for the inline sentence. Structural data (todoItems, noteText,
 * draftTodo) never comes from these strings.
 */
data class InlineSentenceCopy(
    val prefixLead: String,
    val todoLead: String,
    val reminderLead: String,
    val alsoLead: String,
    val endingLead: String,
    val clauseStop: String,
    val finalStop: String,
    val separator: String,
    val inlinePlaceholder: String,
    val reminderAddLabel: String,
    val doneLabel: String,
    val todoEmptyHint: String,
    val todoTypingHint: String,
    val noteHint: String,
    val addTodoDesc: String,
    val reminderAddDesc: String,
    val noteInputDesc: String,
)

fun inlineSentenceCopy(language: String): InlineSentenceCopy = when (language) {
    "zh" -> InlineSentenceCopy(
        prefixLead = "今天是",
        todoLead = "还来得及：",
        reminderLead = "别忘了：",
        alsoLead = "另外，",
        endingLead = "最后是",
        clauseStop = "。",
        finalStop = "。",
        separator = "、",
        inlinePlaceholder = "再加一件",
        reminderAddLabel = "一件事",
        doneLabel = "完成",
        todoEmptyHint = "再写一件，或换行继续。",
        todoTypingHint = "按换行添加。",
        noteHint = "一句就够了。",
        addTodoDesc = "再加一件事",
        reminderAddDesc = "添加别忘了的事",
        noteInputDesc = "今天的随笔",
    )
    "ja" -> InlineSentenceCopy(
        prefixLead = "今日は",
        todoLead = "まだ間に合う：",
        reminderLead = "忘れないで：",
        alsoLead = "なお、",
        endingLead = "最後は",
        clauseStop = "。",
        finalStop = "。",
        separator = "、",
        inlinePlaceholder = "もう一つ",
        reminderAddLabel = "ひとつ",
        doneLabel = "完了",
        todoEmptyHint = "もう一つ書くか、改行で続ける。",
        todoTypingHint = "改行で追加。",
        noteHint = "ひと言で十分。",
        addTodoDesc = "もう一つ追加",
        reminderAddDesc = "忘れないことを追加",
        noteInputDesc = "今日のメモ",
    )
    else -> InlineSentenceCopy(
        prefixLead = "Today feels ",
        todoLead = "Still time for: ",
        reminderLead = "Don’t forget: ",
        alsoLead = "Also, ",
        endingLead = "Ended ",
        clauseStop = ". ",
        finalStop = ".",
        separator = ", ",
        inlinePlaceholder = "one more",
        reminderAddLabel = "one thing",
        doneLabel = "Done",
        todoEmptyHint = "Add another, or press Return to keep going.",
        todoTypingHint = "Press Return to add.",
        noteHint = "One sentence is enough.",
        addTodoDesc = "Add a thing inline",
        reminderAddDesc = "Add something not to forget",
        noteInputDesc = "Note about today",
    )
}

/** The dynamic microcopy above the keyboard; pure so it is easy to unit-test. */
fun inlineAccessoryHint(state: InlineFlowState, copy: InlineSentenceCopy): String = when (state.mode) {
    InlineUiMode.EDITING_TODO -> if (state.draftTodo.trim().isEmpty()) copy.todoEmptyHint else copy.todoTypingHint
    InlineUiMode.EDITING_NOTE -> copy.noteHint
    InlineUiMode.IDLE -> ""
}

/**
 * Maps persisted entries into the inline-flow view model. NORMAL items are the
 * "还来得及" intentions; REMINDER items are the "别忘了" group. Drafts are not
 * included here, which is what keeps uncommitted text out of the stats.
 */
fun DayEntry?.inlineTodoItems(): List<InlineTodoItem> {
    val entry = this ?: return emptyList()
    val normal = entry.items
        .filter { it.kind == ItemKind.INTENTION }
        .map { it.toInlineTodo(TodoGroup.NORMAL) }
    val reminder = entry.items
        .filter { it.kind == ItemKind.REMEMBER }
        .map { it.toInlineTodo(TodoGroup.REMINDER) }
    return normal + reminder
}

/** Existing "Also," notes stay visible in the sentence but are not todo stats. */
fun DayEntry?.inlineAlsoItems(): List<InlineTodoItem> {
    val entry = this ?: return emptyList()
    return entry.items
        .filter { it.kind == ItemKind.ALSO }
        .map { it.toInlineTodo(TodoGroup.NORMAL) }
}

private fun DayItem.toInlineTodo(group: TodoGroup): InlineTodoItem = InlineTodoItem(
    id = id,
    text = text.trim(),
    completed = done,
    group = group,
    glyph = glyph,
    time = time,
)

/** Returns (completed, total) for the NORMAL todo group only. */
fun todoStats(todoItems: List<InlineTodoItem>): Pair<Int, Int> {
    val normal = todoItems.filter { it.group == TodoGroup.NORMAL }
    return normal.count { it.completed } to normal.size
}
