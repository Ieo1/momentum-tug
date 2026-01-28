package com.example.momentumtug.utility.DataManager;

import com.example.momentumtug.utility.Graphic.TimeSeriesPoint;
import java.util.ArrayList;
import java.util.List;

/**
 * Class responsible for post-processing sensor data.
 */
public class DataTransform {

    /**
     * Transforms raw CSV-formatted sensor data into a normalized magnitude series.
     */
    public static List<TimeSeriesPoint> getNormalizedMagnitudeSeries(String rawData) {
        return getProcessedSeries(rawData, 1);
    }

    /**
     * Transforms raw CSV-formatted sensor data into a normalized and optionally smoothed time-series list.
     * Calculated as magnitude = sqrt(x^2 + y^2 + z^2) after detrending, and then normalized to [0, 1].
     */
    public static List<TimeSeriesPoint> getProcessedSeries(String rawData, int smoothWindowSize) {
        List<RawSensorPoint> rawPoints = parseRawData(rawData);
        if (rawPoints.isEmpty()) return new ArrayList<>();

        List<RawSensorPoint> detrendedPoints = applyDetrend(rawPoints);
        List<TimeSeriesPoint> points = calculateMagnitude(detrendedPoints);
        
        if (smoothWindowSize > 1) {
            points = applyMovingAverage(points, smoothWindowSize);
        }
        
        return normalizeSeries(points);
    }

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

    private static List<RawSensorPoint> parseRawData(String rawData) {
        List<RawSensorPoint> points = new ArrayList<>();
        if (rawData == null || rawData.isEmpty()) return points;

        String[] lines = rawData.split("\n");
        // Skip header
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
     * Removes the DC component (mean) from each axis.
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

    private static List<TimeSeriesPoint> calculateMagnitude(List<RawSensorPoint> points) {
        List<TimeSeriesPoint> result = new ArrayList<>();
        for (RawSensorPoint p : points) {
            float magnitude = (float) Math.sqrt(p.x * p.x + p.y * p.y + p.z * p.z);
            result.add(new TimeSeriesPoint(p.time, magnitude));
        }
        return result;
    }

    /**
     * Applies a simple moving average to smooth the data series.
     */
    public static List<TimeSeriesPoint> applyMovingAverage(List<TimeSeriesPoint> points, int windowSize) {
        if (points == null || points.size() < windowSize || windowSize <= 1) return points;

        List<TimeSeriesPoint> smoothed = new ArrayList<>();
        for (int i = 0; i <= points.size() - windowSize; i++) {
            float sum = 0;
            for (int j = 0; j < windowSize; j++) {
                sum += points.get(i + j).getValue();
            }
            float avg = sum / windowSize;
            float time = points.get(i + windowSize / 2).getTime();
            smoothed.add(new TimeSeriesPoint(time, avg));
        }
        return smoothed;
    }

    /**
     * Normalizes the values of the series to the range [0, 1].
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
