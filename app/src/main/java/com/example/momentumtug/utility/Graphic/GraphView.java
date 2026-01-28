package com.example.momentumtug.utility.Graphic;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

import java.util.List;

/**
 * A simple custom view to render a time-series graph.
 */
public class GraphView extends View {
    private List<TimeSeriesPoint> points;
    private final Paint linePaint = new Paint();
    private final Paint axisPaint = new Paint();

    public GraphView(Context context, AttributeSet attrs) {
        super(context, attrs);
        linePaint.setColor(Color.BLUE);
        linePaint.setStrokeWidth(4f);
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setAntiAlias(true);

        axisPaint.setColor(Color.BLACK);
        axisPaint.setStrokeWidth(2f);
    }

    public void setData(List<TimeSeriesPoint> points) {
        this.points = points;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (points == null || points.isEmpty()) return;

        float width = getWidth();
        float height = getHeight();
        float padding = 40f;

        // Draw Axes
        canvas.drawLine(padding, height - padding, width - padding, height - padding, axisPaint); // X
        canvas.drawLine(padding, padding, padding, height - padding, axisPaint); // Y

        float chartWidth = width - 2 * padding;
        float chartHeight = height - 2 * padding;

        Path path = new Path();
        float minTime = points.get(0).getTime();
        float maxTime = points.get(points.size() - 1).getTime();
        float timeRange = maxTime - minTime;

        for (int i = 0; i < points.size(); i++) {
            TimeSeriesPoint p = points.get(i);
            float x = padding + ((p.getTime() - minTime) / timeRange) * chartWidth;
            // Y is normalized [0,1], we invert it for screen coordinates
            float y = (height - padding) - (p.getValue() * chartHeight);

            if (i == 0) path.moveTo(x, y);
            else path.lineTo(x, y);
        }
        canvas.drawPath(path, linePaint);
    }
}
