package org.fossify.notes.views

import android.content.Context
import android.util.AttributeSet
import androidx.core.widget.NestedScrollView

/**
 * A multiline EditText's own touch handling calls requestDisallowInterceptTouchEvent(true)
 * on its parent so drags meant for cursor placement/selection are never stolen - inside a
 * plain ScrollView wrapping the note body, that silently blocks every drag from ever being
 * read as a scroll, no matter how much text overflows the visible area above the keyboard.
 * Overriding this method ignores that request unconditionally - a genuine vertical drag past
 * this view's own touch-slop always scrolls; quick taps still land as cursor clicks since a
 * tap never crosses that slop threshold.
 */
class NoteBodyScrollView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : NestedScrollView(context, attrs) {
    override fun requestDisallowInterceptTouchEvent(disallowIntercept: Boolean) {
        super.requestDisallowInterceptTouchEvent(false)
    }
}
