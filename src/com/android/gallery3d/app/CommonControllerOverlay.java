/*
 * Copyright (C) 2012 The Android Open Source Project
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
/*
 * QTI_BEGIN: 2025-07-28 Replace linear video seekbar by circular one in round UI
 * ​​​​​Changes from Qualcomm Technologies, Inc. are provided under the following license:
 * Copyright (c) Qualcomm Technologies, Inc. and/or its subsidiaries.
 * SPDX-License-Identifier: BSD-3-Clause-Clear
 * QTI_END: 2025-07-28 Replace linear video seekbar by circular one in round UI
 */

package com.android.gallery3d.app;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Rect;
//QTI_BEGIN: 2025-09-02 Method to seek forward and backward for video playback
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
//QTI_END: 2025-09-02 Method to seek forward and backward for video playback
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.View.OnClickListener;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.ImageView.ScaleType;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RelativeLayout;
import android.widget.TextView;

import com.android.gallery3d.R;
//QTI_BEGIN: 2025-07-28 Replace linear video seekbar by circular one in round UI
import com.android.gallery3d.SystemFeatures;
//QTI_END: 2025-07-28 Replace linear video seekbar by circular one in round UI

/**
 * The common playback controller for the Movie Player or Video Trimming.
 */
public abstract class CommonControllerOverlay extends FrameLayout implements
        ControllerOverlay,
        TimeBar.Listener {

    protected enum State {
        PLAYING,
        PAUSED,
        ENDED,
        ERROR,
        LOADING
    }

    private static final float ERROR_MESSAGE_RELATIVE_PADDING = 1.0f / 6;
    //QTI_BEGIN: 2025-07-28 Replace linear video seekbar by circular one in round UI
    protected final boolean mIsWatchScreenRound = SystemFeatures.getInstance().isWatchScreenRound();
    //QTI_END: 2025-07-28 Replace linear video seekbar by circular one in round UI

    protected Listener mListener;

    protected final View mBackground;
    protected TimeBar mTimeBar;

    //QTI_BEGIN: 2025-07-28 Replace linear video seekbar by circular one in round UI
    protected TimeBarRound mTimeBarRound;
    //QTI_END: 2025-07-28 Replace linear video seekbar by circular one in round UI
    protected View mMainView;
    protected final LinearLayout mLoadingView;
    protected final TextView mErrorView;
    protected final ImageView mPlayPauseReplayView;

    protected State mState;

    protected boolean mCanReplay = true;

    //QTI_BEGIN: 2025-07-28 set seekable only if the screen is not round.
    //seeking is not available on round screen.
    public void setSeekable(boolean canSeek) {
        if ( !mIsWatchScreenRound ) {
            mTimeBar.setSeekable(canSeek);
        }
    }
    //QTI_END: 2025-07-28 seeking is not available on round screen.
    //set seekable only if the screen is not round.

    //QTI_BEGIN: 2025-09-02 to seek forward and backward for video playback
    protected ImageView mSeekForwardView;
    protected ImageView mSeekBackwardView;
    protected final LinearLayout mCentralLayout;

    private static final int SEEK_DURATION_MS = 10000;
    private static final int SEEK_DELAY_MS = 500;

    private Runnable seekRunnable;
    private Handler seekHandler = new Handler(Looper.getMainLooper());
    //QTI_END: 2025-09-02 to seek forward and backward for video playback

    public CommonControllerOverlay(Context context) {
        super(context);

        mState = State.LOADING;
        // TODO: Move the following layout code into xml file.
        LayoutParams wrapContent =
                new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        LayoutParams matchParent =
                new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT);

        mBackground = new View(context);
        mBackground.setBackgroundColor(context.getResources().getColor(R.color.darker_transparent));
        addView(mBackground, matchParent);

        mLoadingView = new LinearLayout(context);
        mLoadingView.setOrientation(LinearLayout.VERTICAL);
        mLoadingView.setGravity(Gravity.CENTER_HORIZONTAL);
        ProgressBar spinner = new ProgressBar(context);
        spinner.setIndeterminate(true);
        mLoadingView.addView(spinner, wrapContent);
        TextView loadingText = createOverlayTextView(context);
        loadingText.setText(R.string.loading_video);
        mLoadingView.addView(loadingText, wrapContent);
        addView(mLoadingView, wrapContent);

        //Instantiate play pause replay button
        mPlayPauseReplayView = new ImageView(context);
        mPlayPauseReplayView.setImageResource(R.drawable.ic_vidcontrol_play);
        mPlayPauseReplayView.setContentDescription(
                context.getResources().getString(R.string.accessibility_play_video));
        mPlayPauseReplayView.setBackgroundResource(R.drawable.bg_vidcontrol);
        mPlayPauseReplayView.setScaleType(ScaleType.CENTER);
        mPlayPauseReplayView.setFocusable(true);
        mPlayPauseReplayView.setClickable(true);
        //QTI_BEGIN: 2025-09-02 to seek forward and backward for video playback
        mPlayPauseReplayView.setOnClickListener(v -> {
            // Handle play/pause/replay click
            if (mState == State.ENDED) {
                if (mCanReplay) {
                    mListener.onReplay();
                }
            } else if (mState == State.PAUSED || mState == State.PLAYING) {
                mListener.onPlayPause();
            }
        });

        // Create a layout to hold mBackwardView, mPlayPauseReplayView and mForwardView
        mCentralLayout = new LinearLayout(context);
        mCentralLayout.setLayoutParams(new LayoutParams(
            LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        mCentralLayout.setOrientation(LinearLayout.HORIZONTAL);
        mCentralLayout.setGravity(Gravity.CENTER);
        mCentralLayout.setBackgroundColor(context.getResources().getColor(R.color.translucent_bg));

        if (mIsWatchScreenRound) {
            LinearLayout.LayoutParams playPauseParams = new LinearLayout.LayoutParams(
                0, LayoutParams.WRAP_CONTENT, 2f);
            mPlayPauseReplayView.setLayoutParams(playPauseParams);
            createSeekButtons(context);
            mCentralLayout.addView(mSeekBackwardView);
            mCentralLayout.addView(mPlayPauseReplayView);
            mCentralLayout.addView(mSeekForwardView);
        } else {
            mCentralLayout.addView(mPlayPauseReplayView);
        }

        addView(mCentralLayout);

        // Keep the progress bar on top
        // Depending on the usage, the timeBar can show a single scrubber, or
        // multiple ones for trimming.
        createTimeBar(context);
        if ( mIsWatchScreenRound ) {
            addView(mTimeBarRound, matchParent);
            mTimeBarRound.setContentDescription(
                context.getResources().getString(R.string.accessibility_time_bar));
        } else {
            addView(mTimeBar, wrapContent);
            mTimeBar.setContentDescription(
                context.getResources().getString(R.string.accessibility_time_bar));
        }
        //QTI_END: 2025-09-02 to seek forward and backward for video playback

        mErrorView = createOverlayTextView(context);
        addView(mErrorView, matchParent);
        RelativeLayout.LayoutParams params =
                new RelativeLayout.LayoutParams(
                        LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT);
        setLayoutParams(params);
        hide();
    }

    //QTI_BEGIN: 2025-09-02 to seek forward and backward for video playback
    private void createSeekButtons(Context context) {
        TypedValue outValue = new TypedValue();
        context.getTheme().resolveAttribute(
            android.R.attr.selectableItemBackgroundBorderless, outValue, true);
        int rippleResourceId = outValue.resourceId;

        mSeekBackwardView = createSeekButton(
            context, R.drawable.seek_backward, -SEEK_DURATION_MS, rippleResourceId);
        mSeekForwardView = createSeekButton(
            context, R.drawable.seek_forward, SEEK_DURATION_MS, rippleResourceId);
    }

    private ImageView createSeekButton(
        Context context, int drawableResId, final int seekDuration, int rippleResId ) {
        ImageView seekButton = new ImageView(context);
        seekButton.setImageResource(drawableResId);
        seekButton.setScaleType(ScaleType.CENTER);
        seekButton.setFocusable(true);
        seekButton.setClickable(true);
        seekButton.setLongClickable(true);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
            0, LayoutParams.WRAP_CONTENT, 1f);
        seekButton.setLayoutParams(params);

        // Add ripple effect
        seekButton.setBackgroundResource(rippleResId);

        // Set listeners
        seekButton.setOnClickListener(v -> mListener.onJumpSeek(seekDuration));

        seekButton.setOnLongClickListener(v -> {
            startSeekRunnable(seekDuration);
            return true;
        });

        seekButton.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_UP ||
                event.getAction() == MotionEvent.ACTION_CANCEL) {
                cancelSeekRunnable();
            }
            return false;
        });

        return seekButton;
    }

    private void startSeekRunnable(final int seekAmount) {
        cancelSeekRunnable();
        seekRunnable = new Runnable() {
            @Override
            public void run() {
                if (mListener != null) {
                    maybeStartHiding(); // reset the hide timer while long press is active
                    mListener.onJumpSeek(seekAmount);
                    seekHandler.postDelayed(this, SEEK_DELAY_MS );
                }
            }
        };
        seekHandler.post(seekRunnable);
    }

    private void cancelSeekRunnable() {
        if (seekRunnable != null) {
            seekHandler.removeCallbacks(seekRunnable);
            seekRunnable = null;
        }
    }

    // method to rest hide animation timer
    abstract protected void maybeStartHiding();
    //QTI_END: 2025-09-02 to seek forward and backward for video playback

    abstract protected void createTimeBar(Context context);

    private TextView createOverlayTextView(Context context) {
        TextView view = new TextView(context);
        view.setGravity(Gravity.CENTER);
        view.setTextColor(0xFFFFFFFF);
        view.setPadding(0, 15, 0, 15);
        return view;
    }

    @Override
    public void setListener(Listener listener) {
        this.mListener = listener;
    }

    @Override
    public void setCanReplay(boolean canReplay) {
        this.mCanReplay = canReplay;
    }

    @Override
    public View getView() {
        return this;
    }

    @Override
    public void showPlaying() {
        mState = State.PLAYING;
        //QTI_BEGIN: 2025-09-02 to seek forward and backward for video playback
        showMainView(mCentralLayout);
        //QTI_END: 2025-09-02 to seek forward and backward for video playback
    }

    @Override
    public void showPaused() {
        mState = State.PAUSED;
        //QTI_BEGIN: 2025-09-02 to seek forward and backward for video playback
        showMainView(mCentralLayout);
        //QTI_END: 2025-09-02 to seek forward and backward for video playback
    }

    @Override
    public void showEnded() {
        mState = State.ENDED;
        //QTI_BEGIN: 2025-09-02 to seek forward and backward for video playback
        showMainView(mCentralLayout);
        //QTI_END: 2025-09-02 to seek forward and backward for video playback
    }

    @Override
    public void showLoading() {
        mState = State.LOADING;
        showMainView(mLoadingView);
    }

    @Override
    public void showErrorMessage(String message) {
        mState = State.ERROR;
        int padding = (int) (getMeasuredWidth() * ERROR_MESSAGE_RELATIVE_PADDING);
        mErrorView.setPadding(
                padding, mErrorView.getPaddingTop(), padding, mErrorView.getPaddingBottom());
        mErrorView.setText(message);
        showMainView(mErrorView);
    }

    @Override
    public void setTimes(int currentTime, int totalTime,
            int trimStartTime, int trimEndTime) {
        //QTI_BEGIN: 2025-07-28 removed trimming from progress bar
        //since round watch does not support trimming.
        if ( mIsWatchScreenRound ) {
            mTimeBarRound.setDuration(totalTime);
            mTimeBarRound.setElapsedTime(currentTime);
        } else {
            mTimeBar.setTime(currentTime, totalTime, trimStartTime, trimEndTime);
        }
        //QTI_END: 2025-07-28 removed trimming from progress bar
        //since round watch does not support trimming.
    }

    public void hide() {
        mPlayPauseReplayView.setVisibility(View.INVISIBLE);
        mLoadingView.setVisibility(View.INVISIBLE);
        mBackground.setVisibility(View.INVISIBLE);
        //QTI_BEGIN: 2025-07-28 Replace linear video seekbar by circular one in round UI
        if (mIsWatchScreenRound) {
            mSeekForwardView.setVisibility(View.INVISIBLE);
            mSeekBackwardView.setVisibility(View.INVISIBLE);
            mTimeBarRound.setVisibility(View.INVISIBLE);
        } else {
            mTimeBar.setVisibility(View.INVISIBLE);
        }
        //QTI_END: 2025-07-28 Replace linear video seekbar by circular one in round UI
        setVisibility(View.INVISIBLE);
        setFocusable(true);
        requestFocus();
    }

    private void showMainView(View view) {
        mMainView = view;
        mErrorView.setVisibility(mMainView == mErrorView ? View.VISIBLE : View.INVISIBLE);
        mLoadingView.setVisibility(mMainView == mLoadingView ? View.VISIBLE : View.INVISIBLE);
        //QTI_BEGIN: 2025-09-02 to seek forward and backward for video playback
        mCentralLayout.setVisibility(
                    mMainView == mCentralLayout ? View.VISIBLE : View.INVISIBLE);
        //QTI_END: 2025-09-02 to seek forward and backward for video playback
        show();
    }

    @Override
    public void show() {
        updateViews();
        setVisibility(View.VISIBLE);
        setFocusable(false);
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        return super.onKeyDown(keyCode, event);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (super.onTouchEvent(event)) {
            return true;
        }
        return false;
    }

    // The paddings of 4 sides which covered by system components. E.g.
    // +-----------------+\
    // | Action Bar | insets.top
    // +-----------------+/
    // | |
    // | Content Area | insets.right = insets.left = 0
    // | |
    // +-----------------+\
    // | Navigation Bar | insets.bottom
    // +-----------------+/
    // Please see View.fitSystemWindows() for more details.
    private final Rect mWindowInsets = new Rect();

    @Override
    protected boolean fitSystemWindows(Rect insets) {
        // We don't set the paddings of this View, otherwise,
        // the content will get cropped outside window
        mWindowInsets.set(insets);
        return true;
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        Rect insets = mWindowInsets;
        int pl = insets.left;
        int pr = insets.right;
        int pt = insets.top;
        int pb = insets.bottom;

        int h = bottom - top;
        int w = right - left;
        boolean error = mErrorView.getVisibility() == View.VISIBLE;

        int y = h - pb;
        // Put both TimeBar and Background just above the bottom system
        // component.
        // But extend the background to the width of the screen, since we don't
        // care if it will be covered by a system component and it looks better.

        //QTI_BEGIN: 2025-07-28 background and padding are not needed in round time bar
        if ( mIsWatchScreenRound ) {
            mTimeBarRound.layout(0, 0, w, h);
        } else {
            mBackground.layout(0, y - mTimeBar.getBarHeight(), w, y);
            mTimeBar.layout(pl, y - mTimeBar.getPreferredHeight(), w - pr, y);
        }
        // Put the central linear layout in the center of the screen
        layoutCenteredView(mCentralLayout, 0, 0, w, h);
        //QTI_END: 2025-07-28 background and padding are not needed in round time bar

        if (mMainView != null) {
            layoutCenteredView(mMainView, 0, 0, w, h);
        }
    }

    private void layoutCenteredView(View view, int l, int t, int r, int b) {
        int cw = view.getMeasuredWidth();
        int ch = view.getMeasuredHeight();
        int cl = (r - l - cw) / 2;
        int ct = (b - t - ch) / 2;
        view.layout(cl, ct, cl + cw, ct + ch);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        measureChildren(widthMeasureSpec, heightMeasureSpec);
    }

    protected void updateViews() {
        mBackground.setVisibility(View.VISIBLE);
        //QTI_BEGIN: 2025-07-28 Replace linear video seekbar by circular one in round UI
        if ( mIsWatchScreenRound ) {
            mTimeBarRound.setVisibility(View.VISIBLE);
            mSeekForwardView.setVisibility(View.VISIBLE);
            mSeekBackwardView.setVisibility(View.VISIBLE);
        } else {
            mTimeBar.setVisibility(View.VISIBLE);
        }
        //QTI_END: 2025-07-28 Replace linear video seekbar by circular one in round UI
        Resources resources = getContext().getResources();
        int imageResource = R.drawable.ic_vidcontrol_reload;
        String contentDescription = resources.getString(R.string.accessibility_reload_video);
        if (mState == State.PAUSED) {
            imageResource = R.drawable.ic_vidcontrol_play;
            contentDescription = resources.getString(R.string.accessibility_play_video);
        } else if (mState == State.PLAYING) {
            imageResource = R.drawable.ic_vidcontrol_pause;
            contentDescription = resources.getString(R.string.accessibility_pause_video);
        }

        mPlayPauseReplayView.setImageResource(imageResource);
        mPlayPauseReplayView.setContentDescription(contentDescription);
        mPlayPauseReplayView.setVisibility(
                (mState != State.LOADING && mState != State.ERROR &&
                !(mState == State.ENDED && !mCanReplay))
                ? View.VISIBLE : View.GONE);
        requestLayout();
    }

    // TimeBar listener

    @Override
    public void onScrubbingStart() {
        mListener.onSeekStart();
    }

    @Override
    public void onScrubbingMove(int time) {
        mListener.onSeekMove(time);
    }

    @Override
    public void onScrubbingEnd(int time, int trimStartTime, int trimEndTime) {
        mListener.onSeekEnd(time, trimStartTime, trimEndTime);
    }
}
