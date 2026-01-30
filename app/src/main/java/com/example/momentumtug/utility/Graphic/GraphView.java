package com.example.momentumtug.utility.Graphic;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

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
    private final Paint gridPaint = new Paint();
    private final Paint titlePaint = new Paint();

    public GraphView(Context context, AttributeSet attrs) {
        super(context, attrs);
        linePaint.setColor(Color.BLUE);
        linePaint.setStrokeWidth(4f);
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setAntiAlias(true);

        axisPaint.setColor(Color.BLACK);
        axisPaint.setStrokeWidth(3f);

        pointPaint.setColor(Color.RED);
        pointPaint.setStrokeWidth(3f);
        pointPaint.setStyle(Paint.Style.STROKE);
        // Aplica o efeito de linha tracejada/pontilhada
        pointPaint.setPathEffect(new DashPathEffect(new float[]{10, 10}, 0));
        pointPaint.setAntiAlias(true);

        textPaint.setColor(Color.BLACK);
        textPaint.setTextSize(24f);
        textPaint.setAntiAlias(true);

        gridPaint.setColor(Color.LTGRAY);
        gridPaint.setStrokeWidth(1f);

        titlePaint.setColor(Color.BLACK);
        titlePaint.setTextSize(28f);
        titlePaint.setFakeBoldText(true);
        titlePaint.setAntiAlias(true);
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
        float paddingLeft = 160f;
        float paddingBottom = 140f;
        float paddingTop = 60f;
        float paddingRight = 60f;

        float chartWidth = width - paddingLeft - paddingRight;
        float chartHeight = height - paddingTop - paddingBottom;

        float minTime = points.get(0).getTime();
        float maxTime = points.get(points.size() - 1).getTime();
        float timeRange = maxTime - minTime;
        float centerY = paddingTop + chartHeight / 2;

        // Draw Y Axis markers and labels (0.0 to 1.0 with 0.1 interval)
        textPaint.setTextAlign(Paint.Align.RIGHT);
        for (float i = 0; i <= 1.01f; i += 0.1f) {
            float y = (height - paddingBottom) - (i * chartHeight);
            // Grid line
            canvas.drawLine(paddingLeft, y, width - paddingRight, y, gridPaint);
            // Tick and text
            canvas.drawLine(paddingLeft - 10, y, paddingLeft, y, axisPaint);
            canvas.drawText(String.format(Locale.US, "%.1f", i), paddingLeft - 20, y + 8, textPaint);
        }
        textPaint.setTextAlign(Paint.Align.LEFT);

        // Draw Y Axis title (Amplitude (rad/s)) - Fixed Overlap
        canvas.save();
        float titleX = 50f;
        canvas.rotate(-90, titleX, centerY);
        String yTitle = "Amplitude (rad/s)";
        float yTitleWidth = titlePaint.measureText(yTitle);
        // Centering text vertically on Y axis
        canvas.drawText(yTitle, titleX - yTitleWidth / 2, centerY, titlePaint);
        canvas.restore();

        // Draw X Axis markers and labels (intervals of 1 second = 1000ms)
        float startSec = (float) Math.ceil(minTime / 1000.0) * 1000;
        for (float t = startSec; t <= maxTime; t += 1000) {
            float x = paddingLeft + ((t - minTime) / timeRange) * chartWidth;
            // Tick
            canvas.drawLine(x, height - paddingBottom, x, height - paddingBottom + 10, axisPaint);
            // Label
            String label = String.format(Locale.US, "%.0f", t / 1000.0);
            float textWidth = textPaint.measureText(label);
            canvas.drawText(label, x - textWidth / 2, height - paddingBottom + 40, textPaint);
        }

        // Draw X Axis title (Tempo (s))
        String xTitle = "Tempo (s)";
        float xTitleWidth = titlePaint.measureText(xTitle);
        canvas.drawText(xTitle, paddingLeft + chartWidth / 2 - xTitleWidth / 2, height - 20, titlePaint);

        // Draw Main Axes
        canvas.drawLine(paddingLeft, height - paddingBottom, width - paddingRight, height - paddingBottom, axisPaint); // X
        canvas.drawLine(paddingLeft, paddingTop, paddingLeft, height - paddingBottom, axisPaint); // Y

        // Draw Main Data Path
        Path path = new Path();
        for (int i = 0; i < points.size(); i++) {
            TimeSeriesPoint p = points.get(i);
            float x = paddingLeft + ((p.getTime() - minTime) / timeRange) * chartWidth;
            float y = (height - paddingBottom) - (p.getValue() * chartHeight);

            if (i == 0) path.moveTo(x, y);
            else path.lineTo(x, y);
        }
        canvas.drawPath(path, linePaint);

        // Draw highlighted points as vertical dashed lines
        if (highlightedPoints != null) {
            String[] labels = {"Início", "Fim", "G0", "G1", "G2"};
            for (int i = 0; i < highlightedPoints.size(); i++) {
                TimeSeriesPoint p = highlightedPoints.get(i);
                if (p == null) continue;
                
                float x = paddingLeft + ((p.getTime() - minTime) / timeRange) * chartWidth;
                float y = (height - paddingBottom) - (p.getValue() * chartHeight);
                
                // Draw vertical dashed line from point to base (X axis)
                canvas.drawLine(x, y, x, height - paddingBottom, pointPaint);
                
                if (i < labels.length) {
                    canvas.drawText(labels[i], x + 5, y - 10, textPaint);
                }
            }
        }
    }
}
