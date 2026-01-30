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
        Button btnBack = findViewById(R.id.btn_back);

        TaskData config = TaskData.getInstance();
        String gyroRawData = config.getCsvBrutoGyro();

        if (gyroRawData != null) {
            DataTransform.ProcessedData processedData = DataTransform.getProcessedData(gyroRawData);
            
            graphView.setData(processedData.points);
            graphView.setHighlightedPoints(processedData.keyPoints);
            
            tvStats.setText("Pontos do Giroscópio processados: " + processedData.points.size());

            // Exibir resultados calculados
            displayCalculatedResults(processedData.keyPoints, tvResultsPoints);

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

    private void displayCalculatedResults(List<TimeSeriesPoint> keyPoints, TextView tv) {
        if (keyPoints == null || keyPoints.size() < 5) {
            tv.setText("Dados de pontos chave insuficientes para os cálculos.");
            return;
        }

        // Pontos na lista: [0:Inicio, 1:Fim, 2:G0, 3:G1 (Pico 1), 4:G2 (Pico 2)]
        TimeSeriesPoint pInicio = keyPoints.get(0);
        TimeSeriesPoint pFim = keyPoints.get(1);
        TimeSeriesPoint pG0 = keyPoints.get(2);
        TimeSeriesPoint pG1 = keyPoints.get(3);
        TimeSeriesPoint pG2 = keyPoints.get(4);

        if (pInicio == null || pFim == null || pG0 == null || pG1 == null || pG2 == null) {
            tv.setText("Alguns pontos chave não foram identificados.");
            return;
        }

        StringBuilder sb = new StringBuilder();
        
        // 1 a 5: Apenas valor de tempo (convertendo ms para s com 3 casas decimais)
        sb.append(String.format(Locale.US, "1. Duração total: %.3f s\n", (pFim.getTime() - pInicio.getTime()) / 1000.0));
        sb.append(String.format(Locale.US, "2. Tempo de subida: %.3f s\n", (pG0.getTime() - pInicio.getTime()) / 1000.0));
        sb.append(String.format(Locale.US, "3. Tempo de ida: %.3f s\n", (pG1.getTime() - pG0.getTime()) / 1000.0));
        sb.append(String.format(Locale.US, "4. Tempo de retorno: %.3f s\n", (pG2.getTime() - pG1.getTime()) / 1000.0));
        sb.append(String.format(Locale.US, "5. Tempo de descida: %.3f s\n", (pFim.getTime() - pG2.getTime()) / 1000.0));

        sb.append("\n");

        // 6 a 8: Tempo (s) e Amplitude (rad/s)
        sb.append(String.format(Locale.US, "6. G0: T=%.3f s, Amp=%.4f rad/s\n", pG0.getTime() / 1000.0, pG0.getValue()));
        sb.append(String.format(Locale.US, "7. G1: T=%.3f s, Amp=%.4f rad/s\n", pG1.getTime() / 1000.0, pG1.getValue()));
        sb.append(String.format(Locale.US, "8. G2: T=%.3f s, Amp=%.4f rad/s\n", pG2.getTime() / 1000.0, pG2.getValue()));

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
