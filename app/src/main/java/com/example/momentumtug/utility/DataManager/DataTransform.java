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
     * Calculated as magnitude = sqrt(x^2 + y^2 + z^2) after detrending, interpolated to 100Hz, 
     * filtered with a 1.5Hz low-pass filter, and then normalized to [0, 1].
     */
    public static List<TimeSeriesPoint> getProcessedSeries(String rawData, int smoothWindowSize) {
        List<RawSensorPoint> rawPoints = parseRawData(rawData);
        if (rawPoints.isEmpty()) return new ArrayList<>();

        List<RawSensorPoint> detrendedPoints = applyDetrend(rawPoints);
        List<TimeSeriesPoint> points = calculateMagnitude(detrendedPoints);

        // Interpolate to 100Hz
        points = interpolate(points, 100.0f);
        
        if (smoothWindowSize > 1) {
            points = applyMovingAverage(points, smoothWindowSize);
        }

        // Apply 1.5Hz Low-pass filter (Final pre-processing step)
        points = applyLowPassFilter(points, 1.5f, 100.0f);
        
        return normalizeSeries(points);
    }

    /**
     * Applies a first-order low-pass filter.
     * @param points The points to filter.
     * @param cutoffFreq The cutoff frequency in Hz.
     * @param sampleRate The sample rate in Hz.
     * @return A new list of filtered points.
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
     * Interpolates the series to a fixed frequency.
     * @param points The original points.
     * @param targetFreqHz The target frequency in Hz.
     * @return A new list of points at the target frequency.
     */
    public static List<TimeSeriesPoint> interpolate(List<TimeSeriesPoint> points, float targetFreqHz) {
        if (points == null || points.size() < 2) return points;

        float intervalMs = 1000.0f / targetFreqHz;
        List<TimeSeriesPoint> interpolated = new ArrayList<>();

        float startTime = points.get(0).getTime();
        float endTime = points.get(points.size() - 1).getTime();

        int i = 0;
        for (float t = startTime; t <= endTime; t += intervalMs) {
            // Find the points to interpolate between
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
