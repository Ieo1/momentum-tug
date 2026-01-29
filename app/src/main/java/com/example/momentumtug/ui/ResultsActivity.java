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

public class ResultsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_results);

        GraphView graphView = findViewById(R.id.graph_view);
        TextView tvStats = findViewById(R.id.tv_stats);
        Button btnBack = findViewById(R.id.btn_back);

        // Get gyroscope data from TaskData singleton for processing and plotting
        String gyroRawData = TaskData.getInstance().getCsvBrutoGyro();

        if (gyroRawData != null) {
            // Perform transformation and key point identification
            DataTransform.ProcessedData processedData = DataTransform.getProcessedData(gyroRawData);
            
            graphView.setData(processedData.points);
            graphView.setHighlightedPoints(processedData.keyPoints);
            
            tvStats.setText("Pontos do Giroscópio processados: " + processedData.points.size());
        } else {
            tvStats.setText("Nenhum dado de giroscópio encontrado para processar.");
        }

        btnBack.setOnClickListener(v -> {
            // Limpa os dados de tarefa para garantir um novo início
            TaskData.getInstance().clear();
            
            // Inicia SensorsActivity com flags para limpar a pilha e criar uma nova instância "do zero"
            Intent intent = new Intent(this, SensorsActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        // Garante o mesmo comportamento ao usar o botão físico de voltar
        TaskData.getInstance().clear();
        Intent intent = new Intent(this, SensorsActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
