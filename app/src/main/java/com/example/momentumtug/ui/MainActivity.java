package com.example.momentumtug.ui;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;

import com.example.momentumtug.BuildConfig;
import com.example.momentumtug.R;

public class MainActivity extends AppCompatActivity{

    private TextView textLastUpdate;

    private Button buttonOque, buttonInstruc, buttonRodar;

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

        bindViews();
        applyLastUpdateLabel();

        buttonOque.setOnClickListener(view -> {
            openHelpAssistant("O que é o TUG?");
        });

        buttonInstruc.setOnClickListener(view -> {
            openHelpAssistant("Como fazer o teste?");
        });

        buttonRodar.setOnClickListener(view -> {
            boolean hasAcel = hasAccelerometer();
            boolean hasGyro = hasGyroscope();

            if (!hasAcel || !hasGyro) {
                String missingSensors = "";
                if (!hasAcel && !hasGyro) {
                    missingSensors = "acelerômetro e giroscópio";
                } else if (!hasAcel) {
                    missingSensors = "acelerômetro";
                } else {
                    missingSensors = "giroscópio";
                }

                new AlertDialog.Builder(this)
                        .setTitle("Sensores necessários")
                        .setMessage("Este aparelho não possui " + missingSensors + ". " +
                                "Ambos os sensores são obrigatórios para realizar o teste TUG.")
                        .setPositiveButton("OK", null)
                        .show();
                return;
            }

            continuar(true, true);
        });
    }

    private void bindViews(){
        buttonOque = findViewById(R.id.button_main_oque);
        buttonInstruc = findViewById(R.id.button_main_instru);
        buttonRodar = findViewById(R.id.button_main_rodar);
        textLastUpdate = findViewById(R.id.textView_main_lastUpdate);
    }

    private void applyLastUpdateLabel() {
        String updateDate = BuildConfig.LAST_CODE_UPDATE;
        textLastUpdate.setText(getString(R.string.last_update_label, updateDate));
    }

    private void continuar(boolean hasAcel, boolean hasGyro){
        Intent i = new Intent(this, SensorsActivity.class);
        i.putExtra("HAS_ACEL", hasAcel);
        i.putExtra("HAS_GYRO", hasGyro);
        startActivity(i);
        finish();
    }

    private void openHelpAssistant(String initialQuestion) {
        Intent intent = new Intent(this, HelpAssistantActivity.class);
        intent.putExtra(HelpAssistantActivity.EXTRA_INITIAL_QUESTION, initialQuestion);
        startActivity(intent);
    }

    private boolean hasAccelerometer() {
        SensorManager sm = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        if (sm == null) return false;
        return sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null;
    }

    private boolean hasGyroscope() {
        SensorManager sm = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        if (sm == null) return false;
        return sm.getDefaultSensor(Sensor.TYPE_GYROSCOPE) != null;
    }
}
