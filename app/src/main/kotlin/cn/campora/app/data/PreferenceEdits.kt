package cn.campora.app.data

import android.content.SharedPreferences

/** Callers must be able to detect a failed synchronous write. KTX edit returns Unit. */
internal inline fun SharedPreferences.commitChanges(
    changes: SharedPreferences.Editor.() -> Unit
): Boolean {
    val editor = edit()
    editor.changes()
    return editor.commit()
}
