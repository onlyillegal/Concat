// SPDX-License-Identifier: AGPL-3.0-or-later

package app.concat.editor.ui.editor

import android.content.Context
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.compose.ui.input.key.type

enum class EditorAction(
    val label: String,
    val defaultKey: Key,
    val defaultCtrl: Boolean = false,
    val defaultShift: Boolean = false,
    val defaultAlt: Boolean = false,
) {
    PLAY_PAUSE("Play / Pause", Key.Spacebar),
    PREV_FRAME("Previous Frame", Key.DirectionLeft),
    NEXT_FRAME("Next Frame", Key.DirectionRight),
    JUMP_START("Jump to Start", Key.MoveHome),
    JUMP_END("Jump to End", Key.MoveEnd),
    SPLIT("Split Clip", Key.S),
    TOGGLE_KEYFRAME("Toggle Keyframe", Key.K),
    TRIM_FROM_NOW("Trim From Now", Key.LeftBracket),
    TRIM_UNTIL_NOW("Trim Until Now", Key.RightBracket),
    MOVE_CLIP_START("Move to Start", Key.One),
    MOVE_CLIP_LEFT("Move to Left", Key.Two),
    MOVE_CLIP_RIGHT("Move to Right", Key.Three),
    MOVE_CLIP_END("Move to End", Key.Four),
    UNDO("Undo", Key.Z, defaultCtrl = true),
    REDO("Redo", Key.Z, defaultCtrl = true, defaultShift = true),
    DELETE("Delete Clip", Key.Delete),
}

data class ShortcutBinding(
    val keyCode: Long,
    val ctrl: Boolean = false,
    val shift: Boolean = false,
    val alt: Boolean = false,
) {
    fun matches(event: KeyEvent): Boolean {
        if (event.type != KeyEventType.KeyDown) return false
        return event.key.keyCode == keyCode &&
            event.isCtrlPressed == ctrl &&
            event.isShiftPressed == shift &&
            event.isAltPressed == alt
    }

    fun format(): String {
        val parts = mutableListOf<String>()
        if (ctrl) parts += "Ctrl"
        if (alt) parts += "Alt"
        if (shift) parts += "Shift"
        val raw = android.view.KeyEvent.keyCodeToString(Key(keyCode).nativeKeyCode)
            .removePrefix("KEYCODE_")
            .replace('_', ' ')
            .lowercase()
            .replaceFirstChar { it.uppercase() }
        parts += raw
        return parts.joinToString(" + ")
    }

    companion object {
        fun from(action: EditorAction) = ShortcutBinding(
            keyCode = action.defaultKey.keyCode,
            ctrl = action.defaultCtrl,
            shift = action.defaultShift,
            alt = action.defaultAlt,
        )

        fun fromEvent(event: KeyEvent) = ShortcutBinding(
            keyCode = event.key.keyCode,
            ctrl = event.isCtrlPressed,
            shift = event.isShiftPressed,
            alt = event.isAltPressed,
        )
    }
}

class KeyboardShortcutStore(context: Context) {
    private val prefs = context.getSharedPreferences("concat_keyboard_shortcuts", Context.MODE_PRIVATE)

    fun binding(action: EditorAction): ShortcutBinding {
        val saved = prefs.getString(action.name, null) ?: return ShortcutBinding.from(action)
        val parts = saved.split('|')
        if (parts.size != 4) return ShortcutBinding.from(action)
        val code = parts[0].toLongOrNull() ?: return ShortcutBinding.from(action)
        return ShortcutBinding(
            keyCode = code,
            ctrl = parts[1] == "1",
            shift = parts[2] == "1",
            alt = parts[3] == "1",
        )
    }

    fun setBinding(action: EditorAction, binding: ShortcutBinding) {
        val encoded = "${binding.keyCode}|${if (binding.ctrl) 1 else 0}|${if (binding.shift) 1 else 0}|${if (binding.alt) 1 else 0}"
        prefs.edit().putString(action.name, encoded).apply()
    }

    fun resetDefaults() {
        prefs.edit().clear().apply()
    }

    fun match(event: KeyEvent): EditorAction? {
        for (action in EditorAction.entries) {
            if (binding(action).matches(event)) return action
        }
        return null
    }
}
