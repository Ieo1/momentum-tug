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

    // --- PARÂMETROS DE ANÁLISE ---
    // Nível de rigor da análise.
    
    public static final int KMEANS_STATES = 7;

    // RIGOROSO
    public static final int RIG_STABILITY_0 = 10;
    public static final int RIG_STABILITY_OTHER = 2;
    
    // PADRÃO
    public static final int STD_STABILITY_0 = 10;
    public static final int STD_STABILITY_OTHER = 5;
    
    // FLEXÍVEL
    public static final int FLEX_STABILITY_0 = 20;
    public static final int FLEX_STABILITY_OTHER = 5;
    
    // ----------------------------

    public static class ProcessedData {
        public List<TimeSeriesPoint> points;
        public List<TimeSeriesPoint> keyPoints;
        
        public ProcessedData(List<TimeSeriesPoint> points, List<TimeSeriesPoint> keyPoints) {
            this.points = points;
            this.keyPoints = keyPoints;
        }
    }

    /**
     * Trnasformar dado bruto do CSV em serie normalizada e identificar pontos chave (GIROSCÓPIO).
     */
    public static ProcessedData getProcessedGyroData(String rawData, int stability0, int stabilityOther) {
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
        
        // 5. Passa-baixa (1.5Hz para Giroscópio)
        points = applyLowPassFilter(points, 1.5f, 100.0f);
        
        // 6. Normalizar [0, 1]
        //List<TimeSeriesPoint> normalizedPoints = normalizeSeries(points);

        // --- Markov Chain & Segmentation ---
        float[] centroids = calculateKMeansCentroids(points, KMEANS_STATES);
        int[] states = assignStates(points, centroids);
        int[] stableStates = applyStabilityRule(states, stability0, stabilityOther);
        
        // Passo 4: Identificação de pontos chave específicos do Giroscópio
        List<TimeSeriesPoint> keyPoints = identifyGyroKeyPoints(points, stableStates, config);

        return new ProcessedData(points, keyPoints);
    }

    /**
     * Transformar dado bruto do CSV em serie normalizada e identificar picos do ACELERÔMETRO
     * dentro do intervalo definido pelo Giroscópio.
     */
    public static ProcessedData getProcessedAcelData(String rawData, float startTime, float endTime) {
        // 1. Receber dados
        List<RawSensorPoint> rawPoints = parseRawData(rawData);
        if (rawPoints.isEmpty()) return new ProcessedData(new ArrayList<>(), new ArrayList<>());

        // 2. Detrend
        List<RawSensorPoint> detrendedPoints = applyDetrend(rawPoints);
        
        // 3. Magnitude
        List<TimeSeriesPoint> points = calculateMagnitude(detrendedPoints);

        // 4. Interpolação a 100Hz
        points = interpolate(points, 100.0f);
        
        // 5. Passa-baixa (6.0Hz para Acelerômetro)
        points = applyLowPassFilter(points, 6.0f, 100.0f);
        
        // 6. Normalizar [0, 1]
        //List<TimeSeriesPoint> normalizedPoints = normalizeSeries(points);

        // Identificação de picos no intervalo do Giroscópio com restrição de janela de 2s
        List<TimeSeriesPoint> keyPoints = identifyAcelKeyPointsInRange(points, startTime, endTime);

        return new ProcessedData(points, keyPoints);
    }

    /**
     * Mantido para compatibilidade, aponta para processamento de giroscópio com valor padrão.
     */
    public static ProcessedData getProcessedData(String rawData) {
        return getProcessedGyroData(rawData, STD_STABILITY_0, STD_STABILITY_OTHER);
    }

    /**
     * Mantido para compatibilidade.
     */
    public static List<TimeSeriesPoint> getNormalizedMagnitudeSeries(String rawData) {
        return getProcessedGyroData(rawData, STD_STABILITY_0, STD_STABILITY_OTHER).points;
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

    private static float[] calculateKMeansCentroids(List<TimeSeriesPoint> points, int k) {
        if (points.isEmpty()) return new float[k];

        // 1. Encontrar Min e Max para inicializar centroides na escala correta
        float min = Float.MAX_VALUE;
        float max = -Float.MAX_VALUE;
        for (TimeSeriesPoint p : points) {
            if (p.getValue() < min) min = p.getValue();
            if (p.getValue() > max) max = p.getValue();
        }

        float[] centroids = new float[k];
        float range = max - min;
        for (int i = 0; i < k; i++) {
            // Inicializa distribuindo entre o valor mínimo e máximo real
            centroids[i] = min + (range * ((float) i / (k - 1)));
        }
        int iterations = 10;
        for (int iter = 0; iter < iterations; iter++) {
            float[] sums = new float[k];
            int[] counts = new int[k];
            for (TimeSeriesPoint p : points) {
                int nearest = 0;
                float minDist = Math.abs(p.getValue() - centroids[0]);
                for (int i = 1; i < k; i++) {
                    float dist = Math.abs(p.getValue() - centroids[i]);
                    if (dist < minDist) { minDist = dist; nearest = i; }
                }
                sums[nearest] += p.getValue();
                counts[nearest]++;
            }
            for (int i = 0; i < k; i++) {
                if (counts[i] > 0) centroids[i] = sums[i] / counts[i];
            }
        }
        java.util.Arrays.sort(centroids);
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
                if (dist < minDist) { minDist = dist; nearest = j; }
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
            if (states[i] == candidateState) { candidateCount++; } 
            else { candidateState = states[i]; candidateCount = 1; }
            int threshold = (candidateState == 0) ? threshold0 : thresholdOther;
            if (candidateCount >= threshold) { lastStable = candidateState; }
            stableStates[i] = lastStable;
        }
        return stableStates;
    }

    private static List<TimeSeriesPoint> identifyGyroKeyPoints(List<TimeSeriesPoint> points, int[] stableStates, TaskData config) {
        List<TimeSeriesPoint> keyPoints = new ArrayList<>(Collections.nCopies(5, (TimeSeriesPoint)null));
        int startIndex = findStartIndex(stableStates, config);
        int endIndex = findEndIndex(stableStates, config);
        if (startIndex == -1 || endIndex == -1 || startIndex >= endIndex) {
            if (startIndex != -1) keyPoints.set(0, points.get(startIndex));
            if (endIndex != -1) keyPoints.set(1, points.get(endIndex));
            return keyPoints;
        }
        keyPoints.set(0, points.get(startIndex));
        keyPoints.set(1, points.get(endIndex));

        int g0Index = findNextPeak(points, startIndex, endIndex);
        if (g0Index != -1) {
            keyPoints.set(2, points.get(g0Index));
            List<Integer> topTwo = findTopTwoPeaks(points, g0Index + 1, endIndex);
            if (topTwo.size() >= 1) keyPoints.set(3, points.get(topTwo.get(0)));
            if (topTwo.size() >= 2) keyPoints.set(4, points.get(topTwo.get(1)));
        }
        return keyPoints;
    }

    private static List<TimeSeriesPoint> identifyAcelKeyPointsInRange(List<TimeSeriesPoint> points, float startTime, float endTime) {
        List<TimeSeriesPoint> keyPoints = new ArrayList<>(Collections.nCopies(2, (TimeSeriesPoint)null));
        if (startTime < 0 || endTime < 0 || startTime >= endTime) return keyPoints;

        int startIdx = -1, endIdx = -1;
        for (int i = 0; i < points.size(); i++) {
            if (startIdx == -1 && points.get(i).getTime() >= startTime) startIdx = i;
            if (points.get(i).getTime() <= endTime) endIdx = i;
        }

        if (startIdx != -1 && endIdx != -1 && startIdx < endIdx) {
            // Garantir limites para busca de picos locais
            int searchStart = Math.max(1, startIdx);
            int searchEnd = Math.min(points.size() - 2, endIdx);

            List<Integer> allPeakIndices = new ArrayList<>();
            for (int i = searchStart; i <= searchEnd; i++) {
                if (points.get(i).getValue() > points.get(i - 1).getValue() && 
                    points.get(i).getValue() > points.get(i + 1).getValue()) {
                    allPeakIndices.add(i);
                }
            }
            
            if (allPeakIndices.isEmpty()) return keyPoints;
            
            // 1. Encontrar o pico de maior magnitude absoluta no intervalo
            int bestIdx = allPeakIndices.get(0);
            float maxVal = points.get(bestIdx).getValue();
            for (int idx : allPeakIndices) {
                if (points.get(idx).getValue() > maxVal) {
                    maxVal = points.get(idx).getValue();
                    bestIdx = idx;
                }
            }
            TimeSeriesPoint p1 = points.get(bestIdx);
            
            // 2. Buscar o próximo maior fora da janela de 2s (2000ms)
            int secondBestIdx = -1;
            float secondMaxVal = -1;
            float windowMs = 2000f; // Requisito: janela de 2s
            
            for (int idx : allPeakIndices) {
                // Verificar se está fora da janela temporal de 2s em relação ao melhor pico
                if (Math.abs(points.get(idx).getTime() - p1.getTime()) > windowMs) {
                    if (points.get(idx).getValue() > secondMaxVal) {
                        secondMaxVal = points.get(idx).getValue();
                        secondBestIdx = idx;
                    }
                }
            }
            
            if (secondBestIdx != -1) {
                TimeSeriesPoint p2 = points.get(secondBestIdx);
                // Ordenar cronologicamente: A1 (Levantar), A2 (Abaixar)
                if (p1.getTime() < p2.getTime()) {
                    keyPoints.set(0, p1);
                    keyPoints.set(1, p2);
                } else {
                    keyPoints.set(0, p2);
                    keyPoints.set(1, p1);
                }
            } else {
                // Se só encontrar um pico isolado
                keyPoints.set(0, p1); 
            }
        }
        return keyPoints;
    }

    private static int findStartIndex(int[] stableStates, TaskData config) {
        for (int i = 1; i < stableStates.length; i++) {
            if (stableStates[i-1] == 0 && stableStates[i] > 0) {
                int idx = i;
                if (config.isLookbackStart()) idx = Math.max(0, i - config.getLookbackStartSamples());
                return idx;
            }
        }
        return -1;
    }

    private static int findEndIndex(int[] stableStates, TaskData config) {
        for (int i = stableStates.length - 1; i > 0; i--) {
            if (stableStates[i] == 0 && stableStates[i-1] > 0) {
                int idx = i;
                if (config.isLookbackEnd()) idx = Math.max(0, i - config.getLookbackEndSamples());
                return idx;
            }
        }
        return -1;
    }

    private static int findNextPeak(List<TimeSeriesPoint> points, int start, int end) {
        for (int i = start + 1; i < end - 1; i++) {
            if (points.get(i).getValue() > points.get(i-1).getValue() && points.get(i).getValue() > points.get(i+1).getValue()) return i;
        }
        return -1;
    }

    private static List<Integer> findTopTwoPeaks(List<TimeSeriesPoint> points, int start, int end) {
        List<Integer> peaks = new ArrayList<>();
        if (start < 0) start = 0;
        if (end >= points.size()) end = points.size() - 1;
        
        for (int i = start + 1; i < end; i++) {
            if (points.get(i).getValue() > points.get(i-1).getValue() && points.get(i).getValue() > points.get(i+1).getValue()) peaks.add(i);
        }
        Collections.sort(peaks, (a, b) -> Float.compare(points.get(b).getValue(), points.get(a).getValue()));
        List<Integer> topTwo = new ArrayList<>();
        if (peaks.size() >= 1) topTwo.add(peaks.get(0));
        if (peaks.size() >= 2) topTwo.add(peaks.get(1));
        Collections.sort(topTwo);
        return topTwo;
    }
}
