/*
 * Copyright (C) 2017 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tweaks;

import android.content.Context;
import android.graphics.Rect;
import android.util.AttributeSet;
import android.view.FocusFinder;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import androidx.annotation.RestrictTo;
import androidx.leanback.R;

import static androidx.annotation.RestrictTo.Scope.LIBRARY_GROUP;

/**
 * View for PlaybackTransportRowPresenter that has a custom focusSearch.
 * @hide
 */
@RestrictTo(LIBRARY_GROUP)
public class PlaybackTransportRowView extends LinearLayout {

    /**
     * @hide
     */
    @RestrictTo(LIBRARY_GROUP)
    public interface OnUnhandledKeyListener {
        /**
         * Returns true if the key event should be consumed.
         */
        boolean onUnhandledKey(KeyEvent event);
    }

    private OnUnhandledKeyListener mOnUnhandledKeyListener;

    public PlaybackTransportRowView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public PlaybackTransportRowView(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
    }

    void setOnUnhandledKeyListener(OnUnhandledKeyListener listener) {
        mOnUnhandledKeyListener = listener;
    }

    OnUnhandledKeyListener getOnUnhandledKeyListener() {
        return mOnUnhandledKeyListener;
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (super.dispatchKeyEvent(event)) {
            return true;
        }
        return mOnUnhandledKeyListener != null && mOnUnhandledKeyListener.onUnhandledKey(event);
    }

    @Override
    protected boolean onRequestFocusInDescendants(int direction, Rect previouslyFocusedRect) {
        final View focused = findFocus();
        if (focused != null && focused.requestFocus(direction, previouslyFocusedRect)) {
            return true;
        }
        View progress = findViewById(R.id.playback_progress);
        if (progress != null && progress.isFocusable()) {
            if (progress.requestFocus(direction, previouslyFocusedRect)) {
                return true;
            }
        }
        return super.onRequestFocusInDescendants(direction, previouslyFocusedRect);
    }

    @Override
    public View focusSearch(View focused, int direction) {
        // when focusSearch vertically, return the next immediate focusable child
        if (focused != null) {
            if (direction == View.FOCUS_UP) {
                int index = indexOfChild(getFocusedChild());
                for (index = index - 1; index >= 0; index--) {
                    View view = getChildAt(index);
                    if (view.hasFocusable()) {
                        return view;
                    }
                }
            } else if (direction == View.FOCUS_DOWN) {
                int index = indexOfChild(getFocusedChild());
                for (index = index + 1; index < getChildCount(); index++) {
                    View view = getChildAt(index);
                    if (view.hasFocusable()) {
                        return view;
                    }
                }
            } else if (direction == View.FOCUS_LEFT || direction == View.FOCUS_RIGHT) {
                if (getFocusedChild() instanceof ViewGroup) {
                    return FocusFinder.getInstance().findNextFocus(
                            (ViewGroup) getFocusedChild(), focused, direction);
                }
            }
        }
        return super.focusSearch(focused, direction);
    }

    @Override
    public boolean hasOverlappingRendering() {
        return false;
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);

        // MOD: narrow screens (e.g. phone in portrait): move the info above the buttons instead of overlapping them
        stackInfoIfNeeded(R.id.controls_dock, com.liskovsoft.smartyoutubetv2.tv.R.id.additional_info);
        stackInfoIfNeeded(R.id.secondary_controls_dock, com.liskovsoft.smartyoutubetv2.tv.R.id.time_info);
    }

    /**
     * Stacking only changes vertical positions, so the horizontal positions checked here stay the same.
     */
    private void stackInfoIfNeeded(int dockId, int infoId) {
        ViewGroup dock = findViewById(dockId);
        View info = findViewById(infoId);

        if (dock == null || info == null || dock.getChildCount() == 0 || info.getVisibility() != View.VISIBLE) {
            return;
        }

        // Full width of the buttons (the dock may be narrower when scrollable)
        int buttonsEnd = dock.getLeft() + dock.getChildAt(0).getWidth();
        // The info view spans the whole row (its children are aligned to the end). Use its visible content instead.
        int contentStart = getContentStart(info);
        boolean stack = contentStart != Integer.MAX_VALUE && buttonsEnd > info.getLeft() + contentStart;

        RelativeLayout.LayoutParams dockParams = (RelativeLayout.LayoutParams) dock.getLayoutParams();
        RelativeLayout.LayoutParams infoParams = (RelativeLayout.LayoutParams) info.getLayoutParams();
        boolean isStacked = dockParams.getRules()[RelativeLayout.BELOW] == infoId;

        if (stack == isStacked) {
            return;
        }

        if (stack) {
            dockParams.addRule(RelativeLayout.BELOW, infoId);
            infoParams.addRule(RelativeLayout.CENTER_VERTICAL, 0);
        } else {
            dockParams.addRule(RelativeLayout.BELOW, 0);
            infoParams.addRule(RelativeLayout.CENTER_VERTICAL);
        }

        // Re-measure the row with the new rules (can't request layout during the layout pass)
        dock.post(dock::requestLayout);
    }

    /**
     * Leftmost edge of the visible leaf views, relative to the given view
     */
    private static int getContentStart(View view) {
        if (!(view instanceof ViewGroup)) {
            return view.getWidth() > 0 ? 0 : Integer.MAX_VALUE;
        }

        ViewGroup group = (ViewGroup) view;
        int start = Integer.MAX_VALUE;

        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child.getVisibility() == View.VISIBLE) {
                int childStart = getContentStart(child);
                if (childStart != Integer.MAX_VALUE) {
                    start = Math.min(start, child.getLeft() + childStart);
                }
            }
        }

        return start;
    }
}
