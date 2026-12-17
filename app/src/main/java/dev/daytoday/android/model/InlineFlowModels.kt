package dev.daytoday.android.model

/** The three UI modes of the Today page's inline sentence editor. */
enum class InlineUiMode { IDLE, EDITING_TODO, EDITING_NOTE }

/** Which clause an inline todo item belongs to. */
enum class TodoGroup { NORMAL, REMINDER }

/**
 * View model for one todo item rendered inside the sentence. The first four
 * fields are the inline-flow contract; glyph/time are optional visual metadata
 * carried over from the persisted [DayItem].
 */
data class InlineTodoItem(
    val id: String,
    val text: String,
    val completed: Boolean,
    val group: TodoGroup,
    val glyph: String = "sparkle",
    val time: String? = null,
)

/**
 * Transient editor state. [draftTodo] is never part of the persisted todo list
 * and therefore never contributes to the completion statistics until a commit
 * returns it as [InlineCommit.addedTodo].
 */
data class InlineFlowState(
    val mode: InlineUiMode = InlineUiMode.IDLE,
    val draftTodo: String = "",
    val noteText: String = "",
) {
    fun beginTodo(initialDraft: String = ""): InlineFlowState =
        copy(mode = InlineUiMode.EDITING_TODO, draftTodo = sanitizeDraft(initialDraft))

    fun beginNote(existingNote: String): InlineFlowState =
        copy(mode = InlineUiMode.EDITING_NOTE, draftTodo = "", noteText = existingNote.take(4000))

    /** Newlines are intercepted before they enter the single-line draft. */
    fun editDraft(value: String): InlineFlowState =
        if (mode == InlineUiMode.EDITING_TODO) copy(draftTodo = sanitizeDraft(value)) else this

    fun editNote(value: String): InlineFlowState =
        if (mode == InlineUiMode.EDITING_NOTE) copy(noteText = value.take(4000)) else this

    /** Return/Enter in editing_todo: commit non-empty draft, otherwise leave. */
    fun onReturn(): InlineCommit {
        if (mode != InlineUiMode.EDITING_TODO) return InlineCommit(this)
        val text = draftTodo.trim()
        return if (text.isEmpty()) {
            InlineCommit(copy(mode = InlineUiMode.IDLE, draftTodo = ""))
        } else {
            InlineCommit(copy(draftTodo = ""), addedTodo = text)
        }
    }

    /** The dark Done capsule: commit any draft, blur and leave the editor. */
    fun onDone(): InlineCommit = when (mode) {
        InlineUiMode.IDLE -> InlineCommit(this)
        InlineUiMode.EDITING_TODO -> {
            val text = draftTodo.trim().ifEmpty { null }
            InlineCommit(copy(mode = InlineUiMode.IDLE, draftTodo = ""), addedTodo = text)
        }
        InlineUiMode.EDITING_NOTE -> InlineCommit(
            copy(mode = InlineUiMode.IDLE),
            savedNote = noteText,
        )
    }

    /** System Back while editing: keep what was written, then return to idle. */
    fun onBack(): InlineCommit = onDone()

    private fun sanitizeDraft(value: String): String =
        value.replace("\r", "").replace("\n", "").take(120)
}

data class InlineCommit(
    val state: InlineFlowState,
    val addedTodo: String? = null,
    val savedNote: String? = null,
)
