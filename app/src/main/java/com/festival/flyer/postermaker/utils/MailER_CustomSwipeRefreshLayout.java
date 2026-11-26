package com.festival.flyer.postermaker.utils;

import android.content.Context;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

public class MailER_CustomSwipeRefreshLayout extends SwipeRefreshLayout {

    private int mTouchSlop;
    private float mPrevX;
    private float mPrevY;
    private boolean mDeclined;

    public MailER_CustomSwipeRefreshLayout(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        mTouchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                mPrevX = event.getX();
                mPrevY = event.getY();
                mDeclined = false;
                break;

            case MotionEvent.ACTION_MOVE:
                if (mDeclined) {
                    return false;
                }
                float xDiff = Math.abs(event.getX() - mPrevX);
                float yDiff = Math.abs(event.getY() - mPrevY);

                // If user is swiping horizontally (xDiff > yDiff), do not intercept touch
                // and lock declined flag if moved past half touch-slop so subsequent move events don't trigger refresh
                if (xDiff > yDiff) {
                    if (xDiff > (mTouchSlop / 2f)) {
                        mDeclined = true;
                    }
                    return false;
                }
                break;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                mDeclined = false;
                break;
        }

        if (mDeclined) {
            return false;
        }

        return super.onInterceptTouchEvent(event);
    }
}
