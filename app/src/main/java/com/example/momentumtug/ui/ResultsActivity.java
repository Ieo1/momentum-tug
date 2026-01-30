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

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ResultsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_results);

        GraphView graphViewGyro = findViewById(R.id.graph_view_gyro);
        GraphView graphViewAcel = findViewById(R.id.graph_view_acel);
        TextView tvResultsPoints = findViewById(R.id.tv_results_points);
        Button btnBack = findViewById(R.id.btn_back);

        TaskData config = TaskData.getInstance();
        
        float gyroStartTime = -1;
        float gyroEndTime = -1;
        List<TimeSeriesPoint> gyroStartEndPoints = new ArrayList<>();
        
        DataTransform.ProcessedData processedGyro = null;
        DataTransform.ProcessedData processedAcel = null;

        // --- Processamento do Giroscópio ---
        String gyroRawData = config.getCsvBrutoGyro();
        if (gyroRawData != null) {
            processedGyro = DataTransform.getProcessedGyroData(gyroRawData);
            
            graphViewGyro.setAsAcelGraph(false);
            graphViewGyro.setData(processedGyro.points);
            graphViewGyro.setKeyPoints(processedGyro.keyPoints);
            
            if (processedGyro.keyPoints.size() >= 2) {
                TimeSeriesPoint pStart = processedGyro.keyPoints.get(0);
                TimeSeriesPoint pEnd = processedGyro.keyPoints.get(1);
                if (pStart != null) {
                    gyroStartTime = pStart.getTime();
                    gyroStartEndPoints.add(pStart);
                }
                if (pEnd != null) {
                    gyroEndTime = pEnd.getTime();
                    gyroStartEndPoints.add(pEnd);
                }
            }
        }

        // --- Processamento do Acelerômetro ---
        String acelRawData = config.getCsvBrutoAcel();
        if (acelRawData != null) {
            processedAcel = DataTransform.getProcessedAcelData(acelRawData, gyroStartTime, gyroEndTime);
            
            graphViewAcel.setAsAcelGraph(true);
            graphViewAcel.setData(processedAcel.points);
            graphViewAcel.setKeyPoints(processedAcel.keyPoints); // A1 e A2
            graphViewAcel.setExtraKeyPoints(gyroStartEndPoints); // Inicio e Fim (Vermelhos)
        }

        // --- Exibir Resultados Consolidados ---
        displayCalculatedResults(processedGyro, processedAcel, tvResultsPoints);

        btnBack.setOnClickListener(v -> {
            TaskData.getInstance().clear();
            Intent intent = new Intent(this, SensorsActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }

    private void displayCalculatedResults(DataTransform.ProcessedData gyroData, DataTransform.ProcessedData acelData, TextView tv) {
        if (gyroData == null || gyroData.keyPoints.size() < 5 || acelData == null || acelData.keyPoints.size() < 2) {
            tv.setText("Dados insuficientes para os cálculos.");
            return;
        }

        // Giroscópio: [0:Inicio, 1:Fim, 2:G0, 3:G1, 4:G2]
        TimeSeriesPoint pInicio = gyroData.keyPoints.get(0);
        TimeSeriesPoint pFim = gyroData.keyPoints.get(1);
        TimeSeriesPoint pG1 = gyroData.keyPoints.get(3);
        TimeSeriesPoint pG2 = gyroData.keyPoints.get(4);

        // Acelerômetro: [0:A1, 1:A2]
        TimeSeriesPoint pA1 = acelData.keyPoints.get(0);
        TimeSeriesPoint pA2 = acelData.keyPoints.get(1);

        if (pInicio == null || pFim == null || pG1 == null || pG2 == null || pA1 == null || pA2 == null) {
            tv.setText("Alguns pontos chave não foram identificados corretamente.");
            return;
        }

        float totalDuration = 0;
        if (!gyroData.points.isEmpty()) {
            totalDuration = gyroData.points.get(gyroData.points.size() - 1).getTime() - gyroData.points.get(0).getTime();
        }

        StringBuilder sb = new StringBuilder();
        
        sb.append(String.format(Locale.US, "Duração total: %.3f s\n", totalDuration / 1000.0));
        sb.append(String.format(Locale.US, "Duração de movimento: %.3f s\n", (pFim.getTime() - pInicio.getTime()) / 1000.0));
        sb.append(String.format(Locale.US, "Tempo de subida: %.3f s\n", (pA1.getTime() - pInicio.getTime()) / 1000.0));
        sb.append(String.format(Locale.US, "Tempo de ida: %.3f s\n", (pG1.getTime() - pA1.getTime()) / 1000.0));
        sb.append(String.format(Locale.US, "Tempo de retorno: %.3f s\n", (pA2.getTime() - pG1.getTime()) / 1000.0));
        sb.append(String.format(Locale.US, "Tempo de descida: %.3f s\n", (pFim.getTime() - pA2.getTime()) / 1000.0));

        sb.append("\n");

        sb.append(String.format(Locale.US, "Pico em G1: %.3f s ; %.4f rad/s\n", pG1.getTime() / 1000.0, pG1.getValue()));
        sb.append(String.format(Locale.US, "Pico em G2: %.3f s ; %.4f rad/s\n", pG2.getTime() / 1000.0, pG2.getValue()));
        sb.append(String.format(Locale.US, "Pico em A1: %.3f s ; %.4f rad/s\n", pA1.getTime() / 1000.0, pA1.getValue()));
        sb.append(String.format(Locale.US, "Pico em A2: %.3f s ; %.4f rad/s\n", pA2.getTime() / 1000.0, pA2.getValue()));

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
