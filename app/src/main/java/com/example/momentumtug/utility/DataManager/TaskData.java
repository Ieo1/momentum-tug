package com.example.momentumtug.utility.DataManager;

public class TaskData {
    private static TaskData instance;
    private String csvGeralAcel;
    private String csvBrutoAcel;
    private String csvGeralGyro;
    private String csvBrutoGyro;
    private String equipmentInfo;

    // Parameters for Markov Chain and Segmentation
    private int kmeansStates = 7;
    private int stabilityState0 = 10;
    private int stabilityOther = 5;
    private boolean lookbackStart = true;
    private int lookbackStartSamples = 4;
    private boolean lookbackEnd = true;
    private int lookbackEndSamples = 9;

    private TaskData() {}

    public static TaskData getInstance() {
        if (instance == null) {
            instance = new TaskData();
        }
        return instance;
    }

    public void setAcelData(String geral, String bruto) {
        this.csvGeralAcel = geral;
        this.csvBrutoAcel = bruto;
    }

    public void setGyroData(String geral, String bruto) {
        this.csvGeralGyro = geral;
        this.csvBrutoGyro = bruto;
    }

    public String getCsvGeralAcel() {
        return csvGeralAcel;
    }

    public String getCsvBrutoAcel() {
        return csvBrutoAcel;
    }

    public String getCsvGeralGyro() {
        return csvGeralGyro;
    }

    public String getCsvBrutoGyro() {
        return csvBrutoGyro;
    }

    public void setEquipmentInfo(String equipmentInfo) {
        this.equipmentInfo = equipmentInfo;
    }

    public String getEquipmentInfo() {
        return equipmentInfo;
    }

    // Getters and Setters for Parameters
    public int getKmeansStates() { return kmeansStates; }
    public void setKmeansStates(int val) { this.kmeansStates = val; }

    public int getStabilityState0() { return stabilityState0; }
    public void setStabilityState0(int val) { this.stabilityState0 = val; }

    public int getStabilityOther() { return stabilityOther; }
    public void setStabilityOther(int val) { this.stabilityOther = val; }

    public boolean isLookbackStart() { return lookbackStart; }
    public void setLookbackStart(boolean val) { this.lookbackStart = val; }

    public int getLookbackStartSamples() { return lookbackStartSamples; }
    public void setLookbackStartSamples(int val) { this.lookbackStartSamples = val; }

    public boolean isLookbackEnd() { return lookbackEnd; }
    public void setLookbackEnd(boolean val) { this.lookbackEnd = val; }

    public int getLookbackEndSamples() { return lookbackEndSamples; }
    public void setLookbackEndSamples(int val) { this.lookbackEndSamples = val; }

    public void clear() {
        csvGeralAcel = null;
        csvBrutoAcel = null;
        csvGeralGyro = null;
        csvBrutoGyro = null;
        equipmentInfo = null;
    }
}
