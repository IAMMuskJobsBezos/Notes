package org.fossify.notes.extensions

import android.content.Context
import android.text.format.DateFormat
import java.util.Calendar

fun Long.formatNoteTimestamp(context: Context): String {
    if (this <= 0L) {
        return ""
    }

    val now = Calendar.getInstance()
    val then = Calendar.getInstance().apply { timeInMillis = this@formatNoteTimestamp }

    return when {
        isSameDay(now, then) -> DateFormat.getTimeFormat(context).format(this)
        isYesterday(now, then) -> context.getString(org.fossify.commons.R.string.yesterday)
        else -> DateFormat.getDateFormat(context).format(this)
    }
}

private fun isSameDay(a: Calendar, b: Calendar) =
    a.get(Calendar.YEAR) == b.get(Calendar.YEAR) && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)

private fun isYesterday(now: Calendar, then: Calendar): Boolean {
    val yesterday = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
    return isSameDay(yesterday, then)
}
