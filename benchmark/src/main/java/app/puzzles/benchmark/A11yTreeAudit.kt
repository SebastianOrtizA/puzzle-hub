package app.puzzles.benchmark

import android.util.Log
import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Test

/**
 * Not a pass/fail benchmark: lists the accessibility tree of the screen that is open, in the order a screen reader walks it
 * (tag `A11YTREE`): label, state, role, click and custom actions. Cells beyond `-e cells N` (default 6) are summarised.
 *
 * This reads the same data TalkBack announces; it does not drive TalkBack. Open a screen, then
 * `am instrument -w -e class app.puzzles.benchmark.A11yTreeAudit app.puzzles.benchmark/androidx.test.runner.AndroidJUnitRunner`.
 */
class A11yTreeAudit {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val automation = instrumentation.uiAutomation

    @Test fun audit() {
        val limit = InstrumentationRegistry.getArguments().getString("cells")?.toInt() ?: DEFAULT_CELLS
        val root = automation.rootInActiveWindow ?: error("no active window")
        var cells = 0
        var skipped = 0
        fun walk(node: AccessibilityNodeInfo, depth: Int) {
            val label = node.contentDescription ?: node.text
            val isCell = label?.startsWith("Row ") == true
            val spoken = !label.isNullOrEmpty() || node.stateDescription != null
            if (spoken && node.isVisibleToUser && node.isImportantForAccessibility) {
                if (isCell && ++cells > limit) skipped++ else Log.i(TAG, "  ".repeat(depth.coerceAtMost(MAX_INDENT)) + node.describe())
            }
            for (i in 0 until node.childCount) node.getChild(i)?.let { walk(it, depth + 1) }
        }
        walk(root, 0)
        if (skipped > 0) Log.i(TAG, "(+$skipped more cells)")
        Log.i(TAG, "-- end")
    }

    private fun AccessibilityNodeInfo.describe(): String {
        val custom = actionList.filter { it.id >= CUSTOM_ACTION_BASE && !it.label.isNullOrEmpty() }.joinToString { it.label.toString() }
        return buildString {
            append('"').append(contentDescription ?: text).append('"')
            stateDescription?.let { append(" state=\"").append(it).append('"') }
            if (isHeading) append(" [heading]")
            if (isClickable) append(" [click]")
            if (isSelected) append(" [selected]")
            if (isCheckable) append(if (isChecked) " [checked]" else " [unchecked]")
            if (!isEnabled) append(" [disabled]")
            if (custom.isNotEmpty()) append(" actions=[").append(custom).append(']')
        }
    }

    private companion object {
        const val TAG = "A11YTREE"
        const val CUSTOM_ACTION_BASE = 0x01000000
        const val DEFAULT_CELLS = 6
        const val MAX_INDENT = 8
    }
}
