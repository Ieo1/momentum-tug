package com.example.momentumtug.ui;

import android.Manifest;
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
        checkAllSensors();

        buttonOque.setOnClickListener(view -> {

        });

        buttonInstruc.setOnClickListener(view -> {

        });

        buttonRodar.setOnClickListener(view -> {

        });


    }



    private void bindViews(){

        buttonOque = findViewById(R.id.button_main_oque);
        buttonInstruc = findViewById(R.id.button_main_instru);
        buttonRodar = findViewById(R.id.button_main_rodar);

    }

    private void checkAllSensors(){

    }

}
