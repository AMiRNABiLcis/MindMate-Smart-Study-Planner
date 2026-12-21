package com.example.mindmate

import android.content.Context
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import androidx.appcompat.app.AlertDialog

fun Context.showNotesDialog(subjectId: Long) {
    val prefs = getSharedPreferences("subject_notes", Context.MODE_PRIVATE)
    val key = "note_$subjectId"
    val pad = (16 * resources.displayMetrics.density).toInt()

    val input = EditText(this).apply {
        setText(prefs.getString(key, ""))
        hint = "Write your notes here..."
        minLines = 5
        gravity = Gravity.TOP or Gravity.START
    }
    val container = LinearLayout(this).apply {
        setPadding(pad, pad / 2, pad, 0)
        addView(input, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
    }

    AlertDialog.Builder(this)
        .setTitle("Notes")
        .setView(container)
        .setPositiveButton("Save") { _, _ ->
            prefs.edit().putString(key, input.text.toString()).apply()
        }
        .setNegativeButton("Cancel", null)
        .show()
}
