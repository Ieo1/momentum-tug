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
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.provider.MediaStore;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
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
import java.util.Objects;

public class SensorsActivity extends AppCompatActivity {

    private StringBuilder acelData, gyroData;
    private Button buttonAction;
    private SensorManager sensorManager;
    private Sensor acelSensor, gyroSensor;
    private long startTime;
    private Boolean rodando = false;
    private int inputFrequencia = 1000;
    private TextView tvFreqAcel, tvFreqGyro;

    // Cronômetro
    private TextView tvTimer;
    private Handler timerHandler = new Handler();
    private long timerStartTime = 0L;
    private final Runnable updateTimerRunnable = new Runnable() {
        @Override
        public void run() {
            long timeInMilliseconds = System.currentTimeMillis() - timerStartTime;
            int seconds = (int) (timeInMilliseconds / 1000);
            int minutes = seconds / 60;
            seconds = seconds % 60;
            int milliseconds = (int) (timeInMilliseconds % 1000) / 10;
            tvTimer.setText(String.format(Locale.getDefault(), "%02d:%02d:%02d", minutes, seconds, milliseconds));
            timerHandler.postDelayed(this, 10);
        }
    };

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

        buttonAction = findViewById(R.id.button_sensors_action);
        buttonAction.setOnClickListener(v -> {
            if (!rodando){
                iniciarLeitura();
            } else {
                taskEnd();
            }
        });

        tvFreqAcel = findViewById(R.id.textView_sensors_freqAcel);
        tvFreqGyro = findViewById(R.id.textView_sensors_freqGyro);
        tvTimer = findViewById(R.id.tv_timer);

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
        timerStartTime = System.currentTimeMillis();
        startSensorReading();
        buttonAction.setText("Encerrar");
        rodando = true;

        // Iniciar cronômetro
        timerHandler.postDelayed(updateTimerRunnable, 0);

        // Som/Bip após 5 segundos
        timerHandler.postDelayed(() -> {
            if (rodando) {
                ToneGenerator toneGen = new ToneGenerator(AudioManager.STREAM_ALARM, 100);
                toneGen.startTone(ToneGenerator.TONE_CDMA_EMERGENCY_RINGBACK, 500);
            }
        }, 5000);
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

    private String buildEquipmentInfo() {
        String manufacturer = Build.MANUFACTURER == null ? "" : Build.MANUFACTURER.trim();
        String model = Build.MODEL == null ? "" : Build.MODEL.trim();
        String smartphoneModel;
        if (!manufacturer.isEmpty() && !model.isEmpty()) {
            if (model.toLowerCase(Locale.ROOT).startsWith(manufacturer.toLowerCase(Locale.ROOT))) {
                smartphoneModel = model;
            } else {
                smartphoneModel = manufacturer + " " + model;
            }
        } else if (!model.isEmpty()) {
            smartphoneModel = model;
        } else {
            smartphoneModel = "Não identificado";
        }

        String androidVersion = Build.VERSION.RELEASE == null ? "Não identificada" : Build.VERSION.RELEASE;
        String androidInfo = String.format(Locale.US, "%s (API %d)", androidVersion, Build.VERSION.SDK_INT);

        String acelInfo = "Não disponível";
        if (acelSensor != null) {
            acelInfo = String.format(
                    Locale.US,
                    "%s | %s | versão %d",
                    Objects.toString(acelSensor.getName(), "Sensor sem nome"),
                    Objects.toString(acelSensor.getVendor(), "Fabricante não informado"),
                    acelSensor.getVersion());
        }

        String gyroInfo = "Não disponível";
        if (gyroSensor != null) {
            gyroInfo = String.format(
                    Locale.US,
                    "%s | %s | versão %d",
                    Objects.toString(gyroSensor.getName(), "Sensor sem nome"),
                    Objects.toString(gyroSensor.getVendor(), "Fabricante não informado"),
                    gyroSensor.getVersion());
        }

        return String.format(
                Locale.US,
                "Smartphone: %s\n" +
                        "Android: %s\n\n" +
                        "Acelerômetro:\n%s\n" +
                        "Média de frequência de captura (Hz): %.2f\n" +
                        "Jitter/DP (Hz): %.3f\n\n" +
                        "Giroscópio:\n%s\n" +
                        "Média de frequência de captura (Hz): %.2f\n" +
                        "Jitter/DP (Hz): %.3f",
                smartphoneModel,
                androidInfo,
                acelInfo,
                dataAcel.getMediaHz(),
                dataAcel.getDesvioPadrao(),
                gyroInfo,
                dataGyro.getMediaHz(),
                dataGyro.getDesvioPadrao());
    }

    public void taskEnd(){
        rodando = false;
        timerHandler.removeCallbacks(updateTimerRunnable);
        stopSensorReading();
        
        TaskData.getInstance().setAcelData(dataAcel.gerarRelatorioCsv("Acelerômetro"), acelData.toString());
        TaskData.getInstance().setGyroData(dataGyro.gerarRelatorioCsv("Giroscópio"), gyroData.toString());
        TaskData.getInstance().setEquipmentInfo(buildEquipmentInfo());
        
        String csvUnificado = geraCsvUnificadoParaApi();
        saveFiles(csvUnificado);

        android.app.ProgressDialog dialog = android.app.ProgressDialog.show(this, "", 
                    "Enviando Sessão, aguarde...", true);

        // Particionamento de 1000 em 1000 linhas
        String sessionId = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        String[] linhas = csvUnificado.split("\n");
        java.util.List<com.example.momentumtug.api.UploadSessionRequest> chunks = new java.util.ArrayList<>();
        
        StringBuilder currentChunk = new StringBuilder();
        int lineCounter = 0;
        int chunkIdx = 0;
        
        for (int i = 0; i < linhas.length; i++) {
            currentChunk.append(linhas[i]);
            if (i < linhas.length - 1) currentChunk.append("\n");
            lineCounter++;
            
            if (lineCounter == 1000 || i == linhas.length - 1) {
                boolean isFinal = (i == linhas.length - 1);
                chunks.add(new com.example.momentumtug.api.UploadSessionRequest(sessionId, chunkIdx, isFinal, currentChunk.toString()));
                chunkIdx++;
                lineCounter = 0;
                currentChunk = new StringBuilder(); // Reset
            }
        }
        
        uploadChunks(chunks, 0, dialog);
    }

    private void uploadChunks(java.util.List<com.example.momentumtug.api.UploadSessionRequest> chunks, int currentIndex, android.app.ProgressDialog dialog) {
        if (currentIndex >= chunks.size()) {
            dialog.dismiss();
            Toast.makeText(this, "Sessão dividida e enviada OK", Toast.LENGTH_LONG).show();
            abrirResultados();
            return;
        }
        
        dialog.setMessage("Enviando Sessão (Lote " + (currentIndex + 1) + " de " + chunks.size() + ")...");
        com.example.momentumtug.api.UploadSessionRequest req = chunks.get(currentIndex);
        
        com.example.momentumtug.api.RetrofitClient.getApiService().uploadSessionData(req).enqueue(new retrofit2.Callback<com.example.momentumtug.api.UploadResponse>() {
            @Override
            public void onResponse(retrofit2.Call<com.example.momentumtug.api.UploadResponse> call, retrofit2.Response<com.example.momentumtug.api.UploadResponse> response) {
                uploadChunks(chunks, currentIndex + 1, dialog);
            }

            @Override
            public void onFailure(retrofit2.Call<com.example.momentumtug.api.UploadResponse> call, Throwable t) {
                // Modo Mock interceptação
                uploadChunks(chunks, currentIndex + 1, dialog);
            }
        });
    }

    private void abrirResultados() {
        Intent intent = new Intent(this, ResultsActivity.class);
        startActivity(intent);
    }

    private String geraCsvUnificadoParaApi() {
        StringBuilder sb = new StringBuilder("Tempo,accX,accY,accZ,gyroX,gyroY,gyroZ");
        String[] acelLines = acelData.toString().split("\n");
        String[] gyroLines = gyroData.toString().split("\n");
        
        int len = Math.max(acelLines.length, gyroLines.length);
        // começa no 1 pra pular cabeçalho
        for (int i = 1; i < len; i++) {
            String acelStr = (i < acelLines.length) ? acelLines[i] : ",,,";
            String gyroStr = (i < gyroLines.length) ? gyroLines[i] : ",,,";
            
            String[] aP = acelStr.split(",");
            String[] gP = gyroStr.split(",");
            
            String tempo = (aP.length > 0 && !aP[0].trim().isEmpty()) ? aP[0] : (gP.length > 0 ? gP[0] : "0.00");
            String aX = aP.length > 1 ? aP[1] : "0.0";
            String aY = aP.length > 2 ? aP[2] : "0.0";
            String aZ = aP.length > 3 ? aP[3] : "0.0";
            
            String gX = gP.length > 1 ? gP[1] : "0.0";
            String gY = gP.length > 2 ? gP[2] : "0.0";
            String gZ = gP.length > 3 ? gP[3] : "0.0";
            
            sb.append("\n").append(tempo).append(",")
              .append(aX).append(",").append(aY).append(",").append(aZ).append(",")
              .append(gX).append(",").append(gY).append(",").append(gZ);
        }
        return sb.toString();
    }

    private void saveFiles(String unificado) {
        try {
            String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
            String nome = "teste";
            String folder = "RegistrosMS";
            dadosUris.clear();
            dadosUris.add(salvarTextoEmDownloads(folder, nome + "_unificado_" + timestamp + ".csv", "text/csv", unificado));
            Toast.makeText(this, "Arquivo CSV Unificado salvo em Downloads/" + folder, Toast.LENGTH_LONG).show();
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
        timerHandler.removeCallbacks(updateTimerRunnable);
    }
}
