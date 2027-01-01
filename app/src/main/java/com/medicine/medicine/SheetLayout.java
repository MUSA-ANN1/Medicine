package com.medicine.medicine;

import android.content.Context;
import android.graphics.Color;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.dynamicanimation.animation.DynamicAnimation;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;

/**
 * Slides its only child up from the bottom. The child can be dragged down to close it, and caught
 * again at any moment, because a spring always continues from where it is and how fast it moves.
 */
public class SheetLayout extends FrameLayout {
    interface Listener {
        /** From 0 (closed) to 1 (open). */
        void onMoved(float progress);

        void onClosed();
    }

    private static final float STIFFNESS = 250;
    private static final int SCRIM_ALPHA = 110;
    /** How far a flick carries on, in seconds of its speed; the same as normal scrolling. */
    private static final float PROJECTION = 0.499f;

    /** The sheet is nearly as tall as the screen, so half of it would be a long way to pull. */
    private static final float CLOSE_AT = 0.33f;

    private final int slop = ViewConfiguration.get(getContext()).getScaledTouchSlop();
    private View sheet;
    /** The part that scrolls, tagged "sheet_scroll". */
    private View scroll;
    private boolean inScroll;
    /** False if the content scrolls first, and only the rest of the pull moves the sheet. */
    private boolean wholePull;
    private SpringAnimation spring;
    private VelocityTracker velocity;
    private Listener listener;
    private boolean closing;
    private boolean shown;
    private boolean dragging;
    private boolean outside;
    private float downY;
    private float grabbedAt;

    public SheetLayout(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    protected void onFinishInflate() {
        super.onFinishInflate();
        sheet = getChildAt(0);
        sheet.setVisibility(INVISIBLE);
        scroll = sheet.findViewWithTag("sheet_scroll");
        spring = new SpringAnimation(sheet, DynamicAnimation.TRANSLATION_Y);
        spring.setSpring(new SpringForce(0).setStiffness(STIFFNESS)
                .setDampingRatio(SpringForce.DAMPING_RATIO_NO_BOUNCY));
        spring.addUpdateListener((animation, value, speed) -> moved());
        spring.addEndListener((animation, canceled, value, speed) -> {
            if (!canceled && closing && listener != null) {
                listener.onClosed();
            }
        });
    }

    void setListener(Listener listener) {
        this.listener = listener;
    }

    /** Slides in, or is simply there if it was open before, e.g. after the screen was recreated. */
    void open(boolean animate) {
        post(() -> {
            sheet.setTranslationY(animate && Motion.isOn(getContext()) ? sheet.getHeight() : 0);
            sheet.setVisibility(VISIBLE);
            shown = true;
            moved();
            settle(false, 0);
        });
    }

    void close() {
        settle(true, 0);
    }

    private void settle(boolean close, float speed) {
        closing = close;
        float target = close ? sheet.getHeight() : 0;
        if (Motion.isOn(getContext())) {
            spring.setStartVelocity(speed);
            spring.animateToFinalPosition(target);
            return;
        }
        spring.cancel();
        sheet.setTranslationY(target);
        moved();
        if (close && listener != null) {
            listener.onClosed();
        }
    }

    private void moved() {
        float progress = sheet.getHeight() == 0 ? 0
                : Math.max(0, Math.min(1, 1 - sheet.getTranslationY() / sheet.getHeight()));
        setBackgroundColor(Color.argb(Math.round(SCRIM_ALPHA * progress), 6, 30, 42));
        if (listener != null) {
            listener.onMoved(progress);
        }
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                grab(event);
                // Something still moving is caught; a tap beside the sheet closes it.
                return spring.isRunning() || outside;
            case MotionEvent.ACTION_MOVE:
                track(event);
                // Content that is scrolled down scrolls back up first.
                if (event.getRawY() - downY > slop && !(inScroll && scroll.canScrollVertically(-1))) {
                    startDrag(event);
                    follow(event);
                    return true;
                }
                return false;
            default:
                return false;
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (spring.isRunning() && !outside) {
                    startDrag(event);
                }
                return true;
            case MotionEvent.ACTION_MOVE:
                track(event);
                if (!dragging && !outside && Math.abs(event.getRawY() - downY) > slop) {
                    startDrag(event);
                }
                if (dragging) {
                    follow(event);
                }
                return true;
            case MotionEvent.ACTION_UP:
                track(event);
                if (dragging) {
                    follow(event);
                    release();
                } else if (outside && Math.abs(event.getRawY() - downY) <= slop) {
                    performClick();
                }
                return true;
            case MotionEvent.ACTION_CANCEL:
                if (dragging) {
                    dragging = false;
                    settle(false, 0);
                }
                return true;
            default:
                return true;
        }
    }

    /** A tap beside the sheet. */
    @Override
    public boolean performClick() {
        super.performClick();
        close();
        return true;
    }

    private void grab(MotionEvent event) {
        downY = event.getRawY();
        dragging = false;
        inScroll = scroll != null
                && event.getY() > sheet.getTop() + sheet.getTranslationY() + scroll.getTop();
        wholePull = !(inScroll && scroll.canScrollVertically(-1));
        outside = event.getY() < sheet.getTop() + sheet.getTranslationY();
        if (velocity != null) {
            velocity.recycle();
        }
        velocity = VelocityTracker.obtain();
        track(event);
    }

    /** The sheet itself moves under the finger, so speed is measured on the screen. */
    private void track(MotionEvent event) {
        if (velocity == null) {
            return;
        }
        MotionEvent onScreen = MotionEvent.obtain(event);
        onScreen.setLocation(event.getRawX(), event.getRawY());
        velocity.addMovement(onScreen);
        onScreen.recycle();
    }

    private void startDrag(MotionEvent event) {
        spring.cancel();
        dragging = true;
        // A busy phone can report a quick swipe as one jump, so what the finger has already moved
        // counts, except for the small distance that tells a pull from a tap.
        float moved = event.getRawY() - downY;
        downY = wholePull && Math.abs(moved) > slop
                ? downY + Math.copySign(slop, moved) : event.getRawY();
        grabbedAt = sheet.getTranslationY();
    }

    private void follow(MotionEvent event) {
        float y = grabbedAt + event.getRawY() - downY;
        sheet.setTranslationY(y >= 0 ? y : -resist(-y));
        moved();
    }

    private void release() {
        dragging = false;
        velocity.computeCurrentVelocity(1000);
        float speed = velocity.getYVelocity();
        boolean close = isClosing(sheet.getTranslationY(), speed, sheet.getHeight());
        settle(close, speed);
    }

    /** Decides by where the flick is going, not by where the finger let go. */
    static boolean isClosing(float y, float speed, int height) {
        return y > 0 && y + speed * PROJECTION > height * CLOSE_AT;
    }

    /** Pulling above the top gets harder the further it goes. */
    private float resist(float distance) {
        float room = Motion.dp(this, 40);
        return distance * room / (distance + room);
    }

    boolean isShown(float atLeast) {
        return shown && 1 - sheet.getTranslationY() / sheet.getHeight() >= atLeast;
    }
}
