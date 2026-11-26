package androidx.leanback.widget;

import android.annotation.SuppressLint;
import android.view.MotionEvent;
import android.view.View;
import android.view.View.OnTouchListener;

/**
 * MOD: Open an item from a single tap.<br/>
 * Items are focusable in touch mode, so by default the first tap only moves the focus and the second one clicks.<br/>
 * Moving the focus right before the view handles ACTION_UP lets the same tap perform the click.<br/>
 * Long press and scroll are unaffected: the view doesn't click after them.
 */
final class SingleTapTouchListener implements OnTouchListener {
    static final SingleTapTouchListener INSTANCE = new SingleTapTouchListener();

    private SingleTapTouchListener() {
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouch(View v, MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_UP && v.isFocusableInTouchMode() && !v.isFocused()) {
            v.requestFocus();
        }

        return false; // let the view handle the click
    }
}
