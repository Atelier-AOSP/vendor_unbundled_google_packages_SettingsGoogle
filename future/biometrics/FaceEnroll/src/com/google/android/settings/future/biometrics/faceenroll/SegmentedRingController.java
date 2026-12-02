/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.future.biometrics.faceenroll;

import android.content.Context;
import android.graphics.Canvas;
import android.hardware.face.FaceEnrollStages;
import android.util.Log;

import com.google.android.settings.biometrics.face.Utils;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/**
 * Multi-angle progress ring: one segment per head position on each side, filled as positions are
 * captured and highlighted in the direction the user has to move.
 */
public class SegmentedRingController implements TrafficLightDrawable.Listener {
    private static final String TAG = "FaceEnroll/SegmentedRingController";

    private static final int TICKS_PER_SEGMENT = 24;
    private static final int ERROR_FRAME_WINDOW = 7;
    private static final int MIN_ERROR_FRAMES = 5;

    private final int mNumYPositions;
    private final List<RingSegment> mRingSegments;
    private final ArrayDeque<Boolean> mErrorFrameQueue;
    private int mLastKnownYIndex = TrafficLightDrawable.Y_INDEX_UNKNOWN;
    private int mErrorFrameCount = 0;

    SegmentedRingController(Context context, int paddingDp, int numYPositions) {
        mNumYPositions = numYPositions;
        final int paddingPx = (int) Utils.dpToPx(context, paddingDp);
        final int numSegments = numYPositions * 2;
        final float sweepAngle = 360f / numSegments;
        mRingSegments = new ArrayList<>(numSegments);
        for (int i = 0; i < numSegments; i++) {
            mRingSegments.add(
                    new RingSegment(
                            context, paddingPx, sweepAngle * i, sweepAngle, TICKS_PER_SEGMENT));
        }
        mErrorFrameQueue = new ArrayDeque<>(ERROR_FRAME_WINDOW);
        for (int i = 0; i < ERROR_FRAME_WINDOW; i++) {
            mErrorFrameQueue.add(false);
        }
    }

    @Override
    public void onAnimationUpdate(long totalTime, long deltaTime) {}

    @Override
    public void onDraw(Canvas canvas) {
        // Enrolled segments are drawn last so that they stay on top.
        for (RingSegment segment : mRingSegments) {
            if (!segment.isPreviouslyEnrolled()) {
                segment.draw(canvas);
            }
        }
        for (RingSegment segment : mRingSegments) {
            if (segment.isPreviouslyEnrolled()) {
                segment.draw(canvas);
            }
        }
    }

    @Override
    public void onStageChanged(int oldStage, int newStage) {
        if (newStage == FaceEnrollStages.FIRST_FRAME_RECEIVED
                || newStage == FaceEnrollStages.WAITING_FOR_CENTERING) {
            for (RingSegment segment : mRingSegments) {
                segment.animateToIdle();
            }
        } else if (newStage == FaceEnrollStages.ENROLLMENT_FINISHED) {
            for (RingSegment segment : mRingSegments) {
                segment.startFinishing();
            }
        }
    }

    @Override
    public void onUserAcquired(int yIndex) {
        enqueueFrame(false);
        for (RingSegment segment : mRingSegments) {
            if (segment.isPreviouslyEnrolled()) {
                segment.animateToEnrolled(RingSegment.FILL_UNIFORM);
            } else {
                segment.animateToIdle();
            }
        }
        if (yIndex == TrafficLightDrawable.Y_INDEX_UNKNOWN) {
            yIndex = mLastKnownYIndex;
        }
        if (yIndex < 0 || yIndex >= mNumYPositions) {
            Log.e(TAG, "Invalid yIndex: " + yIndex);
            return;
        }
        final int rightId = yIndex;
        final int leftId = mRingSegments.size() - yIndex - 1;
        Log.d(TAG, "acquired, yIndex: " + yIndex + ", rightId: " + rightId + ", leftId: " + leftId);
        final int rightFillType = getRingSegmentFillType(yIndex, true);
        final int leftFillType = getRingSegmentFillType(yIndex, false);
        mRingSegments.get(rightId).animateToEnrolled(rightFillType);
        mRingSegments.get(leftId).animateToEnrolled(leftFillType);
        mLastKnownYIndex = yIndex;
    }

    @Override
    public void onUserNotDetected() {
        enqueueFrame(true);
        if (isPersistentError()) {
            showGeneralError();
        }
    }

    @Override
    public void onUserTooHigh() {
        enqueueFrame(true);
        if (isPersistentError()) {
            showDirectedError(0, mRingSegments.size() - 1);
        }
    }

    @Override
    public void onUserTooLow() {
        enqueueFrame(true);
        if (isPersistentError()) {
            final int bottom = mRingSegments.size() / 2;
            showDirectedError(bottom - 1, bottom);
        }
    }

    @Override
    public void onUserTooLeft() {
        enqueueFrame(true);
        if (isPersistentError()) {
            final int left = mRingSegments.size() * 3 / 4;
            showDirectedError(left - 1, left, left + 1);
        }
    }

    @Override
    public void onUserTooRight() {
        enqueueFrame(true);
        if (isPersistentError()) {
            final int right = mRingSegments.size() / 4;
            showDirectedError(right - 1, right, right + 1);
        }
    }

    private int getRingSegmentFillType(int yIndex, boolean isRightSide) {
        if (mLastKnownYIndex == TrafficLightDrawable.Y_INDEX_UNKNOWN) {
            return RingSegment.FILL_OUTWARD;
        }
        if (mLastKnownYIndex < yIndex) {
            return isRightSide ? RingSegment.FILL_CLOCKWISE : RingSegment.FILL_COUNTERCLOCKWISE;
        }
        if (mLastKnownYIndex > yIndex) {
            return isRightSide ? RingSegment.FILL_COUNTERCLOCKWISE : RingSegment.FILL_CLOCKWISE;
        }
        return RingSegment.FILL_OUTWARD;
    }

    private void showGeneralError() {
        for (RingSegment segment : mRingSegments) {
            segment.animateToError(true);
        }
    }

    private void showDirectedError(int first, int second) {
        showDirectedError(first, second, second);
    }

    private void showDirectedError(int first, int second, int third) {
        for (int i = 0; i < mRingSegments.size(); i++) {
            mRingSegments.get(i).animateToError(i == first || i == second || i == third);
        }
    }

    private void enqueueFrame(boolean isError) {
        if (!mErrorFrameQueue.isEmpty() && mErrorFrameQueue.removeFirst()) {
            mErrorFrameCount--;
        }
        mErrorFrameQueue.addLast(isError);
        if (isError) {
            mErrorFrameCount++;
        }
    }

    private boolean isPersistentError() {
        return mErrorFrameCount >= MIN_ERROR_FRAMES;
    }
}
