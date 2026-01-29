package com.example.momentumtug.ui;

import static android.widget.Toast.makeText;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.momentumtug.R;
import com.example.momentumtug.utility.DataManager.SensorDataCollector;
import com.example.momentumtug.utility.DataManager.SensorViewModel;
import com.example.momentumtug.utility.DataManager.TaskData;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

public class SensorsActivity extends AppCompatActivity {

    private StringBuilder acelData, gyroData;
    private Button buttonAction;
    private SensorManager sensorManager;
    private Sensor acelSensor, gyroSensor;
    private long startTime;
    private Boolean rodando = false;
    private int inputFrequencia = 1000;
    private TextView tvFreqAcel, tvFreqGyro;

    // UI elements for parameters
    private EditText etKmeans, etStability0, etStabilityOther, etLookbackStartSamples, etLookbackEndSamples;
    private CheckBox cbLookbackStart, cbLookbackEnd;

    private long getIntervaloGravacaoMs() {
        return 1000L / inputFrequencia;
    }

    private ArrayList<Uri> dadosUris;
    private SensorViewModel sensorViewModel;
    private DecimalFormat decimalFormat;
    private SensorDataCollector dataAcel, dataGyro;
    private long ultimoGravadoAcelMs = 0, ultimoGravadoGyroMs = 0;

    @Override
    protected void onCreate (Bundle savedInstanteState){
        super.onCreate(savedInstanteState);

        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null){
            actionBar.hide();
        }
        getWindow().setFlags(
                WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);
        setContentView(R.layout.activity_sensors);

        acelData = new StringBuilder("Tempo, X, Y, Z");
        gyroData = new StringBuilder("Tempo, X, Y, Z");

        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.US);
        symbols.setDecimalSeparator('.');
        decimalFormat = new DecimalFormat("0.00", symbols);

        dataAcel = new SensorDataCollector(inputFrequencia);
        dataGyro = new SensorDataCollector(inputFrequencia);
        dadosUris = new ArrayList<>();

        // Initialize UI for parameters
        etKmeans = findViewById(R.id.et_kmeans_states);
        etStability0 = findViewById(R.id.et_stability_0);
        etStabilityOther = findViewById(R.id.et_stability_other);
        etLookbackStartSamples = findViewById(R.id.et_lookback_start_samples);
        etLookbackEndSamples = findViewById(R.id.et_lookback_end_samples);
        cbLookbackStart = findViewById(R.id.cb_lookback_start);
        cbLookbackEnd = findViewById(R.id.cb_lookback_end);

        // Set default values in UI
        TaskData config = TaskData.getInstance();
        etKmeans.setText(String.valueOf(config.getKmeansStates()));
        etStability0.setText(String.valueOf(config.getStabilityState0()));
        etStabilityOther.setText(String.valueOf(config.getStabilityOther()));
        etLookbackStartSamples.setText(String.valueOf(config.getLookbackStartSamples()));
        etLookbackEndSamples.setText(String.valueOf(config.getLookbackEndSamples()));
        cbLookbackStart.setChecked(config.isLookbackStart());
        cbLookbackEnd.setChecked(config.isLookbackEnd());

        buttonAction = findViewById(R.id.button_sensors_action);
        buttonAction.setOnClickListener(v -> {
            if (!rodando){
                saveParametersToTaskData();
                iniciarLeitura();
            } else {
                taskEnd();
            }
        });

        tvFreqAcel = findViewById(R.id.textView_sensors_freqAcel);
        tvFreqGyro = findViewById(R.id.textView_sensors_freqGyro);

        sensorViewModel = new ViewModelProvider(this).get(SensorViewModel.class);
        sensorViewModel.getFreqAcel().observe(this, frequencia -> {
            tvFreqAcel.setText(String.format(Locale.getDefault(), "%.1f Hz", frequencia));
        });
        sensorViewModel.getFreqGyro().observe(this, frequencia -> {
            tvFreqGyro.setText(String.format(Locale.getDefault(), "%.1f Hz", frequencia));
        });
    }

    private void saveParametersToTaskData() {
        TaskData config = TaskData.getInstance();
        try {
            config.setKmeansStates(Integer.parseInt(etKmeans.getText().toString()));
            config.setStabilityState0(Integer.parseInt(etStability0.getText().toString()));
            config.setStabilityOther(Integer.parseInt(etStabilityOther.getText().toString()));
            config.setLookbackStart(cbLookbackStart.isChecked());
            config.setLookbackStartSamples(Integer.parseInt(etLookbackStartSamples.getText().toString()));
            config.setLookbackEnd(cbLookbackEnd.isChecked());
            config.setLookbackEndSamples(Integer.parseInt(etLookbackEndSamples.getText().toString()));
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Erro nos parâmetros. Usando padrões.", Toast.LENGTH_SHORT).show();
        }
    }

    private void iniciarLeitura(){
        startTime = System.nanoTime();
        startSensorReading();
        buttonAction.setText("Encerrar");
        rodando = true;
    }

    private void startSensorReading(){
        try {
            sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
            acelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            if (acelSensor != null){
                int delay = calcularDelay(acelSensor);
                sensorManager.registerListener(acelListener, acelSensor, delay);
            }
            gyroSensor = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE);
            if (gyroSensor != null){
                int delay = calcularDelay(gyroSensor);
                sensorManager.registerListener(gyroListener, gyroSensor, delay);
            }
        } catch (Exception e) {
            makeText(getApplicationContext(), "Erro ao inicializar os sensores", Toast.LENGTH_SHORT).show();
            e.printStackTrace();
        }
    }

    private void stopSensorReading(){
        if (sensorManager != null) {
            sensorManager.unregisterListener(acelListener);
            sensorManager.unregisterListener(gyroListener);
        }
        sensorViewModel.resetar();
    }

    private int calcularDelay(Sensor sensor){
        int minDelay = sensor.getMinDelay();
        if (inputFrequencia == 1000) return minDelay;
        int req = 1000000 / inputFrequencia;
        return Math.max(req, minDelay);
    }

    private final SensorEventListener acelListener = new SensorEventListener() {
        @Override
        public void onSensorChanged(SensorEvent event) {
            if (!rodando) return;
            long now = System.currentTimeMillis();
            if (now - ultimoGravadoAcelMs >= getIntervaloGravacaoMs()){
                double tMs = (System.nanoTime() - startTime) /1_000_000.0;
                String tempoStr = decimalFormat.format(tMs);
                acelData.append("\n").append(tempoStr).append(",").append(event.values[0]).append(",").append(event.values[1]).append(",").append(event.values[2]);
                dataAcel.addTempoMs(tMs);
                ultimoGravadoAcelMs = now;
                sensorViewModel.processarEventoAcel(event.timestamp);
            }
        }
        @Override public void onAccuracyChanged (Sensor sensor, int accuracy){}
    };

    private final SensorEventListener gyroListener = new SensorEventListener() {
        @Override
        public void onSensorChanged(SensorEvent event) {
            if (!rodando) return;
            long now = System.currentTimeMillis();
            if (now - ultimoGravadoGyroMs >= getIntervaloGravacaoMs()) {
                double tMs = (System.nanoTime() - startTime) / 1_000_000.0;
                String tempoStr = decimalFormat.format(tMs);
                gyroData.append("\n").append(tempoStr).append(",").append(event.values[0]).append(",").append(event.values[1]).append(",").append(event.values[2]);
                dataGyro.addTempoMs(tMs);
                ultimoGravadoGyroMs = now;
                sensorViewModel.processarEventoGyro(event.timestamp);
            }
        }
        @Override public void onAccuracyChanged(Sensor sensor, int accuracy) {}
    };

    public void taskEnd(){
        rodando = false;
        saveFiles();
        stopSensorReading();
        TaskData.getInstance().setAcelData(dataAcel.gerarRelatorioCsv("Acelerômetro"), acelData.toString());
        TaskData.getInstance().setGyroData(dataGyro.gerarRelatorioCsv("Giroscópio"), gyroData.toString());
        Intent intent = new Intent(this, ResultsActivity.class);
        startActivity(intent);
    }

    private void saveFiles() {
        try {
            String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
            String nome = "teste";
            String folder = "RegistrosMS";
            dadosUris.clear();
            dadosUris.add(salvarTextoEmDownloads(folder, nome + "_acelData_" + timestamp + ".csv", "text/csv", acelData.toString()));
            dadosUris.add(salvarTextoEmDownloads(folder, nome + "_acelData_" + timestamp + ".txt", "text/plain", acelData.toString()));
            dadosUris.add(salvarTextoEmDownloads(folder, nome + "_acelStats_" + timestamp + ".csv", "text/csv", dataAcel.gerarRelatorioCsv("Acelerômetro")));
            dadosUris.add(salvarTextoEmDownloads(folder, nome + "_gyroData_" + timestamp + ".csv", "text/csv", gyroData.toString()));
            dadosUris.add(salvarTextoEmDownloads(folder, nome + "_gyroData_" + timestamp + ".txt", "text/plain", gyroData.toString()));
            dadosUris.add(salvarTextoEmDownloads(folder, nome + "_gyroStats_" + timestamp + ".csv", "text/csv", dataGyro.gerarRelatorioCsv("Giroscópio")));
            Toast.makeText(this, "Arquivos salvos em Downloads/" + folder, Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "Erro ao salvar: " + e.getClass().getSimpleName(), Toast.LENGTH_LONG).show();
            e.printStackTrace();
        }
    }

    private Uri salvarTextoEmDownloads(String relativeDir, String fileName, String mimeType, String content) throws IOException {
        ContentResolver resolver = getContentResolver();
        ContentValues values = new ContentValues();
        values.put(MediaStore.MediaColumns.DISPLAY_NAME, fileName);
        values.put(MediaStore.MediaColumns.MIME_TYPE, mimeType);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/" + relativeDir);
            values.put(MediaStore.MediaColumns.IS_PENDING, 1);
        } else {
            File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), relativeDir);
            if (!dir.exists()) dir.mkdirs();
            values.put(MediaStore.MediaColumns.DATA, new File(dir, fileName).getAbsolutePath());
        }
        Uri collection = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ? MediaStore.Downloads.EXTERNAL_CONTENT_URI : null;
        Uri uri = resolver.insert(collection, values);
        if (uri == null) throw new IOException("Falha ao criar item no MediaStore: " + fileName);
        try (OutputStream os = resolver.openOutputStream(uri); OutputStreamWriter writer = new OutputStreamWriter(os, StandardCharsets.UTF_8)) {
            writer.write(content);
            writer.flush();
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear();
            values.put(MediaStore.MediaColumns.IS_PENDING, 0);
            resolver.update(uri, values, null, null);
        }
        return uri;
    }

    @Override
    protected void onDestroy(){
        super.onDestroy();
        stopSensorReading();
    }
}
