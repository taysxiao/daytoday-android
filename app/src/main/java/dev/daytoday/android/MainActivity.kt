package dev.daytoday.android

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.fragment.app.FragmentActivity
import dev.daytoday.android.ui.DayToDayRoot
import kotlinx.coroutines.flow.MutableSharedFlow

class MainActivity : FragmentActivity() {
    private val viewModel: DayViewModel by viewModels()
    private val intentEvents = MutableSharedFlow<Intent>(extraBufferCapacity = 8)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DayToDayRoot(
                viewModel = viewModel,
                initialIntent = intent,
                intentEvents = intentEvents,
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intentEvents.tryEmit(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.tick()
    }

    companion object {
        /**
         * Optional extras used by the "Add to today" launcher shortcut and by
         * CI screenshot scripts. Everyday use never needs them.
         */
        const val EXTRA_SEED_DEMO = "seed_demo"
        const val EXTRA_OPEN_COMPOSER = "open_composer"
        const val EXTRA_OPEN_BEFORE = "open_before"
        const val EXTRA_OPEN_SETTINGS = "open_settings"
        const val EXTRA_LOCK_PREVIEW = "lock_preview"
        const val EXTRA_OPEN_DAY_OFFSET = "open_day_offset"
        const val EXTRA_EDIT_TODO = "edit_todo"
        const val EXTRA_EDIT_NOTE = "edit_note"
        const val EXTRA_INLINE_DRAFT = "inline_draft"
        const val ACTION_ADD_TO_TODAY = "dev.daytoday.android.action.ADD_TO_TODAY"
    }
}
