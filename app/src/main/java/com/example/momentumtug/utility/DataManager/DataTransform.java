package com.example.momentumtug.utility.DataManager;

import com.example.momentumtug.utility.Graphic.TimeSeriesPoint;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Pré-processamento dos dados brutos com identificação de pontos chave.
 */
public class DataTransform {

    public static class ProcessedData {
        public List<TimeSeriesPoint> points;
        public List<TimeSeriesPoint> keyPoints;
        
        public ProcessedData(List<TimeSeriesPoint> points, List<TimeSeriesPoint> keyPoints) {
            this.points = points;
            this.keyPoints = keyPoints;
        }
    }

    /**
     * Trnasformar dado bruto do CSV em serie normalizada e identificar pontos chave.
     */
    public static ProcessedData getProcessedData(String rawData) {
        TaskData config = TaskData.getInstance();

        // 1. Receber dados
        List<RawSensorPoint> rawPoints = parseRawData(rawData);
        if (rawPoints.isEmpty()) return new ProcessedData(new ArrayList<>(), new ArrayList<>());

        // 2. Detrend
        List<RawSensorPoint> detrendedPoints = applyDetrend(rawPoints);
        
        // 3. Magnitude
        List<TimeSeriesPoint> points = calculateMagnitude(detrendedPoints);

        // 4. Interpolação a 100Hz
        points = interpolate(points, 100.0f);
        
        // 5. Passa-baixa (1.5Hz)
        points = applyLowPassFilter(points, 1.5f, 100.0f);
        
        // 6. Normalizar [0, 1]
        List<TimeSeriesPoint> normalizedPoints = normalizeSeries(points);

        // --- Markov Chain & Segmentation ---
        
        // Passo 1: K-means
        float[] centroids = calculateKMeansCentroids(normalizedPoints, config.getKmeansStates());
        
        // Passo 2: Sequência discreta de estados
        int[] states = assignStates(normalizedPoints, centroids);
        
        // Passo 3: Regra de estabilidade
        int[] stableStates = applyStabilityRule(states, config.getStabilityState0(), config.getStabilityOther());
        
        // Passo 4: Identificação de pontos chave
        List<TimeSeriesPoint> keyPoints = identifyKeyPoints(normalizedPoints, stableStates, config);

        return new ProcessedData(normalizedPoints, keyPoints);
    }

    /**
     * Mantido para compatibilidade, mas prefira getProcessedData.
     */
    public static List<TimeSeriesPoint> getNormalizedMagnitudeSeries(String rawData) {
        return getProcessedData(rawData).points;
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

    // --- Pre-processing Steps ---

    private static List<RawSensorPoint> parseRawData(String rawData) {
        List<RawSensorPoint> points = new ArrayList<>();
        if (rawData == null || rawData.isEmpty()) return points;

        String[] lines = rawData.split("\n");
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

    private static List<RawSensorPoint> applyDetrend(List<RawSensorPoint> points) {
        if (points.isEmpty()) return points;
        double sumX = 0, sumY = 0, sumZ = 0;
        for (RawSensorPoint p : points) {
            sumX += p.x; sumY += p.y; sumZ += p.z;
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

    public static List<TimeSeriesPoint> interpolate(List<TimeSeriesPoint> points, float targetFreqHz) {
        if (points == null || points.size() < 2) return points;
        float intervalMs = 1000.0f / targetFreqHz;
        List<TimeSeriesPoint> interpolated = new ArrayList<>();
        float startTime = points.get(0).getTime();
        float endTime = points.get(points.size() - 1).getTime();
        int i = 0;
        for (float t = startTime; t <= endTime; t += intervalMs) {
            while (i < points.size() - 1 && points.get(i + 1).getTime() < t) i++;
            if (i >= points.size() - 1) break;
            TimeSeriesPoint p1 = points.get(i);
            TimeSeriesPoint p2 = points.get(i + 1);
            float t1 = p1.getTime(), t2 = p2.getTime();
            float v1 = p1.getValue(), v2 = p2.getValue();
            float vInterp = (t2 == t1) ? v1 : v1 + (v2 - v1) * (t - t1) / (t2 - t1);
            interpolated.add(new TimeSeriesPoint(t, vInterp));
        }
        return interpolated;
    }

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

    public static List<TimeSeriesPoint> normalizeSeries(List<TimeSeriesPoint> points) {
        if (points == null || points.isEmpty()) return points;
        float min = Float.MAX_VALUE, max = -Float.MAX_VALUE;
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

    // --- Markov Chain & Segmentation Methods ---

    /**
     * Simple K-means (1D) for k states.
     */
    private static float[] calculateKMeansCentroids(List<TimeSeriesPoint> points, int k) {
        float[] centroids = new float[k];
        // Initialize centroids uniformly between 0 and 1
        for (int i = 0; i < k; i++) centroids[i] = (float) i / (k - 1);

        int iterations = 10;
        for (int iter = 0; iter < iterations; iter++) {
            float[] sums = new float[k];
            int[] counts = new int[k];

            for (TimeSeriesPoint p : points) {
                int nearest = 0;
                float minDist = Math.abs(p.getValue() - centroids[0]);
                for (int i = 1; i < k; i++) {
                    float dist = Math.abs(p.getValue() - centroids[i]);
                    if (dist < minDist) {
                        minDist = dist;
                        nearest = i;
                    }
                }
                sums[nearest] += p.getValue();
                counts[nearest]++;
            }

            for (int i = 0; i < k; i++) {
                if (counts[i] > 0) centroids[i] = sums[i] / counts[i];
            }
        }
        java.util.Arrays.sort(centroids); // Ensure states correspond to value levels
        return centroids;
    }

    private static int[] assignStates(List<TimeSeriesPoint> points, float[] centroids) {
        int[] states = new int[points.size()];
        for (int i = 0; i < points.size(); i++) {
            float val = points.get(i).getValue();
            int nearest = 0;
            float minDist = Math.abs(val - centroids[0]);
            for (int j = 1; j < centroids.length; j++) {
                float dist = Math.abs(val - centroids[j]);
                if (dist < minDist) {
                    minDist = dist;
                    nearest = j;
                }
            }
            states[i] = nearest;
        }
        return states;
    }

    private static int[] applyStabilityRule(int[] states, int threshold0, int thresholdOther) {
        int[] stableStates = new int[states.length];
        if (states.length == 0) return stableStates;

        int lastStable = states[0];
        int candidateState = states[0];
        int candidateCount = 0;

        for (int i = 0; i < states.length; i++) {
            if (states[i] == candidateState) {
                candidateCount++;
            } else {
                candidateState = states[i];
                candidateCount = 1;
            }

            int threshold = (candidateState == 0) ? threshold0 : thresholdOther;
            if (candidateCount >= threshold) {
                lastStable = candidateState;
            }
            stableStates[i] = lastStable;
        }
        return stableStates;
    }

    private static List<TimeSeriesPoint> identifyKeyPoints(List<TimeSeriesPoint> points, int[] stableStates, TaskData config) {
        List<TimeSeriesPoint> keyPoints = new ArrayList<>(Collections.nCopies(5, (TimeSeriesPoint)null));
        
        // 1) Início: look-back opcional
        int startIndex = -1;
        for (int i = 1; i < stableStates.length; i++) {
            if (stableStates[i-1] == 0 && stableStates[i] > 0) {
                startIndex = i;
                if (config.isLookbackStart()) {
                    startIndex = Math.max(0, i - config.getLookbackStartSamples());
                }
                keyPoints.set(0, points.get(startIndex));
                break;
            }
        }

        // 2) Fim: look-back opcional
        int endIndex = -1;
        for (int i = stableStates.length - 1; i > 0; i--) {
            if (stableStates[i] == 0 && stableStates[i-1] > 0) {
                endIndex = i;
                if (config.isLookbackEnd()) {
                    endIndex = Math.max(0, i - config.getLookbackEndSamples());
                }
                keyPoints.set(1, points.get(endIndex));
                break;
            }
        }

        if (startIndex == -1 || endIndex == -1 || startIndex >= endIndex) return keyPoints;

        // 3) G0: Primeiro pico após o Início
        int g0Index = findNextPeak(points, startIndex, endIndex);
        if (g0Index != -1) {
            keyPoints.set(2, points.get(g0Index));
            
            // 4) Dois maiores picos entre G0 e o Fim
            if (g0Index < endIndex) {
                List<Integer> peakIndices = findAllPeaks(points, g0Index + 1, endIndex);
                // Sort by magnitude descending to find the 2 highest
                Collections.sort(peakIndices, (a, b) -> Float.compare(points.get(b).getValue(), points.get(a).getValue()));
                
                List<Integer> topTwoIndices = new ArrayList<>();
                if (peakIndices.size() >= 1) topTwoIndices.add(peakIndices.get(0));
                if (peakIndices.size() >= 2) topTwoIndices.add(peakIndices.get(1));
                
                // Sort the top two indices chronologically (by index value)
                Collections.sort(topTwoIndices);
                
                if (topTwoIndices.size() >= 1) keyPoints.set(3, points.get(topTwoIndices.get(0)));
                if (topTwoIndices.size() >= 2) keyPoints.set(4, points.get(topTwoIndices.get(1)));
            }
        }

        return keyPoints;
    }

    private static int findNextPeak(List<TimeSeriesPoint> points, int start, int end) {
        for (int i = start + 1; i < end - 1; i++) {
            if (points.get(i).getValue() > points.get(i-1).getValue() && 
                points.get(i).getValue() > points.get(i+1).getValue()) {
                return i;
            }
        }
        return -1;
    }

    private static List<Integer> findAllPeaks(List<TimeSeriesPoint> points, int start, int end) {
        List<Integer> peaks = new ArrayList<>();
        for (int i = start + 1; i < end - 1; i++) {
            if (points.get(i).getValue() > points.get(i-1).getValue() && 
                points.get(i).getValue() > points.get(i+1).getValue()) {
                peaks.add(i);
            }
        }
        return peaks;
    }
}
