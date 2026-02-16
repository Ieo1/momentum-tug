package com.example.momentumtug.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.RadioButton;
import android.widget.RadioGroup;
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

    private GraphView graphViewGyro;
    private GraphView graphViewAcel;
    private TextView tvResultsPoints;
    
    private DataTransform.ProcessedData processedGyroRigoroso;
    private DataTransform.ProcessedData processedGyroPadrao;
    private DataTransform.ProcessedData processedGyroFlexivel;

    private DataTransform.ProcessedData processedAcelRigoroso;
    private DataTransform.ProcessedData processedAcelPadrao;
    private DataTransform.ProcessedData processedAcelFlexivel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_results);

        graphViewGyro = findViewById(R.id.graph_view_gyro);
        graphViewAcel = findViewById(R.id.graph_view_acel);
        graphViewGyro.setAsAcelGraph(false);
        graphViewAcel.setAsAcelGraph(true);

        tvResultsPoints = findViewById(R.id.tv_results_points);
        RadioGroup rgRigor = findViewById(R.id.rg_rigor);
        Button btnBack = findViewById(R.id.btn_back);

        TaskData config = TaskData.getInstance();
        
        // --- PROCESSAMENTO INICIAL (TODOS OS NÍVEIS) ---
        String gyroRawData = config.getCsvBrutoGyro();
        String acelRawData = config.getCsvBrutoAcel();

        if (gyroRawData != null) {
            processedGyroRigoroso = DataTransform.getProcessedGyroData(gyroRawData, DataTransform.RIG_STABILITY_0, DataTransform.RIG_STABILITY_OTHER);
            processedGyroPadrao = DataTransform.getProcessedGyroData(gyroRawData, DataTransform.STD_STABILITY_0, DataTransform.STD_STABILITY_OTHER);
            processedGyroFlexivel = DataTransform.getProcessedGyroData(gyroRawData, DataTransform.FLEX_STABILITY_0, DataTransform.FLEX_STABILITY_OTHER);
        }

        if (acelRawData != null) {
            // Rigoroso
            float startTimeRig = -1, endTimeRig = -1;
            if (processedGyroRigoroso != null && processedGyroRigoroso.keyPoints.size() >= 2) {
                if (processedGyroRigoroso.keyPoints.get(0) != null) startTimeRig = processedGyroRigoroso.keyPoints.get(0).getTime();
                if (processedGyroRigoroso.keyPoints.get(1) != null) endTimeRig = processedGyroRigoroso.keyPoints.get(1).getTime();
            }
            processedAcelRigoroso = DataTransform.getProcessedAcelData(acelRawData, startTimeRig, endTimeRig);

            // Padrao
            float startTimeStd = -1, endTimeStd = -1;
            if (processedGyroPadrao != null && processedGyroPadrao.keyPoints.size() >= 2) {
                if (processedGyroPadrao.keyPoints.get(0) != null) startTimeStd = processedGyroPadrao.keyPoints.get(0).getTime();
                if (processedGyroPadrao.keyPoints.get(1) != null) endTimeStd = processedGyroPadrao.keyPoints.get(1).getTime();
            }
            processedAcelPadrao = DataTransform.getProcessedAcelData(acelRawData, startTimeStd, endTimeStd);

            // Flexivel
            float startTimeFlex = -1, endTimeFlex = -1;
            if (processedGyroFlexivel != null && processedGyroFlexivel.keyPoints.size() >= 2) {
                if (processedGyroFlexivel.keyPoints.get(0) != null) startTimeFlex = processedGyroFlexivel.keyPoints.get(0).getTime();
                if (processedGyroFlexivel.keyPoints.get(1) != null) endTimeFlex = processedGyroFlexivel.keyPoints.get(1).getTime();
            }
            processedAcelFlexivel = DataTransform.getProcessedAcelData(acelRawData, startTimeFlex, endTimeFlex);
        }

        // --- EXIBIÇÃO PADRÃO ---
        updateUI(processedGyroPadrao, processedAcelPadrao);

        // --- LISTENERS PARA TROCA DE RIGOR ---
        rgRigor.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.rb_rigoroso) {
                updateUI(processedGyroRigoroso, processedAcelRigoroso);
            } else if (checkedId == R.id.rb_padrao) {
                updateUI(processedGyroPadrao, processedAcelPadrao);
            } else if (checkedId == R.id.rb_flexivel) {
                updateUI(processedGyroFlexivel, processedAcelFlexivel);
            }
        });

        btnBack.setOnClickListener(v -> {
            TaskData.getInstance().clear();
            Intent intent = new Intent(this, SensorsActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }

    private void updateUI(DataTransform.ProcessedData gyroData, DataTransform.ProcessedData acelData) {
        if (gyroData == null || acelData == null) return;

        graphViewGyro.setData(gyroData.points);
        graphViewGyro.setKeyPoints(gyroData.keyPoints);

        List<TimeSeriesPoint> gyroStartEndPoints = new ArrayList<>();
        if (gyroData.keyPoints.size() >= 2) {
            if (gyroData.keyPoints.get(0) != null) gyroStartEndPoints.add(gyroData.keyPoints.get(0));
            if (gyroData.keyPoints.get(1) != null) gyroStartEndPoints.add(gyroData.keyPoints.get(1));
        }

        graphViewAcel.setData(acelData.points);
        graphViewAcel.setKeyPoints(acelData.keyPoints);
        graphViewAcel.setExtraKeyPoints(gyroStartEndPoints);

        displayCalculatedResults(gyroData, acelData, tvResultsPoints);
    }

    private void displayCalculatedResults(DataTransform.ProcessedData gyroData, DataTransform.ProcessedData acelData, TextView tv) {
        if (gyroData == null || gyroData.keyPoints.size() < 5 || acelData == null || acelData.keyPoints.size() < 2) {
            tv.setText("Dados insuficientes para os cálculos.");
            return;
        }

        TimeSeriesPoint pInicio = gyroData.keyPoints.get(0);
        TimeSeriesPoint pFim = gyroData.keyPoints.get(1);
        TimeSeriesPoint pG1 = gyroData.keyPoints.get(3);
        TimeSeriesPoint pG2 = gyroData.keyPoints.get(4);

        TimeSeriesPoint pA1 = acelData.keyPoints.get(0);
        TimeSeriesPoint pA2 = acelData.keyPoints.get(1);

        if (pInicio == null || pFim == null || pG1 == null || pG2 == null || pA1 == null || pA2 == null) {
            tv.setText("Alguns pontos chave não foram identificados para este nível de rigor.");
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
        sb.append(String.format(Locale.US, "Pico em A1: %.3f s ; %.4f m/s²\n", pA1.getTime() / 1000.0, pA1.getValue()));
        sb.append(String.format(Locale.US, "Pico em A2: %.3f s ; %.4f m/s²\n", pA2.getTime() / 1000.0, pA2.getValue()));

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
