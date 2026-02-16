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
    private List<TimeSeriesPoint> points; // Série principal
    private List<TimeSeriesPoint> keyPoints = new ArrayList<>();
    private List<TimeSeriesPoint> extraKeyPoints = new ArrayList<>(); // Para Início/Fim no gráfico de Acel
    
    private boolean isAcelGraph = false;

    private final Paint linePaint = new Paint();
    private final Paint axisPaint = new Paint();
    
    // Pinturas para marcos
    private final Paint dashedRedPaint = new Paint();
    private final Paint dashedBluePaint = new Paint();
    private final Paint dashedYellowPaint = new Paint();
    private final Paint dashedGreenPaint = new Paint();

    private final Paint textPaint = new Paint();
    private final Paint gridPaint = new Paint();
    private final Paint titlePaint = new Paint();
    private final Paint legendTextPaint = new Paint();

    public GraphView(Context context, AttributeSet attrs) {
        super(context, attrs);
        
        linePaint.setColor(Color.BLACK);
        linePaint.setStrokeWidth(4f);
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setAntiAlias(true);

        axisPaint.setColor(Color.BLACK);
        axisPaint.setStrokeWidth(3f);

        // Linha tracejada vermelha (Início)
        dashedRedPaint.setColor(Color.RED);
        dashedRedPaint.setStrokeWidth(3f);
        dashedRedPaint.setStyle(Paint.Style.STROKE);
        dashedRedPaint.setPathEffect(new DashPathEffect(new float[]{15, 15}, 0));
        dashedRedPaint.setAntiAlias(true);

        // Linha tracejada azul (Fim)
        dashedBluePaint.setColor(Color.BLUE);
        dashedBluePaint.setStrokeWidth(3f);
        dashedBluePaint.setStyle(Paint.Style.STROKE);
        dashedBluePaint.setPathEffect(new DashPathEffect(new float[]{15, 15}, 0));
        dashedBluePaint.setAntiAlias(true);

        // Linha tracejada amarela (G1 / A1)
        dashedYellowPaint.setColor(Color.parseColor("#FBC02D"));
        dashedYellowPaint.setStrokeWidth(3f);
        dashedYellowPaint.setStyle(Paint.Style.STROKE);
        dashedYellowPaint.setPathEffect(new DashPathEffect(new float[]{15, 15}, 0));
        dashedYellowPaint.setAntiAlias(true);

        // Linha tracejada verde (G2 / A2)
        dashedGreenPaint.setColor(Color.parseColor("#2E7D32"));
        dashedGreenPaint.setStrokeWidth(3f);
        dashedGreenPaint.setStyle(Paint.Style.STROKE);
        dashedGreenPaint.setPathEffect(new DashPathEffect(new float[]{15, 15}, 0));
        dashedGreenPaint.setAntiAlias(true);

        textPaint.setColor(Color.BLACK);
        textPaint.setTextSize(24f);
        textPaint.setAntiAlias(true);

        legendTextPaint.setColor(Color.BLACK);
        legendTextPaint.setTextSize(22f);
        legendTextPaint.setAntiAlias(true);

        gridPaint.setColor(Color.LTGRAY);
        gridPaint.setStrokeWidth(1f);

        titlePaint.setColor(Color.BLACK);
        titlePaint.setTextSize(28f);
        titlePaint.setFakeBoldText(true);
        titlePaint.setAntiAlias(true);
    }

    public void setAsAcelGraph(boolean isAcel) {
        this.isAcelGraph = isAcel;
    }

    public void setData(List<TimeSeriesPoint> points) {
        this.points = points;
        invalidate();
    }

    public void setKeyPoints(List<TimeSeriesPoint> highlighted) {
        this.keyPoints = highlighted;
        invalidate();
    }

    public void setExtraKeyPoints(List<TimeSeriesPoint> extra) {
        this.extraKeyPoints = extra;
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
        float paddingRight = 180f; // Aumentado para acomodar legenda à direita

        float chartWidth = width - paddingLeft - paddingRight;
        float chartHeight = height - paddingTop - paddingBottom;

        float minTime = points.get(0).getTime();
        float maxTime = points.get(points.size() - 1).getTime();
        
        for (TimeSeriesPoint p : extraKeyPoints) {
            if (p != null) {
                minTime = Math.min(minTime, p.getTime());
                maxTime = Math.max(maxTime, p.getTime());
            }
        }

        float maxValue = 0.1f;

        for (TimeSeriesPoint p: points){
            if (p.getValue() > maxValue) maxValue = p.getValue();
        }
        maxValue *= 1.1f;



        float timeRange = maxTime - minTime;
        float centerY = paddingTop + chartHeight / 2;

        // Eixo Y Dinâmico
        textPaint.setTextAlign(Paint.Align.RIGHT);
        int numTicks = 5; // Quantidade de divisões no eixo Y
        for (int i = 0; i <= numTicks; i++) {
            float labelValue = (maxValue / numTicks) * i;
            float y = (height - paddingBottom) - ((labelValue / maxValue) * chartHeight);

            canvas.drawLine(paddingLeft, y, paddingLeft + chartWidth, y, gridPaint);
            canvas.drawLine(paddingLeft - 10, y, paddingLeft, y, axisPaint);

            // Formata com 1 casa decimal se for pequeno, ou sem casas se for grande
            String label = (maxValue > 10) ? String.format(Locale.US, "%.0f", labelValue) : String.format(Locale.US, "%.1f", labelValue);
            canvas.drawText(label, paddingLeft - 20, y + 8, textPaint);
        }
        textPaint.setTextAlign(Paint.Align.LEFT);

        // Título Y
        canvas.save();
        float titleX = 50f;
        canvas.rotate(-90, titleX, centerY);
        String yTitle = isAcelGraph ? "Aceleração (m/s²)" : "Vel. Angular (rad/s)";
        float yTitleWidth = titlePaint.measureText(yTitle);
        canvas.drawText(yTitle, titleX - yTitleWidth / 2, centerY, titlePaint);
        canvas.restore();

        // Eixo X
        float startSec = (float) Math.ceil(minTime / 1000.0) * 1000;
        for (float t = startSec; t <= maxTime; t += 1000) {
            float x = paddingLeft + ((t - minTime) / timeRange) * chartWidth;
            canvas.drawLine(x, height - paddingBottom, x, height - paddingBottom + 10, axisPaint);
            String label = String.format(Locale.US, "%.0f", t / 1000.0);
            float textWidth = textPaint.measureText(label);
            canvas.drawText(label, x - textWidth / 2, height - paddingBottom + 40, textPaint);
        }

        // Título X
        String xTitle = "Tempo (s)";
        float xTitleWidth = titlePaint.measureText(xTitle);
        canvas.drawText(xTitle, paddingLeft + chartWidth / 2 - xTitleWidth / 2, height - 20, titlePaint);

        canvas.drawLine(paddingLeft, height - paddingBottom, paddingLeft + chartWidth, height - paddingBottom, axisPaint);
        canvas.drawLine(paddingLeft, paddingTop, paddingLeft, height - paddingBottom, axisPaint);

        // Desenhar Série
        Path path = new Path();
        for (int i = 0; i < points.size(); i++) {
            TimeSeriesPoint p = points.get(i);
            float x = paddingLeft + ((p.getTime() - minTime) / timeRange) * chartWidth;

            // NOVO: valor proporcional ao maxValue real
            float y = (height - paddingBottom) - ((p.getValue() / maxValue) * chartHeight);

            if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
        }
        canvas.drawPath(path, linePaint);

        // Desenhar Marcos e Legenda
        float legendX = paddingLeft + chartWidth + 20;
        float legendY = paddingTop + 40;

        if (!isAcelGraph) {
            // GIROSCÓPIO: Inicio, Fim, G1, G2
            // Inicio (0): Linha tracejada vermelha
            drawVerticalMarkerNoLabel(canvas, keyPoints, 0, minTime, timeRange, paddingLeft, chartWidth, paddingTop, height - paddingBottom, dashedRedPaint);
            // Fim (1): Linha tracejada azul
            drawVerticalMarkerNoLabel(canvas, keyPoints, 1, minTime, timeRange, paddingLeft, chartWidth, paddingTop, height - paddingBottom, dashedBluePaint);
            // G1 (3): Linha tracejada amarela
            drawVerticalMarkerNoLabel(canvas, keyPoints, 3, minTime, timeRange, paddingLeft, chartWidth, paddingTop, height - paddingBottom, dashedYellowPaint);
            // G2 (4): Linha tracejada verde
            drawVerticalMarkerNoLabel(canvas, keyPoints, 4, minTime, timeRange, paddingLeft, chartWidth, paddingTop, height - paddingBottom, dashedGreenPaint);

            drawLegendItem(canvas, legendX, legendY, "Início", dashedRedPaint);
            drawLegendItem(canvas, legendX, legendY + 40, "Fim", dashedBluePaint);
            drawLegendItem(canvas, legendX, legendY + 80, "G1", dashedYellowPaint);
            drawLegendItem(canvas, legendX, legendY + 120, "G2", dashedGreenPaint);
        } else {
            // ACELERÔMETRO: Inicio, Fim, A1, A2
            // Inicio (Gyro): Linha tracejada vermelha
            drawVerticalMarkerNoLabel(canvas, extraKeyPoints, 0, minTime, timeRange, paddingLeft, chartWidth, paddingTop, height - paddingBottom, dashedRedPaint);
            // Fim (Gyro): Linha tracejada azul
            drawVerticalMarkerNoLabel(canvas, extraKeyPoints, 1, minTime, timeRange, paddingLeft, chartWidth, paddingTop, height - paddingBottom, dashedBluePaint);
            // A1 (0): Linha tracejada amarela
            drawVerticalMarkerNoLabel(canvas, keyPoints, 0, minTime, timeRange, paddingLeft, chartWidth, paddingTop, height - paddingBottom, dashedYellowPaint);
            // A2 (1): Linha tracejada verde
            drawVerticalMarkerNoLabel(canvas, keyPoints, 1, minTime, timeRange, paddingLeft, chartWidth, paddingTop, height - paddingBottom, dashedGreenPaint);

            drawLegendItem(canvas, legendX, legendY, "Início", dashedRedPaint);
            drawLegendItem(canvas, legendX, legendY + 40, "Fim", dashedBluePaint);
            drawLegendItem(canvas, legendX, legendY + 80, "A1", dashedYellowPaint);
            drawLegendItem(canvas, legendX, legendY + 120, "A2", dashedGreenPaint);
        }
    }

    private void drawVerticalMarkerNoLabel(Canvas canvas, List<TimeSeriesPoint> list, int index, float minTime, float timeRange, 
                                           float paddingLeft, float chartWidth, float top, float bottom, Paint paint) {
        if (list != null && index < list.size()) {
            TimeSeriesPoint p = list.get(index);
            if (p != null) {
                float x = paddingLeft + ((p.getTime() - minTime) / timeRange) * chartWidth;
                canvas.drawLine(x, top, x, bottom, paint);
            }
        }
    }

    private void drawLegendItem(Canvas canvas, float x, float y, String text, Paint stylePaint) {
        canvas.drawLine(x, y - 10, x + 30, y - 10, stylePaint);
        canvas.drawText(text, x + 40, y, legendTextPaint);
    }
}
