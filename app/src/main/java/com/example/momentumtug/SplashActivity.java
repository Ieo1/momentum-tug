package com.example.momentumtug;

import android.content.Intent;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.widget.VideoView;

import androidx.appcompat.app.AppCompatActivity;
import com.example.momentumtug.ui.MainActivity;

public class SplashActivity extends AppCompatActivity {

    private VideoView videoView;

    @Override
    protected void onCreate (Bundle savedInstanteState){
        super.onCreate(savedInstanteState);
        setContentView(R.layout.activity_splash);

        videoView = findViewById(R.id.videoView_splash);

        Uri videoUri = Uri.parse("android.resource://" +
                getPackageName() +
                "/" +
                R.raw.momentumrt_splash);

        videoView.setVideoURI(videoUri);

        videoView.setOnPreparedListener(mediaPlayer -> {
            // ANdroid 10+ (API 29+)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q){
                mediaPlayer.setVideoScalingMode(
                        MediaPlayer.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING
                );
            }

            videoView.start();
        });

        videoView.setOnCompletionListener(mediaPlayer -> {
            iniciarMain();
        });
    }

    private void iniciarMain (){
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    @Override
    protected void onDestroy(){
        super.onDestroy();
        if(videoView!=null){
            videoView.stopPlayback();
        }
    }
}
