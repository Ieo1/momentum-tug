package com.example.momentumtug.api;

public class UploadSessionRequest {
    private String csvData;

    public UploadSessionRequest(String csvData) {
        this.csvData = csvData;
    }

    public String getCsvData() {
        return csvData;
    }

    public void setCsvData(String csvData) {
        this.csvData = csvData;
    }
}
