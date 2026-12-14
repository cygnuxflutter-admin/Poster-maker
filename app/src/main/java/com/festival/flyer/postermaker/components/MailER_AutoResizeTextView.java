package com.festival.flyer.postermaker.components;

import android.annotation.TargetApi;
import android.content.Context;
import android.content.res.Resources;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.text.Layout.Alignment;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.method.TransformationMethod;
import android.util.AttributeSet;
import android.util.TypedValue;

import androidx.appcompat.widget.AppCompatTextView;

public class MailER_AutoResizeTextView extends AppCompatTextView {
    public static String fwsfwf = "V1";
    private static final int NO_LINE_LIMIT = -1;
    private final RectF _availableSpaceRect;
    private boolean _initialized;
    private int _maxLines;
    private float _maxTextSize;
    private float _minTextSize;
    private TextPaint _paint;
    private final SizeTester _sizeTester;
    private float _spacingAdd;
    private float _spacingMult;
    private int _widthLimit;

    private interface SizeTester {
        int onTestSize(int i, RectF rectF);
    }

    public MailER_AutoResizeTextView(Context context) {
        this(context, null, 16842884);
    }

    public MailER_AutoResizeTextView(Context context, AttributeSet attrs) {
        this(context, attrs, 16842884);
    }

    public MailER_AutoResizeTextView(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
        this._availableSpaceRect = new RectF();
        this._spacingMult = 1.0f;
        this._spacingAdd = 0.0f;
        this._initialized = false;
        this._minTextSize = TypedValue.applyDimension(2, 12.0f, getResources().getDisplayMetrics());
        this._maxTextSize = getTextSize();
        this._paint = new TextPaint(getPaint());
        if (this._maxLines == 0) {
            this._maxLines = NO_LINE_LIMIT;
        }
        this._sizeTester = new SizeTester() {
            final RectF textRect = new RectF();

            @TargetApi(16)
            public int onTestSize(int suggestedSize, RectF availableSpace) {
                String text;
                MailER_AutoResizeTextView.this._paint.setTextSize((float) suggestedSize);
                TransformationMethod transformationMethod = MailER_AutoResizeTextView.this.getTransformationMethod();
                if (transformationMethod != null) {
                    text = transformationMethod.getTransformation(MailER_AutoResizeTextView.this.getText(), MailER_AutoResizeTextView.this).toString();
                } else {
                    text = MailER_AutoResizeTextView.this.getText().toString();
                }
                if (MailER_AutoResizeTextView.this.getMaxLines() == 1) {
                    this.textRect.bottom = MailER_AutoResizeTextView.this._paint.getFontSpacing();
                    this.textRect.right = MailER_AutoResizeTextView.this._paint.measureText(text);
                } else {
                    StaticLayout layout = new StaticLayout(text, MailER_AutoResizeTextView.this._paint, MailER_AutoResizeTextView.this._widthLimit, Alignment.ALIGN_NORMAL, MailER_AutoResizeTextView.this._spacingMult, MailER_AutoResizeTextView.this._spacingAdd, true);
                    if (MailER_AutoResizeTextView.this.getMaxLines() != MailER_AutoResizeTextView.NO_LINE_LIMIT && layout.getLineCount() > MailER_AutoResizeTextView.this.getMaxLines()) {
                        return 1;
                    }
                    this.textRect.bottom = (float) layout.getHeight();
                    int maxWidth = MailER_AutoResizeTextView.NO_LINE_LIMIT;
                    int lineCount = layout.getLineCount();
                    for (int i = 0; i < lineCount; i++) {
                        int end = layout.getLineEnd(i);
                        if (i < lineCount + MailER_AutoResizeTextView.NO_LINE_LIMIT && end > 0 && !MailER_AutoResizeTextView.this.isValidWordWrap(text.charAt(end + MailER_AutoResizeTextView.NO_LINE_LIMIT), text.charAt(end))) {
                            return 1;
                        }
                        if (((float) maxWidth) < layout.getLineRight(i) - layout.getLineLeft(i)) {
                            maxWidth = ((int) layout.getLineRight(i)) - ((int) layout.getLineLeft(i));
                        }
                    }
                    this.textRect.right = (float) maxWidth;
                }
                this.textRect.offsetTo(0.0f, 0.0f);
                if (availableSpace.contains(this.textRect)) {
                    return MailER_AutoResizeTextView.NO_LINE_LIMIT;
                }
                return 1;
            }
        };
        this._initialized = true;
    }

    public boolean isValidWordWrap(char before, char after) {
        return before == ' ' || before == '-';
    }

    public void setAllCaps(boolean allCaps) {
        super.setAllCaps(allCaps);
        adjustTextSize();
    }

    public void setTypeface(Typeface tf) {
        super.setTypeface(tf);
        resetWordSafeMax(); // a new font can change where lines break
        adjustTextSize();
    }

    public void setTextSize(float size) {
        this._maxTextSize = size;
        adjustTextSize();
    }

    public void setMaxLines(int maxLines) {
        super.setMaxLines(maxLines);
        this._maxLines = maxLines;
        adjustTextSize();
    }

    public int getMaxLines() {
        return this._maxLines;
    }

    public void setSingleLine() {
        super.setSingleLine();
        this._maxLines = 1;
        adjustTextSize();
    }

    public void setSingleLine(boolean singleLine) {
        super.setSingleLine(singleLine);
        if (singleLine) {
            this._maxLines = 1;
        } else {
            this._maxLines = NO_LINE_LIMIT;
        }
        adjustTextSize();
    }

    public void setLines(int lines) {
        super.setLines(lines);
        this._maxLines = lines;
        adjustTextSize();
    }

    public void setTextSize(int unit, float size) {
        Resources r;
        Context c = getContext();
        if (c == null) {
            r = Resources.getSystem();
        } else {
            r = c.getResources();
        }
        this._maxTextSize = TypedValue.applyDimension(unit, size, r.getDisplayMetrics());
        adjustTextSize();
    }

    public void setLineSpacing(float add, float mult) {
        super.setLineSpacing(add, mult);
        this._spacingMult = mult;
        this._spacingAdd = add;
    }

    public void setMinTextSize(float minTextSize) {
        this._minTextSize = minTextSize;
        adjustTextSize();
    }

    private void adjustTextSize() {
//        if (this._initialized) {
//            int startSize = (int) this._minTextSize;
//            int heightLimit = (getMeasuredHeight() - getCompoundPaddingBottom()) - getCompoundPaddingTop();
//            this._widthLimit = (getMeasuredWidth() - getCompoundPaddingLeft()) - getCompoundPaddingRight();
//            if (this._widthLimit > 0) {
//                this._paint = new TextPaint(getPaint());
//                this._availableSpaceRect.right = (float) this._widthLimit;
//                this._availableSpaceRect.bottom = (float) heightLimit;
//                superSetTextSize(startSize);
//            }
//        }
    }

    private void superSetTextSize(int startSize) {
        super.setTextSize(0, (float) binarySearch(startSize, (int) this._maxTextSize, this._sizeTester, this._availableSpaceRect));
    }

    private int binarySearch(int start, int end, SizeTester sizeTester, RectF availableSpace) {
//        int lastBest = start;
//        int lo = start;
//        int hi = end + NO_LINE_LIMIT;
//        while (lo <= hi) {
//            int i = (lo + hi) >>> 1;
//            int midValCmp = sizeTester.onTestSize(i, availableSpace);
//            if (midValCmp < 0) {
//                lastBest = lo;
//                lo = i + 1;
//            } else if (midValCmp <= 0) {
//                return i;
//            } else {
//                hi = i + NO_LINE_LIMIT;
//                lastBest = hi;
//            }
//        }
        return 0;
    }

    // ---- Word-safe auto-size -------------------------------------------------------------------------------
    // Android's uniform auto-size picks the largest size that fits the box, even when that splits a word across
    // two lines ("CONFIDEN" / "CE"). When enabled, after each layout we check for a break inside a word and, if
    // found, lower the allowed maximum a little and let auto-size run again, down to the minimum size.
    private int wordSafeMinPx = 0;      // 0 = feature off
    private int wordSafeFullMaxPx = 0;
    private int wordSafeCurrentMaxPx = 0;
    private boolean wordSafeShrinkPending = false;

    public void enableWordSafeAutoSize(int minDp, int maxDp) {
        float d = getResources().getDisplayMetrics().density;
        wordSafeMinPx = Math.max(1, Math.round(minDp * d));
        wordSafeFullMaxPx = Math.max(wordSafeMinPx + 2, Math.round(maxDp * d));
        applyWordSafeMax(wordSafeFullMaxPx);
    }

    private void applyWordSafeMax(int maxPx) {
        if (wordSafeMinPx <= 0 || maxPx <= wordSafeMinPx) return;
        wordSafeCurrentMaxPx = maxPx;
        androidx.core.widget.TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(
                this, wordSafeMinPx, maxPx, 1, TypedValue.COMPLEX_UNIT_PX);
    }

    private void resetWordSafeMax() {
        if (wordSafeMinPx > 0 && wordSafeCurrentMaxPx != wordSafeFullMaxPx) {
            applyWordSafeMax(wordSafeFullMaxPx);
        }
    }

    private static boolean hasBreakInsideWord(android.text.Layout layout) {
        CharSequence t = layout.getText();
        for (int i = 0; i < layout.getLineCount() - 1; i++) {
            int end = layout.getLineEnd(i);
            if (end > 0 && end < t.length()
                    && Character.isLetterOrDigit(t.charAt(end - 1))
                    && Character.isLetterOrDigit(t.charAt(end))) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        if (wordSafeMinPx <= 0 || wordSafeShrinkPending) return;
        android.text.Layout layout = getLayout();
        if (layout == null || !hasBreakInsideWord(layout)) return;
        int current = (int) getTextSize();
        int next = current - Math.max(1, Math.round(current * 0.06f));
        if (next <= wordSafeMinPx) return; // at the minimum: a single word wider than the box has to break
        wordSafeShrinkPending = true;
        post(() -> {
            wordSafeShrinkPending = false;
            applyWordSafeMax(next);
            requestLayout(); // auto-size changes the size without a new layout pass; force one so we re-check
        });
    }

    protected void onTextChanged(CharSequence text, int start, int before, int after) {
        super.onTextChanged(text, start, before, after);
        resetWordSafeMax();
        adjustTextSize();
    }

    protected void onSizeChanged(int width, int height, int oldwidth, int oldheight) {
        super.onSizeChanged(width, height, oldwidth, oldheight);
        if (width != oldwidth || height != oldheight) {
            resetWordSafeMax();
            adjustTextSize();
        }
    }
}
