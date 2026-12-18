/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.lineageparts.notificationlight;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.util.AttributeSet;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.lineageos.lineageparts.R;

import java.util.ArrayList;
import java.util.List;

/** Places the preset buttons and their legend around the notification color picker. */
public final class PulseColorPickerLayout extends ViewGroup {
    private static final int DOT_RADIUS_DP = 6;
    private static final int TOUCH_RADIUS_DP = 24;
    private static final int PRESET_GUTTER_DP = 40;
    private static final int SWATCH_WIDTH_DP = 48;
    private static final int SWATCH_HEIGHT_DP = 16;
    private static final int SWATCH_MARGIN_DP = 12;

    private final List<PresetButton> mPresets = new ArrayList<>();
    private LinearLayout mFooter;
    private TextView mLegend;
    private ColorPickerView mPicker;
    private int mLeadingInset;
    private int mFooterLeft;
    private int mDotOffset;

    public PulseColorPickerLayout(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    protected void onFinishInflate() {
        super.onFinishInflate();
        mFooter = findViewById(R.id.pulse_color_footer);
        mLegend = findViewById(R.id.pulse_color_presets_legend);
        mPicker = findViewById(R.id.color_picker_view);
    }

    void showPresets(ColorPanelView swatch, int leadingInset) {
        mLeadingInset = leadingInset;
        ((ViewGroup) swatch.getParent()).removeView(swatch);
        final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                dp(SWATCH_WIDTH_DP), dp(SWATCH_HEIGHT_DP));
        params.setMarginEnd(dp(SWATCH_MARGIN_DP));
        mFooter.addView(swatch, 0, params);

        final GradientDrawable marker = new GradientDrawable();
        marker.setShape(GradientDrawable.OVAL);
        marker.setColor(mLegend.getCurrentTextColor());
        marker.setBounds(0, 0, dp(2 * DOT_RADIUS_DP), dp(2 * DOT_RADIUS_DP));
        mLegend.setCompoundDrawablesRelative(marker, null, null, null);

        addPreset(Color.RED, 360, R.string.pulse_color_red);
        addPreset(Color.MAGENTA, 300, R.string.pulse_color_magenta);
        addPreset(Color.BLUE, 240, R.string.pulse_color_blue);
        addPreset(Color.CYAN, 180, R.string.pulse_color_cyan);
        addPreset(Color.GREEN, 120, R.string.pulse_color_green);
        addPreset(Color.YELLOW, 60, R.string.pulse_color_yellow);
        addPreset(Color.WHITE, 0, R.string.pulse_color_white);
        mFooter.setVisibility(VISIBLE);
    }

    private void addPreset(int color, int hue, int description) {
        final PresetButton button = new PresetButton(getContext(), color, hue);
        button.setContentDescription(getResources().getString(description));
        button.setOnClickListener(view -> {
            mPicker.requestFocus();
            mPicker.selectPreset(color, hue);
        });
        mPresets.add(button);
        addView(button, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        final boolean showPresets = !mPresets.isEmpty();
        mPicker.setPresetGutterWidth(showPresets ? dp(PRESET_GUTTER_DP) : 0);
        measureChild(mPicker, widthMeasureSpec, heightMeasureSpec);
        int footerHeight = 0;
        if (showPresets) {
            measureFooter(widthMeasureSpec);
            footerHeight = mFooter.getMeasuredHeight();
            if (MeasureSpec.getMode(heightMeasureSpec) != MeasureSpec.UNSPECIFIED
                    && mPicker.getMeasuredHeight() + footerHeight
                            > MeasureSpec.getSize(heightMeasureSpec)) {
                final LayoutParams pickerParams = mPicker.getLayoutParams();
                mPicker.measure(getChildMeasureSpec(widthMeasureSpec, 0, pickerParams.width),
                        getChildMeasureSpec(heightMeasureSpec, footerHeight, pickerParams.height));
                measureFooter(widthMeasureSpec);
                footerHeight = mFooter.getMeasuredHeight();
            }
        }
        final int width = resolveSize(mPicker.getMeasuredWidth(), widthMeasureSpec);
        final int height = resolveSize(mPicker.getMeasuredHeight() + footerHeight,
                heightMeasureSpec);
        setMeasuredDimension(width, height);
    }

    private int getMapLeft() {
        return Math.round(mPicker.getSatValBounds().left - ColorPickerView.BORDER_WIDTH_PX);
    }

    private void measureFooter(int widthMeasureSpec) {
        measurePresets();
        final PresetButton first = mPresets.get(0);
        final int dotsRight = Math.round(first.mBounds.exactCenterX() + first.mDotRadius);
        final int mapLeft = getMapLeft();
        final int paintedWidth = Math.max(0, dotsRight - mapLeft);
        final int width = resolveSize(mPicker.getMeasuredWidth(), widthMeasureSpec);
        final int centeredLeft = (width - paintedWidth) / 2;
        // Keep the dots at the old centered position while aligning the map with the title.
        mDotOffset = centeredLeft - mapLeft;
        mFooterLeft = Math.min(mLeadingInset, centeredLeft);
        final int footerWidth = paintedWidth + centeredLeft - mFooterLeft;
        mFooter.measure(MeasureSpec.makeMeasureSpec(footerWidth, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
    }

    private void measurePresets() {
        final RectF hueBar = mPicker.getHueBounds();
        final int width = mPicker.getMeasuredWidth();
        final int height = mPicker.getMeasuredHeight();
        final int touchRadius = dp(TOUCH_RADIUS_DP);
        final int gutterLeft = (int) Math.ceil(hueBar.right);
        final int centerX = (gutterLeft + width) / 2;
        for (int i = 0; i < mPresets.size(); i++) {
            final PresetButton button = mPresets.get(i);
            final float centerY = getPresetY(hueBar, button.mHue);
            int hitTop = Math.max(0, (int) (centerY - touchRadius));
            int hitBottom = Math.min(height, (int) Math.ceil(centerY + touchRadius));
            // Divide overlapping hit areas midway between adjacent hue presets.
            if (i > 0) {
                final float previousY = getPresetY(hueBar, mPresets.get(i - 1).mHue);
                hitTop = Math.max(hitTop, (int) ((previousY + centerY) / 2));
            }
            if (i + 1 < mPresets.size()) {
                final float nextY = getPresetY(hueBar, mPresets.get(i + 1).mHue);
                hitBottom = Math.min(hitBottom, (int) ((nextY + centerY) / 2));
            }

            button.mBounds.set(Math.max(gutterLeft, centerX - touchRadius), hitTop,
                    Math.min(width, centerX + touchRadius), hitBottom);
            button.mDotY = centerY - hitTop;
            button.measure(MeasureSpec.makeMeasureSpec(button.mBounds.width(), MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(button.mBounds.height(), MeasureSpec.EXACTLY));
        }
    }

    private static float getPresetY(RectF hueBar, int hue) {
        return hueBar.top + hueBar.height() * (360 - hue) / 360f;
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        int pickerLeft = (getWidth() - mPicker.getMeasuredWidth()) / 2;
        final int pickerBottom = mPicker.getMeasuredHeight();
        if (!mPresets.isEmpty()) {
            final int footerWidth = mFooter.getMeasuredWidth();
            pickerLeft = mFooterLeft - getMapLeft();
            mFooter.layout(mFooterLeft, pickerBottom, mFooterLeft + footerWidth,
                    pickerBottom + mFooter.getMeasuredHeight());
        }
        mPicker.layout(pickerLeft, 0, pickerLeft + mPicker.getMeasuredWidth(), pickerBottom);
        for (PresetButton button : mPresets) {
            final Rect bounds = button.mBounds;
            button.layout(mDotOffset + bounds.left, bounds.top,
                    mDotOffset + bounds.right, bounds.bottom);
        }
    }

    private int dp(int size) {
        return Math.round(size * getResources().getDisplayMetrics().density);
    }

    private static final class PresetButton extends ImageButton {
        private final Rect mBounds = new Rect();
        private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int mColor;
        private final int mHue;
        private final float mDotRadius;
        private float mDotY;

        PresetButton(Context context, int color, int hue) {
            super(context);
            mColor = color;
            mHue = hue;
            mDotRadius = DOT_RADIUS_DP * getResources().getDisplayMetrics().density;
            setBackground(null);
            setFocusable(true);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            final float centerX = getWidth() / 2f;
            mPaint.setColor(ColorPickerView.BORDER_COLOR);
            canvas.drawCircle(centerX, mDotY, mDotRadius, mPaint);
            mPaint.setColor(mColor);
            canvas.drawCircle(centerX, mDotY, mDotRadius - ColorPickerView.BORDER_WIDTH_PX, mPaint);
        }
    }
}
