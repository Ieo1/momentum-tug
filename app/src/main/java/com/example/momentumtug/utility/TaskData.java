package com.example.momentumtug.utility;

public class TaskData {
    private static TaskData instance;
    private String csvGeral;
    private String csvBruto;

    private TaskData() {}

    public static TaskData getInstance() {
        if (instance == null) {
            instance = new TaskData();
        }
        return instance;
    }

    public void setCsvData(String geral, String bruto) {
        this.csvGeral = geral;
        this.csvBruto = bruto;
    }

    public String getCsvGeral() {
        return csvGeral;
    }

    public String getCsvBruto() {
        return csvBruto;
    }

    public void clear() {
        csvGeral = null;
        csvBruto = null;
    }
}
