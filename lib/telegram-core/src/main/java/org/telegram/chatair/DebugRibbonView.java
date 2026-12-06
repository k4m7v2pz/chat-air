package org.telegram.chatair;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;

import org.telegram.messenger.AndroidUtilities;

/**
 * debug 构建的界面角标：右上角一条 45° 红色横幅，写着 DEBUG。
 * 由 R.bool.showDebugRibbon 控制，正常 release 构建不会出现。
 * 不拦截触摸，位于其上层的按钮照常可以点。
 */
@SuppressLint("ViewConstructor")
public class DebugRibbonView extends View {

    private final Paint bandPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF band = new RectF();

    public DebugRibbonView(Context context) {
        super(context);
        bandPaint.setColor(0xFFE53935);
        textPaint.setColor(0xFFFFFFFF);
        textPaint.setTypeface(Typeface.DEFAULT_BOLD);
        textPaint.setTextAlign(Paint.Align.CENTER);
        setClickable(false);
        setFocusable(false);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        final int w = getWidth();
        final float bandH = AndroidUtilities.dp(16);
        final float textSize = AndroidUtilities.dp(9);
        textPaint.setTextSize(textSize);
        canvas.save();
        canvas.rotate(-45, w, 0);
        band.set(w - w, -bandH / 2f, w, bandH / 2f);
        canvas.drawRect(band, bandPaint);
        canvas.drawText("DEBUG", w / 2f, textSize * 0.36f, textPaint);
        canvas.restore();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        return false;
    }
}
