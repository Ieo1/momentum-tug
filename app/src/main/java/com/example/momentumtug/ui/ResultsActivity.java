package com.example.momentumtug.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.example.momentumtug.R;
import com.example.momentumtug.utility.Graphic.TimeSeriesPoint;
import com.example.momentumtug.utility.DataManager.DataTransform;
import com.example.momentumtug.utility.DataManager.TaskData;
import com.example.momentumtug.utility.Graphic.GraphView;

import java.util.List;
import java.util.Locale;

public class ResultsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_results);

        GraphView graphView = findViewById(R.id.graph_view);
        TextView tvStats = findViewById(R.id.tv_stats);
        TextView tvResultsPoints = findViewById(R.id.tv_results_points);
        TextView tvAnalysisParams = findViewById(R.id.tv_analysis_params);
        Button btnBack = findViewById(R.id.btn_back);

        TaskData config = TaskData.getInstance();

        // Get gyroscope data from TaskData singleton for processing and plotting
        String gyroRawData = config.getCsvBrutoGyro();

        if (gyroRawData != null) {
            // Perform transformation and key point identification
            DataTransform.ProcessedData processedData = DataTransform.getProcessedData(gyroRawData);
            
            graphView.setData(processedData.points);
            graphView.setHighlightedPoints(processedData.keyPoints);
            
            tvStats.setText("Pontos do Giroscópio processados: " + processedData.points.size());

            // Populate Results Points
            displayResults(processedData.keyPoints, tvResultsPoints);

            // Populate Analysis Parameters
            displayParameters(config, tvAnalysisParams);

        } else {
            tvStats.setText("Nenhum dado de giroscópio encontrado para processar.");
        }

        btnBack.setOnClickListener(v -> {
            TaskData.getInstance().clear();
            Intent intent = new Intent(this, SensorsActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }

    private void displayResults(List<TimeSeriesPoint> keyPoints, TextView tv) {
        if (keyPoints == null || keyPoints.size() < 5) {
            tv.setText("Dados de pontos chave insuficientes.");
            return;
        }

        String[] labels = {"Início", "Fim", "G0", "Pico 1", "Pico 2"};
        // Note: identifyKeyPoints order is [Inicio, Fim, G0, Peak1, Peak2]
        // But the user requested: Início, G0, Pico 1, Pico 2, Fim
        int[] displayOrder = {0, 2, 3, 4, 1}; 

        StringBuilder sb = new StringBuilder();
        for (int index : displayOrder) {
            TimeSeriesPoint p = keyPoints.get(index);
            String label = labels[index];
            if (p != null) {
                sb.append(String.format(Locale.US, "%s: T=%.2fms, Mag=%.4f\n", label, p.getTime(), p.getValue()));
            } else {
                sb.append(label).append(": Não identificado\n");
            }
        }
        tv.setText(sb.toString());
    }

    private void displayParameters(TaskData config, TextView tv) {
        StringBuilder sb = new StringBuilder();
        sb.append("K-means: ").append(config.getKmeansStates()).append(" estados\n");
        sb.append("Estabilidade: S0=").append(config.getStabilityState0())
          .append(", Outros=").append(config.getStabilityOther()).append("\n");
        
        sb.append("Início: Look-back ").append(config.isLookbackStart() ? "Sim" : "Não");
        if (config.isLookbackStart()) sb.append(" (").append(config.getLookbackStartSamples()).append(" amostras)");
        sb.append("\n");

        sb.append("Fim: Look-back ").append(config.isLookbackEnd() ? "Sim" : "Não");
        if (config.isLookbackEnd()) sb.append(" (").append(config.getLookbackEndSamples()).append(" amostras)");
        
        tv.setText(sb.toString());
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        TaskData.getInstance().clear();
        Intent intent = new Intent(this, SensorsActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
