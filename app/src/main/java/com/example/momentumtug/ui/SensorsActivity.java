package com.example.momentumtug.ui;

import static android.widget.Toast.makeText;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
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

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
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
        setContentView(R.layout.activity_main);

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
        sensorManager.unregisterListener(acelListener);
        sensorManager.unregisterListener(gyroListener);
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
        saveFiles();
        startActivity(new Intent(this, ResultsActivity.class));
        finish();

    }

    private void saveFiles(){

        try {
            // prepara pasta RegistrosMS em Downloads
            File downloadsDir = Environment.getExternalStoragePublicDirectory(
                    Environment.DIRECTORY_DOWNLOADS);
            File registrosDir = new File(downloadsDir, "RegistrosMS");
            if (!registrosDir.exists()) registrosDir.mkdirs();

            String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss",
                    Locale.getDefault()).format(new Date());
            Intent shareIntent = new Intent(Intent.ACTION_SEND_MULTIPLE);
            shareIntent.setType("*/*");

            String nome = "teste";

                // acel data csv e txt
                File arquivoAcel = new File(registrosDir,
                        nome + "_acelData_" + timestamp + ".csv");
                FileWriter writer = new FileWriter(arquivoAcel);
                writer.write(acelData.toString()); writer.close();

                File arquivoAcelTxt = new File(registrosDir, nome + "_acelData_" + timestamp + ".txt");
                FileWriter writerTxt = new FileWriter(arquivoAcelTxt);
                writerTxt.write(acelData.toString()); writerTxt.close();
                dadosUris.add(FileProvider.getUriForFile(this,
                        getPackageName() + ".fileprovider", arquivoAcelTxt));


                dadosUris.add(FileProvider.getUriForFile(this,
                        getPackageName() + ".fileprovider", arquivoAcel));
                // acel stats
                File statsAcel = new File(registrosDir,
                        nome + "_acelStats_" + timestamp + ".csv");
                FileWriter writerStats = new FileWriter(statsAcel);
                writerStats.write(dataAcel.gerarRelatorioCsv("Acelerômetro")); writerStats.close();
                dadosUris.add(FileProvider.getUriForFile(this,
                        getPackageName() + ".fileprovider", statsAcel));

                // gyro data csv e txt
                File arquivoGyro = new File(registrosDir,
                        nome + "_gyroData_" + timestamp + ".csv");
                FileWriter writer2 = new FileWriter(arquivoGyro);
                writer2.write(gyroData.toString()); writer2.close();

                File arquivoGyroTxt = new File(registrosDir, nome + "_gyroData_" + timestamp + ".txt");
                FileWriter writerGyroTxt = new FileWriter(arquivoGyroTxt);
                writerGyroTxt.write(gyroData.toString()); writerGyroTxt.close();
                dadosUris.add(FileProvider.getUriForFile(this,
                        getPackageName() + ".fileprovider", arquivoGyroTxt));

                dadosUris.add(FileProvider.getUriForFile(this,
                        getPackageName() + ".fileprovider", arquivoGyro));
                // gyro stats
                File statsGyro = new File(registrosDir,
                        nome + "_gyroStats_" + timestamp + ".csv");
                FileWriter writerStatsGyro = new FileWriter(statsGyro);
                writerStatsGyro.write(dataGyro.gerarRelatorioCsv("Giroscópio")); writerStatsGyro.close();
                dadosUris.add(FileProvider.getUriForFile(this,
                        getPackageName() + ".fileprovider", statsGyro));
        } catch (IOException e) {
            makeText(getApplicationContext(), "Error saving files", Toast.LENGTH_SHORT).show();
            e.printStackTrace();
        }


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
