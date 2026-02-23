package com.example.momentumtug.ui;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import com.example.momentumtug.R;
import com.example.momentumtug.utility.DataManager.DataTransform;
import com.example.momentumtug.utility.DataManager.TaskData;
import com.example.momentumtug.utility.Graphic.GraphView;
import com.example.momentumtug.utility.Graphic.TimeSeriesPoint;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ResultsActivity extends AppCompatActivity {

    private GraphView graphViewGyro;
    private GraphView graphViewAcel;
    private TextView tvResultsPoints;
    private LinearLayout layoutResultsPoints;
    private TextView tvTotalDurationValue;
    private TextView tvStandDurationValue;
    private TextView tvWalkOutDurationValue;
    private TextView tvWalkBackDurationValue;
    private TextView tvSitDurationValue;
    private TextView tvG1PeakValue;
    private TextView tvG2PeakValue;
    private TextView tvA1PeakValue;
    private TextView tvA2PeakValue;
    private Button btnBack;
    private Button btnShare;
    private TextView tvEquipmentInfo;

    private DataTransform.ProcessedData processedGyroRigoroso;
    private DataTransform.ProcessedData processedGyroPadrao;
    private DataTransform.ProcessedData processedGyroFlexivel;

    private DataTransform.ProcessedData processedAcelRigoroso;
    private DataTransform.ProcessedData processedAcelPadrao;
    private DataTransform.ProcessedData processedAcelFlexivel;

    private AlertDialog validationAlertDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_results);

        graphViewGyro = findViewById(R.id.graph_view_gyro);
        graphViewAcel = findViewById(R.id.graph_view_acel);
        graphViewGyro.setAsAcelGraph(false);
        graphViewAcel.setAsAcelGraph(true);
        tvResultsPoints = findViewById(R.id.tv_results_points);
        layoutResultsPoints = findViewById(R.id.layout_results_points);
        tvTotalDurationValue = findViewById(R.id.tv_total_duration_value);
        tvStandDurationValue = findViewById(R.id.tv_stand_duration_value);
        tvWalkOutDurationValue = findViewById(R.id.tv_walk_out_duration_value);
        tvWalkBackDurationValue = findViewById(R.id.tv_walk_back_duration_value);
        tvSitDurationValue = findViewById(R.id.tv_sit_duration_value);
        tvG1PeakValue = findViewById(R.id.tv_g1_peak_value);
        tvG2PeakValue = findViewById(R.id.tv_g2_peak_value);
        tvA1PeakValue = findViewById(R.id.tv_a1_peak_value);
        tvA2PeakValue = findViewById(R.id.tv_a2_peak_value);
        RadioGroup rgRigor = findViewById(R.id.rg_rigor);
        btnBack = findViewById(R.id.btn_back);
        btnShare = findViewById(R.id.btn_share);
        tvEquipmentInfo = findViewById(R.id.tv_equipment_info);

        TaskData config = TaskData.getInstance();
        if (tvEquipmentInfo != null) {
            String equipmentInfo = config.getEquipmentInfo();
            if (equipmentInfo != null && !equipmentInfo.isEmpty()) {
                tvEquipmentInfo.setText(equipmentInfo);
            }
        }

        String gyroRawData = config.getCsvBrutoGyro();
        String acelRawData = config.getCsvBrutoAcel();

        if (gyroRawData != null) {
            processedGyroRigoroso = DataTransform.getProcessedGyroData(gyroRawData, DataTransform.RIG_STABILITY_0, DataTransform.RIG_STABILITY_OTHER);
            processedGyroPadrao = DataTransform.getProcessedGyroData(gyroRawData, DataTransform.STD_STABILITY_0, DataTransform.STD_STABILITY_OTHER);
            processedGyroFlexivel = DataTransform.getProcessedGyroData(gyroRawData, DataTransform.FLEX_STABILITY_0, DataTransform.FLEX_STABILITY_OTHER);
        }

        if (acelRawData != null) {
            float startTimeRig = -1;
            float endTimeRig = -1;
            if (processedGyroRigoroso != null && processedGyroRigoroso.keyPoints.size() >= 2) {
                if (processedGyroRigoroso.keyPoints.get(0) != null) startTimeRig = processedGyroRigoroso.keyPoints.get(0).getTime();
                if (processedGyroRigoroso.keyPoints.get(1) != null) endTimeRig = processedGyroRigoroso.keyPoints.get(1).getTime();
            }
            processedAcelRigoroso = DataTransform.getProcessedAcelData(acelRawData, startTimeRig, endTimeRig);

            float startTimeStd = -1;
            float endTimeStd = -1;
            if (processedGyroPadrao != null && processedGyroPadrao.keyPoints.size() >= 2) {
                if (processedGyroPadrao.keyPoints.get(0) != null) startTimeStd = processedGyroPadrao.keyPoints.get(0).getTime();
                if (processedGyroPadrao.keyPoints.get(1) != null) endTimeStd = processedGyroPadrao.keyPoints.get(1).getTime();
            }
            processedAcelPadrao = DataTransform.getProcessedAcelData(acelRawData, startTimeStd, endTimeStd);

            float startTimeFlex = -1;
            float endTimeFlex = -1;
            if (processedGyroFlexivel != null && processedGyroFlexivel.keyPoints.size() >= 2) {
                if (processedGyroFlexivel.keyPoints.get(0) != null) startTimeFlex = processedGyroFlexivel.keyPoints.get(0).getTime();
                if (processedGyroFlexivel.keyPoints.get(1) != null) endTimeFlex = processedGyroFlexivel.keyPoints.get(1).getTime();
            }
            processedAcelFlexivel = DataTransform.getProcessedAcelData(acelRawData, startTimeFlex, endTimeFlex);
        }

        updateUI(processedGyroPadrao, processedAcelPadrao);

        rgRigor.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.rb_rigoroso) {
                updateUI(processedGyroRigoroso, processedAcelRigoroso);
            } else if (checkedId == R.id.rb_padrao) {
                updateUI(processedGyroPadrao, processedAcelPadrao);
            } else if (checkedId == R.id.rb_flexivel) {
                updateUI(processedGyroFlexivel, processedAcelFlexivel);
            }
        });

        btnShare.setOnClickListener(v -> showShareOptions());

        btnBack.setOnClickListener(v -> {
            TaskData.getInstance().clear();
            Intent intent = new Intent(this, SensorsActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }

    private void updateUI(DataTransform.ProcessedData gyroData, DataTransform.ProcessedData acelData) {
        if (gyroData == null || acelData == null) {
            showTestValidationMessage(null, null);
            return;
        }

        graphViewGyro.setData(gyroData.points);
        graphViewGyro.setKeyPoints(gyroData.keyPoints);

        List<TimeSeriesPoint> gyroStartEndPoints = new ArrayList<>();
        if (gyroData.keyPoints.size() >= 2) {
            if (gyroData.keyPoints.get(0) != null) gyroStartEndPoints.add(gyroData.keyPoints.get(0));
            if (gyroData.keyPoints.get(1) != null) gyroStartEndPoints.add(gyroData.keyPoints.get(1));
        }

        graphViewAcel.setData(acelData.points);
        graphViewAcel.setKeyPoints(acelData.keyPoints);
        graphViewAcel.setExtraKeyPoints(gyroStartEndPoints);

        displayCalculatedResults(gyroData, acelData, tvResultsPoints);
        showTestValidationMessage(gyroData, acelData);
    }

    private void showTestValidationMessage(DataTransform.ProcessedData gyroData, DataTransform.ProcessedData acelData) {
        String message;

        if (gyroData == null || gyroData.keyPoints.size() < 5 || acelData == null || acelData.keyPoints.size() < 2) {
            message = "Não foi possível validar o teste para este filtro.";
            showValidationAlert(message, false);
            return;
        }

        TimeSeriesPoint pInicio = gyroData.keyPoints.get(0);
        TimeSeriesPoint pFim = gyroData.keyPoints.get(1);
        TimeSeriesPoint pG1 = gyroData.keyPoints.get(3);
        TimeSeriesPoint pA1 = acelData.keyPoints.get(0);
        TimeSeriesPoint pA2 = acelData.keyPoints.get(1);

        if (pInicio == null || pFim == null || pG1 == null || pA1 == null || pA2 == null) {
            message = "Não foi possível validar o teste para este filtro.";
            showValidationAlert(message, false);
            return;
        }

        float standDuration = pA1.getTime() - pInicio.getTime();
        float walkOutDuration = pG1.getTime() - pA1.getTime();
        float walkBackDuration = pA2.getTime() - pG1.getTime();
        float sitDuration = pFim.getTime() - pA2.getTime();

        boolean standIsShorterThanBothWalks = standDuration < walkOutDuration && standDuration < walkBackDuration;
        boolean sitIsShorterThanBothWalks = sitDuration < walkOutDuration && sitDuration < walkBackDuration;

        float maxWalkDuration = Math.max(walkOutDuration, walkBackDuration);
        float minWalkDuration = Math.min(walkOutDuration, walkBackDuration);
        boolean walkDurationsWithinLimit = minWalkDuration > 0 && (maxWalkDuration / minWalkDuration) < 2.5f;

        boolean isValidated = standIsShorterThanBothWalks
                && sitIsShorterThanBothWalks
                && walkDurationsWithinLimit;

        if (isValidated) {
            message = "";
        } else {
            message = "Marcação incorreta dos pontos chave. Tente outro filtro ou refaça o teste.";
        }

        showValidationAlert(message, isValidated);
    }

    private void showValidationAlert(String message, boolean isValidated) {
        if (isFinishing() || isDestroyed()) {
            return;
        }

        if (validationAlertDialog != null && validationAlertDialog.isShowing()) {
            validationAlertDialog.dismiss();
        }

        validationAlertDialog = new AlertDialog.Builder(this)
                .setTitle(isValidated ? "Teste validado." : "ATENÇÃO")
                .setIcon(isValidated ? android.R.drawable.checkbox_on_background : android.R.drawable.ic_dialog_alert)
                .setMessage(message)
                .setPositiveButton("OK", null)
                .create();
        validationAlertDialog.show();
    }

    @Override
    protected void onDestroy() {
        if (validationAlertDialog != null && validationAlertDialog.isShowing()) {
            validationAlertDialog.dismiss();
        }
        super.onDestroy();
    }

    private void displayCalculatedResults(DataTransform.ProcessedData gyroData, DataTransform.ProcessedData acelData, TextView tv) {
        if (gyroData == null || gyroData.keyPoints.size() < 5 || acelData == null || acelData.keyPoints.size() < 2) {
            layoutResultsPoints.setVisibility(View.GONE);
            tv.setVisibility(View.VISIBLE);
            tv.setText("Dados insuficientes para os cálculos.");
            return;
        }

        TimeSeriesPoint pInicio = gyroData.keyPoints.get(0);
        TimeSeriesPoint pFim = gyroData.keyPoints.get(1);
        TimeSeriesPoint pG1 = gyroData.keyPoints.get(3);
        TimeSeriesPoint pG2 = gyroData.keyPoints.get(4);

        TimeSeriesPoint pA1 = acelData.keyPoints.get(0);
        TimeSeriesPoint pA2 = acelData.keyPoints.get(1);

        if (pInicio == null || pFim == null || pG1 == null || pG2 == null || pA1 == null || pA2 == null) {
            layoutResultsPoints.setVisibility(View.GONE);
            tv.setVisibility(View.VISIBLE);
            tv.setText("Alguns pontos chave não foram identificados para este nível de rigor.");
            return;
        }

//        float totalDuration = 0;
//        if (!gyroData.points.isEmpty()) {
//            totalDuration = gyroData.points.get(gyroData.points.size() - 1).getTime() - gyroData.points.get(0).getTime();
//        }

        layoutResultsPoints.setVisibility(View.VISIBLE);
        tv.setVisibility(View.GONE);

        tvTotalDurationValue.setText(String.format(Locale.US, "%.3f", (pFim.getTime() - pInicio.getTime()) / 1000.0));
        tvStandDurationValue.setText(String.format(Locale.US, "%.3f", (pA1.getTime() - pInicio.getTime()) / 1000.0));
        tvWalkOutDurationValue.setText(String.format(Locale.US, "%.3f", (pG1.getTime() - pA1.getTime()) / 1000.0));
        tvWalkBackDurationValue.setText(String.format(Locale.US, "%.3f", (pA2.getTime() - pG1.getTime()) / 1000.0));
        tvSitDurationValue.setText(String.format(Locale.US, "%.3f", (pFim.getTime() - pA2.getTime()) / 1000.0));

        tvG1PeakValue.setText(String.format(Locale.US, "%.4f", pG1.getValue()));
        tvG2PeakValue.setText(String.format(Locale.US, "%.4f", pG2.getValue()));
        tvA1PeakValue.setText(String.format(Locale.US, "%.4f", pA1.getValue()));
        tvA2PeakValue.setText(String.format(Locale.US, "%.4f", pA2.getValue()));
    }

    private void showShareOptions() {
        String[] options = {"Imagem (PNG)", "PDF"};
        new AlertDialog.Builder(this)
                .setTitle("Exportar resultados")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        exportAndShareAsImage();
                    } else {
                        exportAndShareAsPdf();
                    }
                })
                .show();
    }

    private void exportAndShareAsImage() {
        Bitmap bitmap = captureExportContent();

        if (bitmap == null) {
            Toast.makeText(this, "Não foi possível capturar a tela de resultados.", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            File file = new File(getCacheDir(), "resultado_momentum.png");
            FileOutputStream outputStream = new FileOutputStream(file);
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream);
            outputStream.flush();
            outputStream.close();

            Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", file);
            shareFile(uri, "image/png", "Compartilhar resultado (PNG)");
        } catch (IOException e) {
            Toast.makeText(this, "Falha ao exportar imagem.", Toast.LENGTH_SHORT).show();
        }
    }

    private void exportAndShareAsPdf() {
        Bitmap bitmap = captureExportContent();

        if (bitmap == null) {
            Toast.makeText(this, "Não foi possível capturar a tela de resultados.", Toast.LENGTH_SHORT).show();
            return;
        }

        PdfDocument document = new PdfDocument();
        PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(bitmap.getWidth(), bitmap.getHeight(), 1).create();
        PdfDocument.Page page = document.startPage(pageInfo);
        page.getCanvas().drawBitmap(bitmap, 0, 0, null);
        document.finishPage(page);

        try {
            File file = new File(getCacheDir(), "resultado_momentum.pdf");
            FileOutputStream outputStream = new FileOutputStream(file);
            document.writeTo(outputStream);
            outputStream.flush();
            outputStream.close();
            document.close();

            Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", file);
            shareFile(uri, "application/pdf", "Compartilhar resultado (PDF)");
        } catch (IOException e) {
            document.close();
            Toast.makeText(this, "Falha ao exportar PDF.", Toast.LENGTH_SHORT).show();
        }
    }

    private Bitmap captureExportContent() {
        View content = findViewById(R.id.results_content);
        View scroll = findViewById(R.id.results_scroll);
        if (content == null) return null;

        int oldBackVisibility = btnBack != null ? btnBack.getVisibility() : View.VISIBLE;
        int oldShareVisibility = btnShare != null ? btnShare.getVisibility() : View.VISIBLE;

        if (btnBack != null) btnBack.setVisibility(View.GONE);
        if (btnShare != null) btnShare.setVisibility(View.GONE);

        Bitmap bitmap = captureViewWithBackground(content, scroll != null ? scroll.getBackground() : null);

        if (btnBack != null) btnBack.setVisibility(oldBackVisibility);
        if (btnShare != null) btnShare.setVisibility(oldShareVisibility);

        return bitmap;
    }

    private Bitmap captureViewWithBackground(View view, Drawable background) {
        if (view == null) return null;

        int width = view.getWidth();
        int height = view.getHeight();

        if (width <= 0 || height <= 0) return null;

        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);

        if (background != null) {
            background.setBounds(0, 0, width, height);
            background.draw(canvas);
        } else {
            canvas.drawColor(Color.WHITE);
        }

        view.draw(canvas);
        return bitmap;
    }

    private void shareFile(Uri fileUri, String mimeType, String chooserTitle) {
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType(mimeType);
        shareIntent.putExtra(Intent.EXTRA_STREAM, fileUri);
        shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivity(Intent.createChooser(shareIntent, chooserTitle));
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        TaskData.getInstance().clear();
        Intent intent = new Intent(this, SensorsActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
