package com.example.momentumtug.utility.Splash;

import android.content.Context;
import android.util.AttributeSet;
import android.widget.VideoView;

public class FitVideoView extends VideoView {
    private int videoWidth;
    private int videoHeight;

    public FitVideoView(Context ctx) {
        super(ctx);
    }
    public FitVideoView(Context ctx, AttributeSet attrs) {
        super(ctx, attrs);
    }

    /** Chamado quando soubermos o tamanho real do vídeo */
    public void setVideoSize(int width, int height) {
        videoWidth = width;
        videoHeight = height;
        requestLayout();  // dispara novo onMeasure()
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int width  = MeasureSpec.getSize(widthSpec);
        int height = MeasureSpec.getSize(heightSpec);
        setMeasuredDimension(width, height);
    }
}
