package com.example.walkingmate;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;

import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.utils.ViewPortHandler;

public class CustomPieChart extends PieChart {

    private Paint linePaint;

    public CustomPieChart(Context context) {
        super(context);
        init();
    }

    public CustomPieChart(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public void init() {
        linePaint = new Paint();
        linePaint.setColor(Color.RED); // 선 색상 설정
        linePaint.setStrokeWidth(50f); // 선 두께 설정
        linePaint.setStyle(Paint.Style.STROKE);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (getData() != null && getData().getEntryCount() > 0) {
            ViewPortHandler viewPortHandler = getViewPortHandler();
            float centerX = viewPortHandler.getChartWidth() / 2f;
            float centerY = viewPortHandler.getChartHeight() / 2f;
            float radius = getRadius();

            // 시작점으로부터의 선을 그립니다
            canvas.drawLine(centerX, centerY - radius, centerX, centerY + radius, linePaint);
        }
    }
}