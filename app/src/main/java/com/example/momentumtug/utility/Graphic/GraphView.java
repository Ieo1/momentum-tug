package com.example.momentumtug.utility.Graphic;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/**
 * A simple custom view to render a time-series graph with highlighted points.
 */
public class GraphView extends View {
    private List<TimeSeriesPoint> points;
    private List<TimeSeriesPoint> highlightedPoints = new ArrayList<>();
    private final Paint linePaint = new Paint();
    private final Paint axisPaint = new Paint();
    private final Paint pointPaint = new Paint();
    private final Paint textPaint = new Paint();

    public GraphView(Context context, AttributeSet attrs) {
        super(context, attrs);
        linePaint.setColor(Color.BLUE);
        linePaint.setStrokeWidth(4f);
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setAntiAlias(true);

        axisPaint.setColor(Color.BLACK);
        axisPaint.setStrokeWidth(2f);

        pointPaint.setColor(Color.RED);
        pointPaint.setStyle(Paint.Style.FILL);
        pointPaint.setAntiAlias(true);

        textPaint.setColor(Color.BLACK);
        textPaint.setTextSize(30f);
        textPaint.setAntiAlias(true);
    }

    public void setData(List<TimeSeriesPoint> points) {
        this.points = points;
        invalidate();
    }

    public void setHighlightedPoints(List<TimeSeriesPoint> highlighted) {
        this.highlightedPoints = highlighted;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (points == null || points.isEmpty()) return;

        float width = getWidth();
        float height = getHeight();
        float padding = 60f;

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
            float y = (height - padding) - (p.getValue() * chartHeight);

            if (i == 0) path.moveTo(x, y);
            else path.lineTo(x, y);
        }
        canvas.drawPath(path, linePaint);

        // Draw highlighted points
        if (highlightedPoints != null) {
            String[] labels = {"Início", "Fim", "G0", "Pico 1", "Pico 2"};
            for (int i = 0; i < highlightedPoints.size(); i++) {
                TimeSeriesPoint p = highlightedPoints.get(i);
                if (p == null) continue;
                
                float x = padding + ((p.getTime() - minTime) / timeRange) * chartWidth;
                float y = (height - padding) - (p.getValue() * chartHeight);
                
                canvas.drawCircle(x, y, 12f, pointPaint);
                if (i < labels.length) {
                    canvas.drawText(labels[i], x + 10, y - 10, textPaint);
                }
            }
        }
    }
}
