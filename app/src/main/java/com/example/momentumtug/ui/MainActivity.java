package com.example.momentumtug.ui;

import android.Manifest;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;

import com.example.momentumtug.R;

public class MainActivity extends AppCompatActivity{

    private ImageView imageLogo;
    private TextView textLogo;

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

        buttonOque.setOnClickListener(view -> {

        });

        buttonInstruc.setOnClickListener(view -> {

        });

        buttonRodar.setOnClickListener(view -> {
            boolean hasAcel = hasAccelerometer();
            boolean hasGyro = hasGyroscope();

            if (!hasAcel && !hasGyro) {
                new AlertDialog.Builder(this)
                        .setTitle("Sensores indisponíveis")
                        .setMessage("Este aparelho não possui acelerômetro nem giroscópio. Não é possível executar a coleta.")
                        .setPositiveButton("OK", null)
                        .show();
                return;
            }

            // Se aceitar executar com 1 sensor (recomendado):
            if (!hasAcel || !hasGyro) {
                String msg = "Este aparelho não possui todos os sensores.\n\n" +
                        "Acelerômetro: " + (hasAcel ? "OK" : "NÃO") + "\n" +
                        "Giroscópio: " + (hasGyro ? "OK" : "NÃO") + "\n\n" +
                        "Deseja continuar mesmo assim?";
                new AlertDialog.Builder(this)
                        .setTitle("Sensores detectados")
                        .setMessage(msg)
                        .setNegativeButton("Cancelar", null)
                        .setPositiveButton("Continuar", (d, w) -> continuar(hasAcel, hasGyro))
                        .show();
            } else {
                continuar(true, true);
            }
        });


    }



    private void bindViews(){

        buttonOque = findViewById(R.id.button_main_oque);
        buttonInstruc = findViewById(R.id.button_main_instru);
        buttonRodar = findViewById(R.id.button_main_rodar);

    }

    private void continuar(boolean hasAcel, boolean hasGyro){
        Intent i = new Intent(this, SensorsActivity.class);
        i.putExtra("HAS_ACEL", hasAcel);
        i.putExtra("HAS_GYRO", hasGyro);
        startActivity(i);
        finish();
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
