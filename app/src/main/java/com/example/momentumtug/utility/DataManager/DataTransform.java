package com.example.momentumtug.utility.DataManager;

import com.example.momentumtug.utility.Graphic.TimeSeriesPoint;
import java.util.ArrayList;
import java.util.List;

/**
 * Pré-processamento dos dados brutos.
 */
public class DataTransform {

    /**
     * Trnasformar dado bruto do CSV em serie normalizada.
     */
    public static List<TimeSeriesPoint> getNormalizedMagnitudeSeries(String rawData) {
        // 1. Receber dados
        List<RawSensorPoint> rawPoints = parseRawData(rawData);
        if (rawPoints.isEmpty()) return new ArrayList<>();

        // 2. Detrend
        List<RawSensorPoint> detrendedPoints = applyDetrend(rawPoints);
        
        // 3. Magnitude
        List<TimeSeriesPoint> points = calculateMagnitude(detrendedPoints);

        // 4. Interpolação a 100Hz
        points = interpolate(points, 100.0f);
        
        // 5. Passa-baixa (1.5Hz)
        points = applyLowPassFilter(points, 1.5f, 100.0f);
        
        // 6. Normalizar [0, 1]
        return normalizeSeries(points);
    }

    // --- Data Models ---

    private static class RawSensorPoint {
        float time;
        float x, y, z;
        RawSensorPoint(float time, float x, float y, float z) {
            this.time = time;
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    // Passos

    /**
     * Passo 1: Receber os dados (rawData).
     */
    private static List<RawSensorPoint> parseRawData(String rawData) {
        List<RawSensorPoint> points = new ArrayList<>();
        if (rawData == null || rawData.isEmpty()) return points;

        String[] lines = rawData.split("\n");
        // Pular cabeçalho
        for (int i = 1; i < lines.length; i++) {
            String[] cols = lines[i].split(",");
            if (cols.length >= 4) {
                try {
                    float time = Float.parseFloat(cols[0]);
                    float x = Float.parseFloat(cols[1]);
                    float y = Float.parseFloat(cols[2]);
                    float z = Float.parseFloat(cols[3]);
                    points.add(new RawSensorPoint(time, x, y, z));
                } catch (NumberFormatException ignored) {}
            }
        }
        return points;
    }

    /**
     * Passo 2: Aplicar o detrend.
     */
    private static List<RawSensorPoint> applyDetrend(List<RawSensorPoint> points) {
        if (points.isEmpty()) return points;

        double sumX = 0, sumY = 0, sumZ = 0;
        for (RawSensorPoint p : points) {
            sumX += p.x;
            sumY += p.y;
            sumZ += p.z;
        }
        float meanX = (float) (sumX / points.size());
        float meanY = (float) (sumY / points.size());
        float meanZ = (float) (sumZ / points.size());

        List<RawSensorPoint> detrended = new ArrayList<>();
        for (RawSensorPoint p : points) {
            detrended.add(new RawSensorPoint(p.time, p.x - meanX, p.y - meanY, p.z - meanZ));
        }
        return detrended;
    }

    /**
     * Passo 3: magnitude [sqrt(x^2 + y^2 + z^2)].
     */
    private static List<TimeSeriesPoint> calculateMagnitude(List<RawSensorPoint> points) {
        List<TimeSeriesPoint> result = new ArrayList<>();
        for (RawSensorPoint p : points) {
            float magnitude = (float) Math.sqrt(p.x * p.x + p.y * p.y + p.z * p.z);
            result.add(new TimeSeriesPoint(p.time, magnitude));
        }
        return result;
    }

    /**
     * Passo 4: interpolação a uma frequência fixa (100hz).
     */
    public static List<TimeSeriesPoint> interpolate(List<TimeSeriesPoint> points, float targetFreqHz) {
        if (points == null || points.size() < 2) return points;

        float intervalMs = 1000.0f / targetFreqHz;
        List<TimeSeriesPoint> interpolated = new ArrayList<>();

        float startTime = points.get(0).getTime();
        float endTime = points.get(points.size() - 1).getTime();

        int i = 0;
        for (float t = startTime; t <= endTime; t += intervalMs) {
            // Achar os pontos para interpolação entre eles
            while (i < points.size() - 1 && points.get(i + 1).getTime() < t) {
                i++;
            }

            if (i >= points.size() - 1) break;

            TimeSeriesPoint p1 = points.get(i);
            TimeSeriesPoint p2 = points.get(i + 1);

            float t1 = p1.getTime();
            float t2 = p2.getTime();
            float v1 = p1.getValue();
            float v2 = p2.getValue();

            float vInterp;
            if (t2 == t1) {
                vInterp = v1;
            } else {
                vInterp = v1 + (v2 - v1) * (t - t1) / (t2 - t1);
            }
            interpolated.add(new TimeSeriesPoint(t, vInterp));
        }

        return interpolated;
    }

    /**
     * Passo 5: Filtro passa-baixa.
     */
    public static List<TimeSeriesPoint> applyLowPassFilter(List<TimeSeriesPoint> points, float cutoffFreq, float sampleRate) {
        if (points == null || points.isEmpty()) return points;

        float dt = 1.0f / sampleRate;
        float rc = 1.0f / (2.0f * (float) Math.PI * cutoffFreq);
        float alpha = dt / (dt + rc);

        List<TimeSeriesPoint> filtered = new ArrayList<>();
        float lastValue = points.get(0).getValue();
        filtered.add(new TimeSeriesPoint(points.get(0).getTime(), lastValue));

        for (int i = 1; i < points.size(); i++) {
            float currentValue = points.get(i).getValue();
            float filteredValue = lastValue + alpha * (currentValue - lastValue);
            filtered.add(new TimeSeriesPoint(points.get(i).getTime(), filteredValue));
            lastValue = filteredValue;
        }
        return filtered;
    }

    /**
     * Passo 6: Normalizar os valores [0, 1].
     */
    public static List<TimeSeriesPoint> normalizeSeries(List<TimeSeriesPoint> points) {
        if (points == null || points.isEmpty()) return points;

        float min = Float.MAX_VALUE;
        float max = -Float.MAX_VALUE;

        for (TimeSeriesPoint p : points) {
            if (p.getValue() < min) min = p.getValue();
            if (p.getValue() > max) max = p.getValue();
        }

        float range = max - min;
        List<TimeSeriesPoint> normalized = new ArrayList<>();
        for (TimeSeriesPoint p : points) {
            float normValue = (range == 0) ? 0 : (p.getValue() - min) / range;
            normalized.add(new TimeSeriesPoint(p.getTime(), normValue));
        }
        return normalized;
    }
}
