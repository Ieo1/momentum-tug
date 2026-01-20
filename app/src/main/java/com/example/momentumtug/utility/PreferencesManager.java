package com.example.momentumtug.utility;

import android.content.Context;
import android.content.SharedPreferences;

public class PreferencesManager {

    private static final String PREFS_NAME = "configuracoes";
    private static final String KEY_USER_NAME = "nomeParticipante";
    private static final String KEY_TASK_STIMULUS = "estimuloTarefa";
    private static final String KEY_TRIALS_NUMBER = "numeroTentativas";
    private static final String KEY_STIMULUS_DURATION = "duracaoEstimulo";

    private static final String KEY_VIB_AMP = "vibMagnitude";

    private SharedPreferences prefs;

    public PreferencesManager(Context context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public void setUserName(String userNameDefault) {
        prefs.edit().putString(KEY_USER_NAME, userNameDefault).apply();
    }

    public String getUserName(String userNameDefault) {
        return prefs.getString(KEY_USER_NAME, userNameDefault);
    }

    // Main Activity persistence
    public void setTrialsNumber(int trialsNumber) {
        prefs.edit().putInt(KEY_TRIALS_NUMBER, trialsNumber).apply();
    }

    public int getTrialsNumber(int taskNumberDefault) {
        return prefs.getInt(KEY_TRIALS_NUMBER, taskNumberDefault);
    }

    public void setTaskStimulus(String taskStimulus) {
        prefs.edit().putString(KEY_TASK_STIMULUS, taskStimulus).apply();
    }

    public String getTaskStimulus(String taskDefault) {
        return prefs.getString(KEY_TASK_STIMULUS, taskDefault);
    }

    public void setStimulusDuration(int stimulusDuration) {
        prefs.edit().putInt(KEY_STIMULUS_DURATION, stimulusDuration).apply();
    }

    public int getStimulusDuration(int stimulusDurationDefault) {
        return prefs.getInt(KEY_STIMULUS_DURATION, stimulusDurationDefault);
    }

    public void setVibAmp(int vibMagnitude) {
        prefs.edit().putInt(KEY_VIB_AMP, vibMagnitude).apply();
    }

    public int getVibAmp(int vibMagnitudeDefault) {
        return prefs.getInt(KEY_VIB_AMP, vibMagnitudeDefault);
    }

}

