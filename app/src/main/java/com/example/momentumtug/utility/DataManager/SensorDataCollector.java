package com.example.momentumtug.utility.DataManager;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class SensorDataCollector {

    private final List<Double> deltas = new ArrayList<>();
    private double primeiroTempoMs = -1;
    private double ultimoTempoMs = -1;
    private boolean primeiroEvento = true;

    private final int frequenciaEsperadaHz;
    private final double intervaloEsperadoMs;

    public SensorDataCollector(int frequenciaEsperadaHz) {
        this.frequenciaEsperadaHz = frequenciaEsperadaHz;
        this.intervaloEsperadoMs = 1000.0 / frequenciaEsperadaHz;
    }

    public String mostrarDelta(){
        return String.valueOf(deltas);
    }

    public void addTempoMs(double tempoMs) {
        if (!primeiroEvento) {
            double delta = tempoMs - ultimoTempoMs;
            deltas.add(delta);
        } else {
            primeiroEvento = false;
            primeiroTempoMs = tempoMs;
        }
        ultimoTempoMs = tempoMs;
    }


    public int getTotalLeituras() {
        return deltas.size() + 1;
    }

    public String getFrequenciaEsperadaHz(){
        return  String.valueOf(frequenciaEsperadaHz);
    }

    public double getMediaMs() {
        if (deltas.isEmpty()) return 0;
        double soma = 0;
        for (double d : deltas) soma += d;
        return soma / deltas.size();
    }

    public double getMediaHz() {
        return getFrequenciaMediaRealHz();
    }

    public double getFrequenciaMediaRealHz() {
        if (primeiroEvento || deltas.isEmpty()) return 0;

        double duracaoTotalMs = ultimoTempoMs - primeiroTempoMs;
        if (duracaoTotalMs <= 0) return 0;

        return (deltas.size() * 1000.0) / duracaoTotalMs;
    }

    public double getMinMs() {
        if (deltas.isEmpty()) return 0;
        double min = Double.MAX_VALUE;
        for (double d : deltas) if (d < min) min = d;
        return min == Double.MAX_VALUE ? 0 : min;
    }

    public double getMaxMs() {
        if (deltas.isEmpty()) return 0;
        double max = -Double.MAX_VALUE;
        for (double d : deltas) if (d > max) max = d;
        return max == -Double.MAX_VALUE ? 0 : max;
    }

    public double getMedianaMs() {
        return getPercentil(0.5);
    }

    public double getQ1() {
        return getPercentil(0.25);
    }

    public double getQ3() {
        return getPercentil(0.75);
    }

    public double getPercentil(double percent) {
        if (deltas.isEmpty()) return 0;

        List<Double> sorted = new ArrayList<>(deltas);
        Collections.sort(sorted);

        double pos = percent * (sorted.size() - 1);
        int base = (int) pos;
        double resto = pos - base;

        if (base >= sorted.size() - 1) return sorted.get(sorted.size() - 1);

        return sorted.get(base) + resto * (sorted.get(base + 1) - sorted.get(base));
    }

    public double getAssimetria() {
        double media = getMediaMs();
        double mediana = getMedianaMs();
        double desvioPadrao = getDesvioPadrao();
        if (desvioPadrao == 0) return 0;
        return 3 * (media - mediana) / desvioPadrao;
    }

    public double getDesvioPadrao() {
        if (deltas.isEmpty()) return 0;

        double media = getMediaMs();
        double somaQuadrados = 0;

        for (double d : deltas) {
            double diff = d - media;
            somaQuadrados += diff * diff;
        }

        double variancia = somaQuadrados / deltas.size(); // mesma lógica do average()
        return Math.sqrt(variancia);
    }

    public int getLeiturasAcimaDoEsperado() {
        int count = 0;
        for (double d : deltas) {
            if (d > intervaloEsperadoMs) count++;
        }
        return count;
    }

    public double getPorcentagemAcimaDoEsperado() {
        int total = deltas.size();
        if (total == 0) return 0;
        return getLeiturasAcimaDoEsperado() * 100.0 / total;
    }

    public List<Double> getDeltas() {
        return new ArrayList<>(deltas);
    }
    public String gerarRelatorioCsv(String nomeSensor) {
        StringBuilder sb = new StringBuilder();

        sb.append("Sensor,").append(nomeSensor).append("\n");
        sb.append("Frequencia esperada (Hz),").append(frequenciaEsperadaHz).append("\n");
        sb.append("Media (ms),").append(getMediaMs()).append("\n");
        sb.append("Media (Hz) - intervalo real da tarefa,").append(getFrequenciaMediaRealHz()).append("\n");
        sb.append("Minimo (ms),").append(getMinMs()).append("\n");
        sb.append("Maximo (ms),").append(getMaxMs()).append("\n");
        sb.append("Mediana (ms),").append(getMedianaMs()).append("\n");
        sb.append("Q1 (ms),").append(getQ1()).append("\n");
        sb.append("Q3 (ms),").append(getQ3()).append("\n");
        sb.append("Assimetria,").append(getAssimetria()).append("\n");
        sb.append("Leituras totais,").append(getTotalLeituras()).append("\n");
        sb.append("Leituras acima do esperado,").append(getLeiturasAcimaDoEsperado()).append("\n");
        sb.append("Porcentagem acima do esperado,").append(getPorcentagemAcimaDoEsperado()).append("%\n");

        return sb.toString();
    }

}

