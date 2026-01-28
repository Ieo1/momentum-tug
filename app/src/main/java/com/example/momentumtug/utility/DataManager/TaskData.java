package com.example.momentumtug.utility.DataManager;

public class TaskData {
    private static TaskData instance;
    private String csvGeralAcel;
    private String csvBrutoAcel;
    private String csvGeralGyro;
    private String csvBrutoGyro;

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

    public void clear() {
        csvGeralAcel = null;
        csvBrutoAcel = null;
        csvGeralGyro = null;
        csvBrutoGyro = null;
    }
}
