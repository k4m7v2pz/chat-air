package org.telegram.chatair;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;

/**
 * debug 构建的界面角标：右上角一条 45° 红色横幅，写着 DEBUG。
 * 由 R.bool.showDebugRibbon 控制，正常 release 构建不会出现。
 * 横幅两端故意画出控件边界，靠裁切形成梯形，观感与 debug 启动图标一致。
 * 不拦截触摸，位于其上层的按钮照常可以点。
 */
@SuppressLint("ViewConstructor")
public class DebugRibbonView extends View {

    private static final float COS45 = 0.70710678f;

    private final Paint bandPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path bandPath = new Path();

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
        final float size = Math.min(getWidth(), getHeight());
        if (size <= 0) {
            return;
        }
        // 贴住控件右上角的正方形，横幅斜向压在这个角上
        final float cx = getWidth() - size / 2f;
        final float cy = size / 2f;
        final float offset = 0.35f * size;      // 中心到横幅中线
        final float thickness = 0.15f * size;
        final float halfLen = 1.2f * size;      // 故意超出控件，交给裁切

        final float mx = cx + offset * COS45;
        final float my = cy - offset * COS45;
        final float ux = COS45, uy = COS45;     // 沿横幅方向（右下）
        final float nx = COS45, ny = -COS45;    // 指向角外（右上）

        bandPath.reset();
        bandPath.moveTo(mx - ux * halfLen + nx * thickness / 2f, my - uy * halfLen + ny * thickness / 2f);
        bandPath.lineTo(mx + ux * halfLen + nx * thickness / 2f, my + uy * halfLen + ny * thickness / 2f);
        bandPath.lineTo(mx + ux * halfLen - nx * thickness / 2f, my + uy * halfLen - ny * thickness / 2f);
        bandPath.lineTo(mx - ux * halfLen - nx * thickness / 2f, my - uy * halfLen - ny * thickness / 2f);
        bandPath.close();
        canvas.drawPath(bandPath, bandPaint);

        textPaint.setTextSize(0.11f * size);
        canvas.save();
        canvas.rotate(45, mx, my);              // 文字顺时针 45°，与横幅同向
        canvas.drawText("DEBUG", mx, my - (textPaint.descent() + textPaint.ascent()) / 2f, textPaint);
        canvas.restore();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        return false;
    }
}