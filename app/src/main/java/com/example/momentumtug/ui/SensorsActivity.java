package com.example.momentumtug.ui;

import static android.widget.Toast.makeText;

import android.app.AlertDialog;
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
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.lifecycle.ViewModelProvider;

import com.example.momentumtug.R;
import com.example.momentumtug.utility.DataManager.SensorDataCollector;
import com.example.momentumtug.utility.DataManager.SensorViewModel;
import com.example.momentumtug.utility.DataManager.TaskData;

import java.io.File;
import java.io.FileWriter;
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
    private int readAcel = 0, readGyro = 0;

    private Button buttonAction;

    private SensorManager sensorManager;
    private Sensor acelSensor, gyroSensor;

    private long startTime;

    private Boolean rodando = false;

    private int inputFrequencia = 1000;

    private boolean isRecording = false;

    //exibição frequencia tempo real
    private TextView tvFreqAcel, tvFreqGyro;

    private long getIntervaloGravacaoMs() {
        return 1000L / inputFrequencia;
    }

    //Tratamento dos dados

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
        View decorView = getWindow().getDecorView();
        int uiOptions = View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_FULLSCREEN;
        decorView.setSystemUiVisibility(uiOptions);
        setContentView(R.layout.activity_sensors);

        //preparações

        acelData = new StringBuilder("Tempo, X, Y, Z");
        gyroData = new StringBuilder("Tempo, X, Y, Z");

        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.US);
        symbols.setDecimalSeparator('.');
        decimalFormat = new DecimalFormat("0.00", symbols);

        dataAcel = new SensorDataCollector(inputFrequencia);
        dataGyro = new SensorDataCollector(inputFrequencia);

        dadosUris = new ArrayList<>();

        buttonAction = findViewById(R.id.button_sensors_action);

        buttonAction.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (!rodando){
                    iniciarLeitura();
                } else {
                    taskEnd();
                }
            }
        });

        //frequencia de captura em tempo real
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
                acelData.append("\n").append(tempoStr)
                        .append(",").append(event.values[0])
                        .append(",").append(event.values[1])
                        .append(",").append(event.values[2]);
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
                gyroData.append("\n").append(tempoStr)
                        .append(",").append(event.values[0])
                        .append(",").append(event.values[1])
                        .append(",").append(event.values[2]);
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

        // Passa os dados para o TaskData e inicia a ResultsActivity
        TaskData.getInstance().setAcelData(
                dataAcel.gerarRelatorioCsv("Acelerômetro"),
                acelData.toString()
        );
        TaskData.getInstance().setGyroData(
                dataGyro.gerarRelatorioCsv("Giroscópio"),
                gyroData.toString()
        );
        
        Intent intent = new Intent(this, ResultsActivity.class);
        startActivity(intent);
    }

    private void saveFiles() {
        try {
            String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
            String nome = "teste";
            String folder = "RegistrosMS"; // subpasta dentro de Downloads

            dadosUris.clear(); // garante lista limpa

            // Acelerômetro
            Uri uriAcelCsv = salvarTextoEmDownloads(
                    folder,
                    nome + "_acelData_" + timestamp + ".csv",
                    "text/csv",
                    acelData.toString()
            );
            dadosUris.add(uriAcelCsv);

            Uri uriAcelTxt = salvarTextoEmDownloads(
                    folder,
                    nome + "_acelData_" + timestamp + ".txt",
                    "text/plain",
                    acelData.toString()
            );
            dadosUris.add(uriAcelTxt);

            Uri uriAcelStats = salvarTextoEmDownloads(
                    folder,
                    nome + "_acelStats_" + timestamp + ".csv",
                    "text/csv",
                    dataAcel.gerarRelatorioCsv("Acelerômetro")
            );
            dadosUris.add(uriAcelStats);

            // Giroscópio
            Uri uriGyroCsv = salvarTextoEmDownloads(
                    folder,
                    nome + "_gyroData_" + timestamp + ".csv",
                    "text/csv",
                    gyroData.toString()
            );
            dadosUris.add(uriGyroCsv);

            Uri uriGyroTxt = salvarTextoEmDownloads(
                    folder,
                    nome + "_gyroData_" + timestamp + ".txt",
                    "text/plain",
                    gyroData.toString()
            );
            dadosUris.add(uriGyroTxt);

            Uri uriGyroStats = salvarTextoEmDownloads(
                    folder,
                    nome + "_gyroStats_" + timestamp + ".csv",
                    "text/csv",
                    dataGyro.gerarRelatorioCsv("Giroscópio")
            );
            dadosUris.add(uriGyroStats);

            Toast.makeText(this, "Arquivos salvos em Downloads/" + folder, Toast.LENGTH_LONG).show();

        } catch (Exception e) {
            Toast.makeText(this, "Erro ao salvar: " + e.getClass().getSimpleName(), Toast.LENGTH_LONG).show();
            e.printStackTrace();
        }
    }

    private Uri salvarTextoEmDownloads(String relativeDir, String fileName, String mimeType, String content)
            throws IOException {

        ContentResolver resolver = getContentResolver();
        ContentValues values = new ContentValues();

        values.put(MediaStore.MediaColumns.DISPLAY_NAME, fileName);
        values.put(MediaStore.MediaColumns.MIME_TYPE, mimeType);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // Android 10+ (Scoped Storage)
            values.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/" + relativeDir);
            values.put(MediaStore.MediaColumns.IS_PENDING, 1);
        } else {
            // Android 9- (precisa de permissão WRITE_EXTERNAL_STORAGE em runtime)
            File downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
            File dir = new File(downloads, relativeDir);
            if (!dir.exists()) dir.mkdirs();
            File outFile = new File(dir, fileName);
            values.put(MediaStore.MediaColumns.DATA, outFile.getAbsolutePath());
        }

        Uri collection = null;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI;
        }
        Uri uri = resolver.insert(collection, values);
        if (uri == null) throw new IOException("Falha ao criar item no MediaStore: " + fileName);

        try (OutputStream os = resolver.openOutputStream(uri);
             OutputStreamWriter writer = new OutputStreamWriter(os, StandardCharsets.UTF_8)) {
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
        if (sensorManager != null){
            sensorManager.unregisterListener(acelListener);
            sensorManager.unregisterListener(gyroListener);
        }
        sensorViewModel.resetar();
    }
}
